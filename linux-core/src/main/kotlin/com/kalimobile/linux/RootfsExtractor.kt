package com.kalimobile.linux

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermission
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream

/** Unpacks an uncompressed rootfs tar stream. Entries can never be written outside the target. */
class RootfsExtractor(private val target: File) {
    private var prefix: List<String>? = null

    fun extract(tar: InputStream, onEntry: (Int) -> Unit = {}) {
        target.mkdirs()
        var count = 0
        TarArchiveInputStream(tar).use { stream ->
            while (true) {
                if (Thread.currentThread().isInterrupted) throw InterruptedIOException("Cancelled")
                val entry = stream.nextEntry ?: break
                val parts = relativeParts(entry.name) ?: continue
                write(entry, parts, stream)
                onEntry(++count)
            }
        }
        if (count == 0) throw IOException("The archive contains no root filesystem")
    }

    /** Strips the wrapping folder (for example "kali-arm64/") that precedes usr, etc, ... */
    private fun relativeParts(name: String): List<String>? {
        val parts = name.split('/').filter { it.isNotEmpty() && it != "." }
        if (".." in parts) throw IOException("Unsafe path in archive: $name")
        val known = prefix ?: run {
            val start = parts.indexOfFirst { it in TOP_LEVEL }
            if (start < 0) return null
            parts.take(start).also { prefix = it }
        }
        if (parts.size <= known.size || parts.subList(0, known.size) != known) return null
        return parts.drop(known.size)
    }

    private fun write(entry: TarArchiveEntry, parts: List<String>, data: InputStream) {
        val parent = resolveInRoot(target, parts.dropLast(1))
        parent.mkdirs()
        val file = File(parent, parts.last())
        val path = file.toPath()
        when {
            entry.isDirectory -> {
                if (Files.isSymbolicLink(path)) return
                if (!file.isDirectory && !file.mkdir()) throw IOException("Cannot create $file")
                setMode(file, entry.mode or OWNER_ALL)
            }
            entry.isSymbolicLink -> {
                Files.deleteIfExists(path)
                Files.createSymbolicLink(path, File(entry.linkName).toPath())
            }
            // Android forbids hard links for apps, so they become copies.
            entry.isLink -> {
                val link = relativeParts(entry.linkName) ?: return
                val source = File(resolveInRoot(target, link.dropLast(1)), link.last())
                Files.copy(
                    source.toPath(), path, LinkOption.NOFOLLOW_LINKS,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES,
                )
            }
            entry.isFile -> {
                Files.deleteIfExists(path)
                file.outputStream().use { data.copyTo(it) }
                setMode(file, entry.mode or OWNER_READ_WRITE)
            }
            // Device nodes and pipes are skipped: /dev is bound from Android.
        }
    }

    private fun setMode(file: File, mode: Int) {
        val order = PosixFilePermission.values() // OWNER_READ (0400) ... OTHERS_EXECUTE (0001)
        val permissions = order.filterIndexed { index, _ -> mode and (256 shr index) != 0 }
        Files.setPosixFilePermissions(file.toPath(), permissions.toSet())
    }

    private companion object {
        const val OWNER_ALL = 448 // 0700
        const val OWNER_READ_WRITE = 384 // 0600
        val TOP_LEVEL = setOf(
            "bin", "boot", "dev", "etc", "home", "lib", "lib32", "lib64", "media", "mnt", "opt",
            "proc", "root", "run", "sbin", "srv", "sys", "tmp", "usr", "var",
        )
    }
}
