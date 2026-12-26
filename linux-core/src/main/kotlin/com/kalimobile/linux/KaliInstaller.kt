package com.kalimobile.linux

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.security.MessageDigest

/** Official NetHunter root filesystems; "nano" is the smallest, "minimal" adds more tools. */
enum class Variant(val id: String) { NANO("nano"), MINIMAL("minimal") }

enum class InstallStage { PREPARING, DOWNLOADING, VERIFYING, EXTRACTING, CONFIGURING }

data class InstallProgress(val stage: InstallStage, val done: Long = 0, val total: Long = 0)

class KaliInstaller(
    private val workDir: File,
    private val decompress: (InputStream) -> InputStream,
    private val baseUrl: String = "https://kali.download/nethunter-images/current/rootfs",
    /** Kali redirects to mirrors, sometimes as http: every hop is upgraded to https. */
    private val secure: (URL) -> URL = { URL("https", it.host, it.port, it.file) },
) {
    val rootfs = Rootfs(File(workDir, "rootfs"))

    fun install(arch: KaliArch, variant: Variant, onProgress: (InstallProgress) -> Unit) {
        onProgress(InstallProgress(InstallStage.PREPARING))
        workDir.mkdirs()
        val name = "kali-nethunter-rootfs-${variant.id}-${arch.debianName}.tar.xz"
        val sums = open("$baseUrl/SHA256SUMS").let { c ->
            try { c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
        }
        val expected = checksumFor(sums, name) ?: throw IOException("No checksum published for $name")

        val archive = File(workDir, "$name.part")
        download("$baseUrl/$name", archive, onProgress)
        onProgress(InstallProgress(InstallStage.VERIFYING))
        if (sha256(archive) != expected) {
            archive.delete()
            throw IOException("Checksum mismatch; the download was discarded. Please try again.")
        }

        val staging = Rootfs(File(workDir, "rootfs.staging"))
        staging.delete()
        try {
            archive.inputStream().buffered().use { input ->
                RootfsExtractor(staging.directory).extract(decompress(input)) {
                    if (it % 200 == 0) onProgress(InstallProgress(InstallStage.EXTRACTING, it.toLong()))
                }
            }
            onProgress(InstallProgress(InstallStage.CONFIGURING))
            configure(staging.directory)
            if (!staging.isInstalled) throw IOException("The archive is not a Kali root filesystem")
            rootfs.delete()
            if (!staging.directory.renameTo(rootfs.directory)) throw IOException("Cannot activate rootfs")
            archive.delete()
        } finally {
            staging.delete()
        }
    }

    private fun configure(root: File) {
        fun put(path: String, text: String, executable: Boolean = false) {
            val parts = path.split('/')
            val parent = resolveInRoot(root, parts.dropLast(1)).apply { mkdirs() }
            val file = File(parent, parts.last())
            Files.deleteIfExists(file.toPath()) // resolv.conf is often a dangling link
            file.writeText(text)
            if (executable) file.setExecutable(true, false)
        }
        // Android has no /etc/resolv.conf to share.
        put("etc/resolv.conf", "nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        put("etc/hosts", "127.0.0.1 localhost\n::1 localhost\n")
        // apt cannot switch to its sandbox user without real root.
        put("etc/apt/apt.conf.d/99kali-mobile", "APT::Sandbox::User \"root\";\n")
        // There is no init system, so packages must not start services.
        put("usr/sbin/policy-rc.d", "#!/bin/sh\nexit 101\n", executable = true)
        resolveInRoot(root, listOf("root")).mkdirs()
        resolveInRoot(root, listOf("tmp")).mkdirs()
    }

    private fun open(url: String, from: Long = 0): HttpURLConnection {
        var current = URL(url)
        repeat(8) {
            val connection = current.openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 30_000
            connection.readTimeout = 60_000
            connection.setRequestProperty("Accept-Encoding", "identity")
            if (from > 0) connection.setRequestProperty("Range", "bytes=$from-")
            val code = connection.responseCode
            if (code == 200 || code == 206) return connection
            val location = connection.getHeaderField("Location")
            connection.disconnect()
            if (code !in 300..399 || location == null) throw IOException("Server answered $code for $current")
            current = secure(URL(current, location))
        }
        throw IOException("Too many redirects")
    }

    /** Resumes a partial file when the server supports ranges. */
    private fun download(url: String, part: File, onProgress: (InstallProgress) -> Unit) {
        var existing = part.length()
        val connection = try {
            open(url, existing)
        } catch (e: IOException) {
            if (e.message?.startsWith("Server answered 416") != true) throw e
            return // Already complete; the checksum decides.
        }
        try {
            val resumed = connection.responseCode == 206
            if (!resumed) existing = 0
            val length = connection.contentLengthLong
            val total = if (length >= 0) existing + length else 0
            // Room for the rest of the archive plus roughly five times its size unpacked.
            if (total > 0 && workDir.usableSpace < total - existing + total * 5) {
                throw IOException("Not enough free storage: about ${total * 6 / 1_000_000} MB is needed")
            }
            var done = existing
            var reported = 0L
            connection.inputStream.use { input ->
                java.io.FileOutputStream(part, resumed).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (Thread.currentThread().isInterrupted) throw InterruptedIOException("Cancelled")
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (done - reported > 1_000_000) {
                            reported = done
                            onProgress(InstallProgress(InstallStage.DOWNLOADING, done, total))
                        }
                    }
                }
            }
            if (total > 0 && done < total) throw IOException("Connection lost; try again to resume")
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        fun checksumFor(sums: String, name: String): String? = sums.lineSequence()
            .map { it.trim().split(Regex("\\s+")) }
            .firstOrNull { it.size == 2 && it[1].removePrefix("*") == name }
            ?.get(0)?.lowercase()

        private fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
