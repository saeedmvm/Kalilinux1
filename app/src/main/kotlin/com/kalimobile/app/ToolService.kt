package com.kalimobile.app

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kalimobile.security.ToolCatalog

/** Observable by the UI; written on the main thread only. */
object ToolState {
    /** The package apt is working on. */
    var busy by mutableStateOf<String?>(null)
    var last by mutableStateOf<String?>(null)
    var output by mutableStateOf("")
}

/** Installs or removes one catalog tool with apt. */
class ToolService : ProotService(4, R.string.tool_packages) {
    private val output = OutputTail()

    override val stopAction = ACTION_STOP

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Only names from the catalog ever reach the shell.
        val name = ToolCatalog.tools.map { it.packageName }.find { it == intent?.getStringExtra(EXTRA_PACKAGE) }
        if (intent?.action == ACTION_STOP) {
            end()
        } else if (!running) {
            if (name == null) {
                stopSelf()
            } else {
                ToolState.busy = name
                ToolState.last = name
                ToolState.output = ""
                this.output.clear()
                val steps = if (intent?.action == ACTION_REMOVE) {
                    "apt-get remove -y $name"
                } else {
                    val extras = ToolCatalog.tools.first { it.packageName == name }.extras
                    "apt-get update && apt-get install -y --no-install-recommends " +
                        (listOf(name) + extras).joinToString(" ")
                }
                run("/usr/bin/bash", "-c", "export DEBIAN_FRONTEND=noninteractive; dpkg --configure -a && $steps")
            }
        }
        return START_NOT_STICKY
    }

    override fun onLine(line: String): () -> Unit {
        val text = output.add(line)
        return { ToolState.output = text }
    }

    override fun onEnd(exitCode: Int?, error: String?) {
        val note = error ?: exitCode?.let { "exit $it" }
        if (note != null) ToolState.output = "${ToolState.output}\n$note".trim()
        ToolState.busy = null
    }

    companion object {
        private const val EXTRA_PACKAGE = "package"
        private const val ACTION_INSTALL = "install"
        private const val ACTION_REMOVE = "remove"
        private const val ACTION_STOP = "stop"

        private fun intent(context: Context, action: String) =
            Intent(context, ToolService::class.java).setAction(action)

        fun install(context: Context, name: String) {
            context.startForegroundService(intent(context, ACTION_INSTALL).putExtra(EXTRA_PACKAGE, name))
        }

        fun remove(context: Context, name: String) {
            context.startForegroundService(intent(context, ACTION_REMOVE).putExtra(EXTRA_PACKAGE, name))
        }

        fun stop(context: Context) {
            context.startService(intent(context, ACTION_STOP))
        }
    }
}
