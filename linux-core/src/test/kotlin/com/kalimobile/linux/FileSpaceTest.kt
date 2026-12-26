package com.kalimobile.linux

import java.io.File
import java.io.IOException
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileSpaceTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val root by lazy { temp.newFolder("rootfs").also { File(it, "root").mkdir() } }
    private val files by lazy { FileSpace(root) }
    private val home = listOf("root")

    @Test
    fun importNeverOverwritesAndExportReadsBack() {
        assertEquals("a.txt", files.import(home, "a.txt", "one".byteInputStream()))
        assertEquals("a (1).txt", files.import(home, "a.txt", "two".byteInputStream()))
        assertEquals("..x", files.import(home, "../x", "three".byteInputStream()))
        assertEquals("one", files.open(home, "a.txt").use { it.readBytes().decodeToString() })
        assertEquals(listOf("..x", "a (1).txt", "a.txt"), files.list(home).map { it.name })
    }

    @Test
    fun renamesAndCreatesAndDeletes() {
        files.createFolder(home, "d")
        files.rename(home, "d", "e")
        files.import(home + "e", "f", "x".byteInputStream())
        files.delete(home, "e")
        assertTrue(files.list(home).isEmpty())
        assertThrows(IOException::class.java) { files.createFolder(home, "..") }
        assertThrows(IOException::class.java) { files.delete(emptyList(), "root") }
    }

    @Test
    fun linksCannotEscape() {
        val outside = temp.newFolder("outside")
        File(outside, "secret").writeText("s")
        Files.createSymbolicLink(File(root, "root/out").toPath(), outside.toPath())
        assertThrows(IOException::class.java) { files.list(home + "out") }
        assertThrows(IOException::class.java) { files.open(home + "out", "secret") }
        files.delete(home, "out")
        assertTrue(File(outside, "secret").exists())
    }
}
