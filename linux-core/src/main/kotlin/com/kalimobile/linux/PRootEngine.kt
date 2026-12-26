package com.kalimobile.linux

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

data class ProcessResult(val exitCode: Int?, val output: String) {
    val succeeded: Boolean get() = exitCode == 0
}

/**
 * Runs the PRoot binary shipped in the APK. [nativeDir] is the app's nativeLibraryDir (the only
 * place Android lets us execute from); [workDir] is private, writable app storage.
 */
class PRootEngine(private val nativeDir: File, private val workDir: File) {
    private val proot = File(nativeDir, "libproot.so")
    private val loader = File(nativeDir, "libproot_loader.so")

    val isBundled: Boolean get() = proot.isFile && loader.isFile

    fun run(args: List<String>, timeoutSeconds: Long = 20): ProcessResult {
        if (!isBundled) return ProcessResult(null, "PRoot is not bundled for this CPU architecture")
        return try {
            execute(args, timeoutSeconds)
        } catch (e: IOException) {
            ProcessResult(null, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun execute(args: List<String>, timeoutSeconds: Long): ProcessResult {
        val libDir = File(workDir, "lib").apply { mkdirs() }
        val tmpDir = File(workDir, "tmp").apply { mkdirs() }
        // PRoot asks for libtalloc.so.2, a name Android would not extract. Recreated every time
        // because nativeLibraryDir moves when the app is updated.
        val link = File(libDir, "libtalloc.so.2").toPath()
        Files.deleteIfExists(link)
        Files.createSymbolicLink(link, File(nativeDir, "libtalloc.so").toPath())

        val builder = ProcessBuilder(listOf(proot.absolutePath) + args)
            .directory(workDir)
            .redirectErrorStream(true)
        builder.environment().apply {
            // Some Android kernels fail execve under PRoot's seccomp acceleration (EPERM).
            put("PROOT_NO_SECCOMP", "1")
            put("PROOT_LOADER", loader.absolutePath)
            put("PROOT_TMP_DIR", tmpDir.absolutePath)
            put("LD_LIBRARY_PATH", "${libDir.absolutePath}:${nativeDir.absolutePath}")
        }
        val process = builder.start()
        process.outputStream.close()
        val output = StringBuffer()
        val reader = thread {
            try {
                process.inputStream.bufferedReader().forEachLine {
                    output.appendLine(it)
                    // Keep the end: that is where apt and friends report errors.
                    if (output.length > MAX_OUTPUT) output.delete(0, output.length - MAX_OUTPUT)
                }
            } catch (_: IOException) {
                // The stream closes when a timed-out process is killed.
            }
        }
        val finished = try {
            process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        } finally {
            if (process.isAlive) process.destroyForcibly() // timeout or cancellation
        }
        reader.join(2_000)
        return if (finished) {
            ProcessResult(process.exitValue(), output.toString().trim())
        } else {
            ProcessResult(null, "Timed out after $timeoutSeconds s\n$output".trim())
        }
    }

    private companion object {
        const val MAX_OUTPUT = 16_000
    }
}
