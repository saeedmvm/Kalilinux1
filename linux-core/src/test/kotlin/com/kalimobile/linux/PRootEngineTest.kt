package com.kalimobile.linux

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** A shell script stands in for PRoot: this covers process handling, not PRoot itself. */
class PRootEngineTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun engine(script: String): PRootEngine {
        val native = temp.newFolder("native")
        File(native, "libproot.so").apply { writeText("#!/bin/sh\n$script\n"); setExecutable(true) }
        File(native, "libproot_loader.so").writeText("")
        return PRootEngine(native, temp.newFolder("work"))
    }

    @Test
    fun passesArgumentsEnvironmentAndExitCode() {
        val engine = engine("""echo "$1 ${'$'}{PROOT_LOADER##*/} ${'$'}PROOT_NO_SECCOMP"; echo err >&2; exit 3""")
        val result = engine.run(listOf("--version"))
        assertEquals(3, result.exitCode)
        assertTrue(result.output, "--version libproot_loader.so 1" in result.output)
        assertTrue("err" in result.output)
        // A second run must cope with the existing libtalloc link.
        assertEquals(3, engine.run(emptyList()).exitCode)
    }

    @Test
    fun killsAHangingProcess() {
        val result = engine("exec sleep 30").run(emptyList(), timeoutSeconds = 1)
        assertFalse(result.succeeded)
        assertTrue(result.output.startsWith("Timed out"))
    }

    @Test
    fun missingBinaryIsReportedNotThrown() {
        val engine = PRootEngine(temp.newFolder("empty"), temp.newFolder("w"))
        assertFalse(engine.isBundled)
        assertFalse(engine.run(emptyList()).succeeded)
    }

    @Test
    fun deletingTheRootfsKeepsSymlinkTargets() {
        val outside = temp.newFolder("outside")
        val keep = File(outside, "photo").apply { writeText("x") }
        val rootfs = Rootfs(temp.newFolder("rootfs"))
        Files.createSymbolicLink(File(rootfs.directory, "sdcard").toPath(), outside.toPath())
        assertTrue(rootfs.delete())
        assertTrue(keep.exists())
        assertFalse(rootfs.directory.exists())
    }

    @Test
    fun emptyDirectoryIsNotAnInstalledRootfs() {
        assertFalse(Rootfs(temp.newFolder("r")).isInstalled)
    }
}
