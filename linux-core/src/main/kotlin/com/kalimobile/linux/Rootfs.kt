package com.kalimobile.linux

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.FileVisitResult
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/** The Kali root filesystem directory. Installing it is Phase 4. */
class Rootfs(val directory: File) {
    val isInstalled: Boolean
        get() = isPresent("etc/os-release") && isPresent("usr/bin/bash")

    /** Links count as present: their absolute targets only resolve inside PRoot. */
    private fun isPresent(path: String) =
        Files.exists(File(directory, path).toPath(), LinkOption.NOFOLLOW_LINKS)

    /** Writes a file inside the rootfs; symlinks cannot redirect it outside. */
    fun write(path: String, text: String, executable: Boolean = false) {
        val file = entry(path)
        Files.deleteIfExists(file.toPath())
        file.writeText(text)
        if (executable) file.setExecutable(true, false)
    }

    fun remove(path: String) {
        Files.deleteIfExists(entry(path).toPath())
    }

    private fun entry(path: String): File {
        val parts = path.split('/')
        val parent = resolveInRoot(directory, parts.dropLast(1))
        parent.mkdirs()
        return File(parent, parts.last())
    }

    /** walkFileTree never follows symlinks, so a link to shared storage cannot delete user files. */
    fun delete(): Boolean {
        val root = directory.toPath()
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) return true
        Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                // A package may leave read-only directories behind.
                dir.toFile().setReadable(true)
                dir.toFile().setWritable(true)
                dir.toFile().setExecutable(true)
                return FileVisitResult.CONTINUE
            }

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                Files.delete(file)
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                Files.delete(dir)
                return FileVisitResult.CONTINUE
            }
        })
        return !Files.exists(root, LinkOption.NOFOLLOW_LINKS)
    }

    /** Android has no /dev/shm; desktop programs get a directory inside the rootfs instead. */
    private fun sharedMemory(): File {
        val shm = File(resolveInRoot(directory, listOf("tmp")), "shm")
        if (isInstalled) shm.mkdirs()
        return shm
    }

    /** PRoot arguments for a clean login shell inside the rootfs. */
    fun shellArguments(vararg command: String = arrayOf("/usr/bin/bash", "--login")): List<String> = listOf(
        "-r", directory.absolutePath,
        "-0",
        "--link2symlink",
        "--kill-on-exit",
        // System V shared memory, which Android kernels usually lack and X programs use.
        "--sysvipc",
        "-b", "/dev",
        "-b", "/proc",
        "-b", "/sys",
        "-b", "${sharedMemory().absolutePath}:/dev/shm",
        "-w", "/root",
        "/usr/bin/env", "-i",
        "HOME=/root",
        "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
        "TERM=xterm-256color",
        "LANG=C.UTF-8",
        // Image loading (icons) sandboxes itself with bwrap, which cannot work under PRoot; without this
        // desktop programs abort. Kali is still confined by the Android app sandbox.
        "GLYCIN_DISABLE_SANDBOX=i-know-the-risks",
        "PROMPT_COMMAND=history -a",
    ) + command
}
