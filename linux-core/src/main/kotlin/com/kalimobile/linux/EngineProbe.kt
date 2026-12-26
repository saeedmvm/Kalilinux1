package com.kalimobile.linux

import java.io.File
import java.io.IOException

enum class ProbeStep { START, TRACE, APP_DATA_EXEC }

data class ProbeResult(val step: ProbeStep, val passed: Boolean, val output: String)

/** Answers on the real phone whether this Android build lets PRoot do its job. */
class EngineProbe(private val engine: PRootEngine, private val workDir: File) {
    fun run(): List<ProbeResult> = listOf(
        check(ProbeStep.START, listOf("--version")) { true },
        check(ProbeStep.TRACE, listOf("-0", "/system/bin/id")) { "uid=0" in it },
        appDataExec(),
    )

    /** A rootfs lives in app storage, so a binary copied there must run through PRoot's loader. */
    private fun appDataExec(): ProbeResult {
        val copy = File(workDir, "probe/toybox")
        return try {
            File("/system/bin/toybox").copyTo(copy, overwrite = true)
            copy.setExecutable(true)
            check(ProbeStep.APP_DATA_EXEC, listOf(copy.absolutePath, "echo", "kali-ok")) {
                "kali-ok" in it
            }
        } catch (e: IOException) {
            ProbeResult(ProbeStep.APP_DATA_EXEC, false, e.message ?: e.javaClass.simpleName)
        } finally {
            copy.delete()
        }
    }

    private fun check(step: ProbeStep, args: List<String>, expect: (String) -> Boolean): ProbeResult {
        val result = engine.run(args)
        return ProbeResult(step, result.succeeded && expect(result.output), result.output)
    }
}
