package com.kalimobile.desktop

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Covers the script's arguments only; the desktop itself needs a phone. */
class DesktopScriptTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun run(vararg args: String): Pair<Int, String> {
        val script = File(temp.root, "kali-desktop").apply { writeText(DesktopScript.text) }
        val process = ProcessBuilder(listOf("bash", script.absolutePath) + args)
            .redirectErrorStream(true)
            .apply { environment()["HOME"] = temp.root.absolutePath }
            .start()
        val output = process.inputStream.bufferedReader().readText()
        return process.waitFor() to output
    }

    @Test
    fun rejectsUnknownCommandsProfilesAndSizes() {
        assertEquals(2, run().first)
        assertEquals(2, run("start", "gnome").first)
        assertEquals(2, run("start", "xfce", "1; rm -rf /").first)
    }

    @Test
    fun onlyTheExactReadyLineGivesAPage() {
        val url = DesktopScript.pageUrl("KALIMOBILE_READY abcd1234")!!
        assertTrue(url.startsWith("http://127.0.0.1:6080/vnc.html#"))
        assertTrue(url.endsWith("password=abcd1234"))
        assertNull(DesktopScript.pageUrl("KALIMOBILE_READY a&b"))
        assertNull(DesktopScript.pageUrl("echo KALIMOBILE_READY abcd1234"))
    }

    @Test
    fun everyProfileIsInTheScript() {
        DesktopProfile.values().forEach { profile ->
            assertTrue(profile.id, "${profile.id}) packages=" in DesktopScript.text)
            assertTrue(profile.id, profile.session in DesktopScript.text)
        }
    }
}
