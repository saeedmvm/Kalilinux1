package com.kalimobile.linux

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/**
 * Resolves [parts] as a chroot would: symlinks (absolute or relative) and ".." can never
 * lead outside [root].
 */
internal fun resolveInRoot(root: File, parts: List<String>): File {
    val base: Path = root.toPath()
    var current = base
    val queue = ArrayDeque(parts)
    var links = 0
    while (queue.isNotEmpty()) {
        when (val part = queue.removeFirst()) {
            "", "." -> Unit
            ".." -> if (current != base) current = current.parent
            else -> {
                val next = current.resolve(part)
                if (Files.isSymbolicLink(next)) {
                    if (++links > 40) throw IOException("Too many symbolic links: $part")
                    val target = Files.readSymbolicLink(next).toString()
                    if (target.startsWith("/")) current = base
                    queue.addAll(0, target.split('/'))
                } else {
                    current = next
                }
            }
        }
    }
    return current.toFile()
}
