package com.kalimobile.linux

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.LinkOption

data class FileEntry(val name: String, val isDirectory: Boolean, val isLink: Boolean, val size: Long)

/**
 * File operations inside the rootfs. Paths are lists of names from Linux "/"; symlinks are
 * followed as Linux would, so nothing can reach Android files outside [root].
 */
class FileSpace(private val root: File) {
    fun list(directory: List<String>): List<FileEntry> {
        val folder = resolveInRoot(root, directory)
        val children = folder.listFiles() ?: throw IOException("Cannot read this folder")
        return children.map { child ->
            val link = Files.isSymbolicLink(child.toPath())
            val target = if (link) resolveInRoot(root, directory + child.name) else child
            FileEntry(child.name, target.isDirectory, link, if (target.isFile) target.length() else 0)
        }.sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun createFolder(directory: List<String>, name: String) {
        if (!child(directory, name).mkdir()) throw IOException("Cannot create $name")
    }

    fun rename(directory: List<String>, name: String, newName: String) {
        protect(directory, name)
        val target = child(directory, newName)
        if (exists(target)) throw IOException("$newName already exists")
        Files.move(child(directory, name).toPath(), target.toPath())
    }

    /** Removes a link itself, never what it points to. */
    fun delete(directory: List<String>, name: String) {
        protect(directory, name)
        Rootfs(child(directory, name)).delete()
    }

    /** Copies into the folder without overwriting; returns the name used. */
    fun import(directory: List<String>, suggestedName: String, input: InputStream): String {
        val clean = suggestedName.filter { it != '/' && !it.isISOControl() }
            .takeUnless { it.isBlank() || it == "." || it == ".." } ?: "file"
        val dot = clean.lastIndexOf('.').takeIf { it > 0 } ?: clean.length
        var name = clean
        var number = 1
        while (exists(child(directory, name))) {
            name = "${clean.substring(0, dot)} (${number++})${clean.substring(dot)}"
        }
        val target = child(directory, name)
        val partial = File.createTempFile(".import", ".part", target.parentFile)
        try {
            partial.outputStream().use { input.copyTo(it) }
            if (!partial.renameTo(target)) throw IOException("Cannot save $name")
        } finally {
            partial.delete()
        }
        return name
    }

    fun open(directory: List<String>, name: String): InputStream {
        val file = resolveInRoot(root, directory + name)
        if (!file.isFile) throw IOException("$name is not a regular file")
        return file.inputStream()
    }

    private fun child(directory: List<String>, name: String): File {
        if (name.isBlank() || name == "." || name == ".." || '/' in name || '\u0000' in name) {
            throw IOException("Invalid name")
        }
        return File(resolveInRoot(root, directory), name)
    }

    private fun exists(file: File) = Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS)

    /** Deleting or renaming /usr, /etc and friends would destroy the installation. */
    private fun protect(directory: List<String>, name: String) {
        if (resolveInRoot(root, directory) == root) throw IOException("/$name is part of the system")
    }
}
