package com.kalimobile.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kalimobile.desktop.DesktopProfile
import com.kalimobile.desktop.DesktopScript
import com.kalimobile.linux.PRootEngine
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import kotlin.concurrent.thread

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

/** Owns the one long-running PRoot process that installs or runs the desktop. */
class DesktopService : Service() {
    private var process: Process? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val profile = intent?.getStringExtra(EXTRA_PROFILE)?.let(DesktopProfile::valueOf)
        if (intent?.action == ACTION_STOP) {
            finish()
        } else if (process == null) {
            if (profile != null) launch(profile, intent.action == ACTION_INSTALL) else stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun launch(profile: DesktopProfile, install: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(3, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(3, notification())
        }
        DesktopState.status = if (install) DesktopStatus.INSTALLING else DesktopStatus.STARTING
        DesktopState.output = ""
        DesktopState.url = null
        try {
            val rootfs = KaliState.installer(this).rootfs
            check(rootfs.isInstalled) { getString(R.string.desktop_needs_kali) }
            rootfs.write(DesktopScript.PATH, DesktopScript.text, executable = true)
            val script = "/" + DesktopScript.PATH
            val command = if (install) {
                arrayOf(script, "install", profile.id)
            } else {
                val size = if (DesktopState.landscape) "1280x720" else "720x1440"
                arrayOf("/usr/bin/env", "${DesktopScript.APP_FLAG}=1", script, "start", profile.id, size)
            }
            val engine = PRootEngine(File(applicationInfo.nativeLibraryDir), File(filesDir, "linux"))
            val started = engine.start(rootfs.shellArguments(*command))
            process = started
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kalimobile:desktop")
                .apply { acquire(4 * 60 * 60 * 1000L) }
            follow(started)
        } catch (e: IOException) {
            fail(e)
        } catch (e: IllegalStateException) {
            fail(e)
        }
    }

    private fun fail(e: Exception) {
        DesktopState.output = e.message ?: e.toString()
        finish()
    }

    private fun follow(started: Process) {
        thread {
            val lines = ArrayDeque<String>()
            try {
                started.inputStream.bufferedReader().forEachLine { line ->
                    val url = DesktopScript.pageUrl(line)
                    if (url == null) {
                        lines.addLast(line)
                        if (lines.size > 15) lines.removeFirst()
                    }
                    val text = lines.joinToString("\n")
                    mainExecutor.execute {
                        if (process !== started) return@execute
                        DesktopState.output = text
                        if (url != null) {
                            DesktopState.url = url
                            DesktopState.status = DesktopStatus.RUNNING
                        }
                    }
                }
            } catch (_: IOException) {
                // The stream closes when the process is stopped.
            }
            val code = started.waitFor()
            mainExecutor.execute {
                if (process !== started) return@execute
                DesktopState.output = "${DesktopState.output}\nexit $code".trim()
                finish()
            }
        }
    }

    private fun finish() {
        // PRoot takes every process inside the desktop down with it.
        process?.destroyForcibly()
        process = null
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        DesktopState.status = DesktopStatus.IDLE
        DesktopState.url = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (process != null) finish()
        super.onDestroy()
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.tool_desktop), NotificationManager.IMPORTANCE_LOW),
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, DesktopService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_terminal)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.tool_desktop))
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_terminal), getString(R.string.desktop_stop), stop,
                ).build(),
            )
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "desktop"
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
