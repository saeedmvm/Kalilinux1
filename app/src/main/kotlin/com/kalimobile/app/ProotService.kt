package com.kalimobile.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.annotation.StringRes
import com.kalimobile.linux.PRootEngine
import com.kalimobile.linux.Rootfs
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread

/** A foreground service that owns one long-running PRoot process. */
abstract class ProotService(private val notificationId: Int, @StringRes private val title: Int) : Service() {
    private var process: Process? = null
    private var wakeLock: PowerManager.WakeLock? = null

    protected val running: Boolean get() = process != null

    /** The action the notification's Stop button sends. */
    protected abstract val stopAction: String

    /** Each output line, on a background thread. The result is applied on the main thread. */
    protected abstract fun onLine(line: String): () -> Unit

    /** Called once when the process is over, with its exit code, or null if it was stopped or never ran. */
    protected abstract fun onEnd(exitCode: Int?, error: String?)

    override fun onBind(intent: Intent?): IBinder? = null

    /** [prepare] writes files the command needs; its errors are reported like the process's own. */
    protected fun run(vararg command: String, prepare: (Rootfs) -> Unit = {}) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(notificationId, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(notificationId, notification())
        }
        try {
            val rootfs = KaliState.installer(this).rootfs
            check(rootfs.isInstalled) { getString(R.string.desktop_needs_kali) }
            prepare(rootfs)
            val engine = PRootEngine(File(applicationInfo.nativeLibraryDir), File(filesDir, "linux"))
            val started = engine.start(rootfs.shellArguments(*command))
            process = started
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kalimobile:proot")
                .apply { acquire(4 * 60 * 60 * 1000L) }
            follow(started)
        } catch (e: IOException) {
            end(null, e.message ?: e.toString())
        } catch (e: IllegalStateException) {
            end(null, e.message ?: e.toString())
        }
    }

    private fun follow(started: Process) {
        thread {
            try {
                started.inputStream.bufferedReader().forEachLine { line ->
                    val apply = onLine(line)
                    mainExecutor.execute { if (process === started) apply() }
                }
            } catch (_: IOException) {
                // The stream closes when the process is stopped.
            }
            val code = started.waitFor()
            mainExecutor.execute { if (process === started) end(code, null) }
        }
    }

    protected fun end(exitCode: Int? = null, error: String? = null) {
        // PRoot takes every process it traces down with it.
        process?.destroyForcibly()
        process = null
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        onEnd(exitCode, error)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (running) end()
        super.onDestroy()
    }

    private fun notification(): Notification {
        val channel = "proot$notificationId"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, getString(title), NotificationManager.IMPORTANCE_LOW),
        )
        val stop = PendingIntent.getService(
            this, notificationId, Intent(this, javaClass).setAction(stopAction), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_terminal)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(title))
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_terminal), getString(R.string.desktop_stop), stop,
                ).build(),
            )
            .setOngoing(true)
            .build()
    }
}

/** The last lines of a process, for the screen. */
class OutputTail(private val limit: Int = 15) {
    private val lines = ArrayDeque<String>()

    @Synchronized
    fun add(line: String): String {
        lines.addLast(line)
        if (lines.size > limit) lines.removeFirst()
        return lines.joinToString("\n")
    }

    @Synchronized
    fun clear() = lines.clear()
}
