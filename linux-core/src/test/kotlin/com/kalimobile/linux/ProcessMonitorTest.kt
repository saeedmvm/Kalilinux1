package com.kalimobile.linux

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProcessMonitorTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun process(proc: File, pid: Int, uid: Int, ticks: Int) {
        val folder = File(proc, "$pid").apply { mkdirs() }
        File(folder, "status").writeText("Name:\tbash\nUid:\t$uid\t$uid\t$uid\t$uid\nVmRSS:\t  2048 kB\n")
        File(folder, "stat").writeText("$pid (ba) sh) S 1 1 1 0 -1 0 0 0 0 0 $ticks 0 0 0\n")
        File(folder, "cmdline").writeText("/usr/bin/bash\u0000--login\u0000")
    }

    @Test
    fun listsOwnProcessesWithCpuUse() {
        val proc = temp.newFolder("proc")
        var time = 1_000_000_000L
        process(proc, 10, uid = 500, ticks = 100)
        process(proc, 11, uid = 0, ticks = 100)
        File(proc, "self").mkdir()
        val monitor = ProcessMonitor(500, 100, proc) { time }
        assertEquals(listOf(10), monitor.snapshot().map { it.pid })
        process(proc, 10, uid = 500, ticks = 150)
        time += 1_000_000_000L
        val info = monitor.snapshot().single()
        assertEquals(50, info.cpuPercent)
        assertEquals(2048L, info.memoryKb)
        assertEquals("/usr/bin/bash --login", info.command)
    }
}
