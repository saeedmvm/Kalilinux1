package com.kalimobile.app

import android.os.Process
import android.system.Os
import android.system.OsConstants
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.kalimobile.linux.ProcessInfo
import com.kalimobile.linux.ProcessMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Android 12+ may kill apps' child processes beyond about 32 system-wide. */
private const val PHANTOM_LIMIT = 32

@Composable
fun ProcessScreen(modifier: Modifier) {
    val monitor = remember { ProcessMonitor(Process.myUid(), Os.sysconf(OsConstants._SC_CLK_TCK)) }
    var processes by remember { mutableStateOf(emptyList<ProcessInfo>()) }
    var stopping by remember { mutableStateOf<ProcessInfo?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            processes = withContext(Dispatchers.IO) { monitor.snapshot() }
            delay(2_000)
        }
    }

    ScreenList(R.string.processes_title, modifier) {
        item {
            Text("${processes.size} · ${processes.sumOf { it.memoryKb } / 1024} MB")
            if (processes.size > PHANTOM_LIMIT) {
                Text(stringResource(R.string.too_many_processes), color = MaterialTheme.colorScheme.error)
            }
        }
        items(processes, key = { it.pid }) { process ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    val ltr = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr)
                    Text("${process.pid}  ${process.name}")
                    Text("CPU ${process.cpuPercent}% · ${process.memoryKb / 1024} MB", style = ltr)
                    Text(process.command.take(200), style = ltr)
                    if (process.pid != Process.myPid()) {
                        TextButton(onClick = { stopping = process }) { Text(stringResource(R.string.stop)) }
                    }
                }
            }
        }
    }

    stopping?.let { process ->
        AlertDialog(
            onDismissRequest = { stopping = null },
            title = { Text(stringResource(R.string.stop)) },
            text = { Text("${process.pid}  ${process.name}") },
            confirmButton = {
                TextButton(onClick = {
                    stopping = null
                    // Android only lets an app signal processes of its own uid.
                    Process.killProcess(process.pid)
                }) { Text(stringResource(R.string.stop)) }
            },
            dismissButton = {
                TextButton(onClick = { stopping = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
