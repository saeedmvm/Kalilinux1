package com.kalimobile.linux

import java.io.File
import java.io.IOException

data class ProcessInfo(
    val pid: Int,
    val name: String,
    val command: String,
    val memoryKb: Long,
    val cpuPercent: Int,
)

/**
 * The processes belonging to this app (its own uid): the app, PRoot and everything running inside
 * Kali. CPU use is measured between two calls of [snapshot].
 */
class ProcessMonitor(
    private val uid: Int,
    private val ticksPerSecond: Long = 100,
    private val proc: File = File("/proc"),
    private val nanoTime: () -> Long = System::nanoTime,
) {
    private var previousTicks = emptyMap<Int, Long>()
    private var previousTime = 0L

    fun snapshot(): List<ProcessInfo> {
        val now = nanoTime()
        val seconds = (now - previousTime) / 1e9
        val ticks = mutableMapOf<Int, Long>()
        val result = proc.list().orEmpty().mapNotNull { it.toIntOrNull() }.mapNotNull { pid ->
            try {
                read(pid)?.let { (info, used) ->
                    ticks[pid] = used
                    val before = previousTicks[pid]
                    val percent = if (before == null || seconds <= 0) {
                        0
                    } else {
                        ((used - before) * 100 / (ticksPerSecond * seconds)).toInt().coerceAtLeast(0)
                    }
                    info.copy(cpuPercent = percent)
                }
            } catch (e: IOException) {
                null // The process ended while we were reading it.
            }
        }
        previousTicks = ticks
        previousTime = now
        return result.sortedByDescending { it.memoryKb }
    }

    private fun read(pid: Int): Pair<ProcessInfo, Long>? {
        val folder = File(proc, "$pid")
        val status = File(folder, "status").readLines().associate {
            it.substringBefore(':') to it.substringAfter(':').trim()
        }
        if (status["Uid"]?.split(Regex("\\s+"))?.firstOrNull()?.toIntOrNull() != uid) return null
        // Fields after the ")" of the command name: state is first, utime and stime are 12th and 13th.
        val fields = File(folder, "stat").readText().substringAfterLast(") ").split(' ')
        val used = (fields.getOrNull(11)?.toLongOrNull() ?: 0) + (fields.getOrNull(12)?.toLongOrNull() ?: 0)
        val command = File(folder, "cmdline").readText().replace('\u0000', ' ').trim()
        val memory = status["VmRSS"]?.substringBefore(' ')?.toLongOrNull() ?: 0
        val name = status["Name"].orEmpty()
        return ProcessInfo(pid, name, command.ifEmpty { name }, memory, 0) to used
    }
}
