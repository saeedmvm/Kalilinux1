package com.kalimobile.linux

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

/** The Kali root filesystem directory. Installing it is Phase 4. */
class Rootfs(val directory: File) {
    val isInstalled: Boolean
        get() = isPresent("etc/os-release") && isPresent("usr/bin/bash")

    /** Links count as present: their absolute targets only resolve inside PRoot. */
    private fun isPresent(path: String) =
        Files.exists(File(directory, path).toPath(), LinkOption.NOFOLLOW_LINKS)

    /** Files.walk never follows symlinks, so a link to shared storage cannot delete user files. */
    fun delete(): Boolean {
        val root = directory.toPath()
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) return true
        Files.walk(root).use { paths ->
            paths.sorted(Comparator.reverseOrder()).forEach { Files.delete(it) }
        }
        return !Files.exists(root, LinkOption.NOFOLLOW_LINKS)
    }

    /** PRoot arguments for a clean login shell inside the rootfs. */
    fun shellArguments(): List<String> = listOf(
        "-r", directory.absolutePath,
        "-0",
        "--link2symlink",
        "--kill-on-exit",
        "-b", "/dev",
        "-b", "/proc",
        "-b", "/sys",
        "-w", "/root",
        "/usr/bin/env", "-i",
        "HOME=/root",
        "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
        "TERM=xterm-256color",
        "LANG=C.UTF-8",
        "/usr/bin/bash", "--login",
    )
}
