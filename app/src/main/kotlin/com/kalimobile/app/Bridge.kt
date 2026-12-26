package com.kalimobile.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kalimobile.bridge.BridgeClient
import com.kalimobile.bridge.BridgeServer
import com.kalimobile.bridge.HardwareReader
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Owns the server behind the `kalimobile` command. Off until the user turns it on. */
object Bridge {
    private const val PREFS = "bridge"
    private const val KEY = "enabled"
    private const val LOG_LIMIT = 100

    var enabled by mutableStateOf(false)
        private set
    var log by mutableStateOf<List<String>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var server: BridgeServer? = null

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
        record(context.applicationContext, if (value) "bridge turned on" else "bridge turned off")
        sync(context)
    }

    /** Makes the server and the files inside Kali match the user's choice. Main thread. */
    fun sync(context: Context) {
        val app = context.applicationContext
        enabled = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
        log = readLog(app)
        error = null
        try {
            val rootfs = KaliState.installer(app).rootfs
            if (!enabled) {
                server?.close()
                server = null
                if (rootfs.isInstalled) rootfs.remove(BridgeClient.CONFIG_PATH)
                return
            }
            val running = server ?: BridgeServer(
                HardwareReader(app)::read,
                { entry -> app.mainExecutor.execute { record(app, entry) } },
            ).also { server = it }
            if (rootfs.isInstalled) {
                rootfs.write(BridgeClient.SCRIPT_PATH, BridgeClient.SCRIPT, executable = true)
                rootfs.write(BridgeClient.CONFIG_PATH, BridgeClient.config(running))
            }
        } catch (e: IOException) {
            error = e.message ?: e.toString()
        }
    }

    private fun logFile(context: Context) = File(context.filesDir, "bridge.log")

    private fun readLog(context: Context): List<String> =
        logFile(context).takeIf { it.isFile }?.readLines()?.takeLast(LOG_LIMIT).orEmpty()

    /** Sensitive actions, shown under Settings and in the Hardware tab. */
    fun record(context: Context, entry: String) {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        log = (readLog(context) + "$time  $entry").takeLast(LOG_LIMIT)
        logFile(context).writeText(log.joinToString("\n", postfix = "\n"))
    }
}
