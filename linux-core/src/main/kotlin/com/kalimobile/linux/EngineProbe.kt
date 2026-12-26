package com.kalimobile.linux

import java.io.File
import java.io.IOException

enum class ProbeStep { START, FAKE_ROOT, APP_DATA_EXEC }

data class ProbeResult(val step: ProbeStep, val passed: Boolean, val output: String)

/** Answers on the real phone whether this Android build lets PRoot do its job. */
class EngineProbe(
    private val engine: PRootEngine,
    private val workDir: File,
    private val systemBinary: String = "/system/bin/toybox",
) {
    /**
     * A rootfs lives in app storage, so every check runs a binary copied there. Android's own
     * /system programs are never executed inside Kali and are not a meaningful test.
     */
    fun run(): List<ProbeResult> {
        val start = check(ProbeStep.START, listOf("--version")) { true }
        val copy = File(workDir, "probe/toybox")
        return try {
            File(systemBinary).copyTo(copy, overwrite = true)
            copy.setExecutable(true)
            val path = copy.absolutePath
            listOf(
                start,
                simulatedRoot(path),
                check(ProbeStep.APP_DATA_EXEC, listOf(path, "echo", "kali-ok")) { "kali-ok" in it },
            )
        } catch (e: IOException) {
            val message = e.message ?: e.javaClass.simpleName
            listOf(start) + listOf(ProbeStep.FAKE_ROOT, ProbeStep.APP_DATA_EXEC)
                .map { ProbeResult(it, false, message) }
        } finally {
            copy.delete()
        }
    }

    /** Kali's package tools need to believe they are root (PRoot's -0). */
    private fun simulatedRoot(toybox: String): ProbeResult {
        val result = check(ProbeStep.FAKE_ROOT, listOf("-0", toybox, "id")) { "uid=0" in it }
        if (result.passed) return result
        // One screenshot should be enough to diagnose a failure.
        val plain = engine.run(listOf(toybox, "id"))
        val verbose = engine.run(listOf("-v", "2", "-0", toybox, "id"))
        return result.copy(
            output = "${result.output}\n--- without -0: exit ${plain.exitCode}\n${plain.output.take(300)}" +
                "\n--- verbose\n${verbose.output.takeLast(1200)}",
        )
    }

    private fun check(step: ProbeStep, args: List<String>, expect: (String) -> Boolean): ProbeResult {
        val result = engine.run(args)
        return ProbeResult(step, result.succeeded && expect(result.output), result.output)
    }
}
