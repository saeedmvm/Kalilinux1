package com.kalimobile.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kalimobile.linux.InstallProgress
import com.kalimobile.linux.KaliArch
import com.kalimobile.linux.KaliInstaller
import com.kalimobile.linux.PRootEngine
import com.kalimobile.linux.Variant
import com.kalimobile.linux.xzStream
import java.io.File
import kotlin.concurrent.thread

/** Observable by the UI; lives as long as the process. */
object KaliState {
    var busy by mutableStateOf(false)
    var progress by mutableStateOf<InstallProgress?>(null)
    var log by mutableStateOf<String?>(null)
    var installed by mutableStateOf(false)

    fun installer(context: Context) = KaliInstaller(File(context.filesDir, "linux"), ::xzStream)

    fun refresh(context: Context) {
        installed = installer(context).rootfs.isInstalled
    }
}

enum class KaliJob { INSTALL_NANO, INSTALL_MINIMAL, BASE_PACKAGES, DELETE }

/** Long jobs run in a foreground service so Android keeps the process while you switch apps. */
class KaliService : Service() {
    private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            worker?.interrupt()
            if (worker == null) stopSelf()
            return START_NOT_STICKY
        }
        val job = intent?.getStringExtra(EXTRA_JOB)?.let(KaliJob::valueOf)
        if (job == null || worker != null) return START_NOT_STICKY

        startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        KaliState.busy = true
        KaliState.log = null
        KaliState.progress = null
        val wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kalimobile:job")
        wakeLock.acquire(2 * 60 * 60 * 1000L)

        worker = thread {
            try {
                perform(job)
            } catch (e: InterruptedException) {
                KaliState.log = getString(R.string.cancelled)
            } catch (e: Exception) {
                // Shown on screen so it can be reported.
                KaliState.log = e.message ?: e.toString()
            } catch (e: OutOfMemoryError) {
                KaliState.log = getString(R.string.out_of_memory)
            } finally {
                KaliState.refresh(this)
                KaliState.progress = null
                KaliState.busy = false
                if (wakeLock.isHeld) wakeLock.release()
                mainExecutor.execute {
                    worker = null
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun perform(job: KaliJob) {
        val installer = KaliState.installer(this)
        when (job) {
            KaliJob.INSTALL_NANO, KaliJob.INSTALL_MINIMAL -> {
                val arch = KaliArch.fromAbis(Build.SUPPORTED_ABIS.toList())
                    ?: error(getString(R.string.unsupported))
                val variant = if (job == KaliJob.INSTALL_NANO) Variant.NANO else Variant.MINIMAL
                installer.install(arch, variant) { KaliState.progress = it }
                KaliState.log = getString(R.string.install_done)
            }
            KaliJob.BASE_PACKAGES -> {
                val engine = PRootEngine(File(applicationInfo.nativeLibraryDir), File(filesDir, "linux"))
                val script = "export DEBIAN_FRONTEND=noninteractive; apt-get update && " +
                    "apt-get install -y --no-install-recommends ca-certificates curl nano"
                val result = engine.run(
                    installer.rootfs.shellArguments("/usr/bin/bash", "-c", script),
                    timeoutSeconds = 3600,
                )
                KaliState.log = "exit ${result.exitCode}\n${result.output}"
            }
            KaliJob.DELETE -> installer.rootfs.delete()
        }
    }

    /** Android 15 limits dataSync services to six hours a day. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        worker?.interrupt()
        stopSelf()
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.kali_title), NotificationManager.IMPORTANCE_LOW),
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_terminal)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.working))
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "kali"
        private const val EXTRA_JOB = "job"
        private const val ACTION_CANCEL = "cancel"

        fun start(context: Context, job: KaliJob) {
            context.startForegroundService(
                Intent(context, KaliService::class.java).putExtra(EXTRA_JOB, job.name),
            )
        }

        fun cancel(context: Context) {
            context.startService(Intent(context, KaliService::class.java).setAction(ACTION_CANCEL))
        }
    }
}
