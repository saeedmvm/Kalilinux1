package com.kalimobile.app

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kalimobile.desktop.DesktopProfile
import com.kalimobile.desktop.DesktopScript
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

enum class DesktopStatus { IDLE, INSTALLING, STARTING, RUNNING }

/** Observable by the UI; written on the main thread only. */
object DesktopState {
    var status by mutableStateOf(DesktopStatus.IDLE)
    var output by mutableStateOf("")
    var url by mutableStateOf<String?>(null)
    var landscape by mutableStateOf(false)

    fun isInstalled(context: Context, profile: DesktopProfile): Boolean {
        val root = KaliState.installer(context).rootfs.directory
        return DesktopScript.requiredFiles(profile).all {
            Files.exists(File(root, it).toPath(), LinkOption.NOFOLLOW_LINKS)
        }
    }
}

/** Installs or runs the desktop. */
class DesktopService : ProotService(3, R.string.tool_desktop) {
    private val output = OutputTail()

    override val stopAction = ACTION_STOP

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val profile = intent?.getStringExtra(EXTRA_PROFILE)?.let(DesktopProfile::valueOf)
        if (intent?.action == ACTION_STOP) {
            end()
        } else if (!running) {
            if (profile != null) launch(profile, intent.action == ACTION_INSTALL) else stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun launch(profile: DesktopProfile, install: Boolean) {
        DesktopState.status = if (install) DesktopStatus.INSTALLING else DesktopStatus.STARTING
        DesktopState.output = ""
        DesktopState.url = null
        output.clear()
        val script = "/" + DesktopScript.PATH
        val command = if (install) {
            arrayOf(script, "install", profile.id)
        } else {
            val size = if (DesktopState.landscape) "1280x720" else "720x1440"
            arrayOf("/usr/bin/env", "${DesktopScript.APP_FLAG}=1", script, "start", profile.id, size)
        }
        run(*command) { it.write(DesktopScript.PATH, DesktopScript.text, executable = true) }
    }

    override fun onLine(line: String): () -> Unit {
        val url = DesktopScript.pageUrl(line)
        if (url != null) {
            return {
                DesktopState.url = url
                DesktopState.status = DesktopStatus.RUNNING
            }
        }
        val text = output.add(line)
        return { DesktopState.output = text }
    }

    override fun onEnd(exitCode: Int?, error: String?) {
        val note = error ?: exitCode?.let { "exit $it" }
        if (note != null) DesktopState.output = "${DesktopState.output}\n$note".trim()
        DesktopState.status = DesktopStatus.IDLE
        DesktopState.url = null
    }

    companion object {
        private const val EXTRA_PROFILE = "profile"
        private const val ACTION_INSTALL = "install"
        private const val ACTION_START = "start"
        private const val ACTION_STOP = "stop"

        private fun intent(context: Context, action: String) =
            Intent(context, DesktopService::class.java).setAction(action)

        fun install(context: Context, profile: DesktopProfile) {
            context.startForegroundService(intent(context, ACTION_INSTALL).putExtra(EXTRA_PROFILE, profile.name))
        }

        fun start(context: Context, profile: DesktopProfile) {
            context.startForegroundService(intent(context, ACTION_START).putExtra(EXTRA_PROFILE, profile.name))
        }

        fun stop(context: Context) {
            context.startService(intent(context, ACTION_STOP))
        }
    }
}
