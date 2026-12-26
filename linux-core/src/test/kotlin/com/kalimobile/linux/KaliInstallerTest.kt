package com.kalimobile.linux

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.ServerSocket
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.concurrent.thread
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.archivers.tar.TarConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KaliInstallerTest {
    @get:Rule
    val temp = TemporaryFolder()

    private class Tar {
        private val bytes = ByteArrayOutputStream()
        private val out = TarArchiveOutputStream(bytes)

        fun file(name: String, text: String = "x", mode: Int = 493) = apply {
            val entry = TarArchiveEntry(name)
            entry.size = text.toByteArray().size.toLong()
            entry.mode = mode
            out.putArchiveEntry(entry)
            out.write(text.toByteArray())
            out.closeArchiveEntry()
        }

        fun link(name: String, target: String, type: Byte = TarConstants.LF_SYMLINK) = apply {
            val entry = TarArchiveEntry(name, type)
            entry.linkName = target
            out.putArchiveEntry(entry)
            out.closeArchiveEntry()
        }

        fun build(): ByteArray {
            out.close()
            return bytes.toByteArray()
        }
    }

    @Test
    fun extractsWithPrefixLinksAndModes() {
        val target = temp.newFolder("root")
        val tar = Tar().file("kali-arm64/usr/bin/bash")
            .link("kali-arm64/bin", "usr/bin")
            .link("kali-arm64/usr/bin/rbash", "kali-arm64/usr/bin/bash", TarConstants.LF_LINK)
            .file("kali-arm64/bin/ls").build()
        RootfsExtractor(target).extract(tar.inputStream())
        assertTrue(File(target, "usr/bin/bash").canExecute())
        assertEquals("x", File(target, "usr/bin/rbash").readText())
        assertTrue(File(target, "usr/bin/ls").exists())
    }

    @Test
    fun hostileArchivesStayInsideTheTarget() {
        val outside = temp.newFolder("outside")
        val target = temp.newFolder("root")
        val tar = Tar()
            .link("etc/abs", outside.absolutePath).file("etc/abs/a")
            .link("etc/rel", "../../outside").file("etc/rel/b").build()
        RootfsExtractor(target).extract(tar.inputStream())
        assertEquals(0, outside.list()!!.size)
        val traversal = Tar().file("etc/../../evil").build()
        assertThrows(IOException::class.java) {
            RootfsExtractor(temp.newFolder("r2")).extract(traversal.inputStream())
        }
    }

    /** Answers one request per connection; redirects the image once, like the Kali mirrors. */
    private fun serve(files: Map<String, ByteArray>): ServerSocket {
        val server = ServerSocket(0)
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = try { server.accept() } catch (e: IOException) { break }
                socket.use {
                    val reader = it.getInputStream().bufferedReader()
                    val path = reader.readLine().split(" ")[1]
                    while (reader.readLine().isNotEmpty()) Unit
                    val body = files[path.substringAfterLast('/')]!!
                    val head = if (path.endsWith(".xz") && !path.startsWith("/mirror")) {
                        "HTTP/1.1 302 Found\r\nLocation: /mirror$path\r\nContent-Length: 0"
                    } else {
                        "HTTP/1.1 200 OK\r\nContent-Length: ${body.size}"
                    }
                    it.getOutputStream().write("$head\r\nConnection: close\r\n\r\n".toByteArray())
                    if ("200" in head) it.getOutputStream().write(body)
                }
            }
        }
        return server
    }

    private val name = "kali-nethunter-rootfs-nano-arm64.tar.xz"

    private fun installer(server: ServerSocket) = KaliInstaller(
        temp.newFolder(), { it }, "http://127.0.0.1:${server.localPort}", { it },
    )

    @Test
    fun installsAVerifiedImage() {
        val image = Tar().file("kali-arm64/etc/os-release").file("kali-arm64/usr/bin/bash")
            .link("kali-arm64/etc/resolv.conf", "/run/missing").build()
        val hash = MessageDigest.getInstance("SHA-256").digest(image).joinToString("") { "%02x".format(it) }
        serve(mapOf(name to image, "SHA256SUMS" to "$hash  $name\n".toByteArray())).use { server ->
            val installer = installer(server)
            installer.install(KaliArch.ARM64, Variant.NANO) {}
            assertTrue(installer.rootfs.isInstalled)
            val resolv = File(installer.rootfs.directory, "etc/resolv.conf")
            assertFalse(Files.isSymbolicLink(resolv.toPath()))
            assertTrue("nameserver" in resolv.readText())
        }
    }

    @Test
    fun rejectsAWrongChecksum() {
        val sums = "${"0".repeat(64)}  $name\n".toByteArray()
        serve(mapOf(name to Tar().file("etc/x").build(), "SHA256SUMS" to sums)).use { server ->
            val installer = installer(server)
            assertThrows(IOException::class.java) { installer.install(KaliArch.ARM64, Variant.NANO) {} }
            assertFalse(installer.rootfs.directory.exists())
        }
    }
}
