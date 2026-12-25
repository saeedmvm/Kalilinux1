package com.kalimobile.bridge

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs

data class DeviceSnapshot(
    val model: String,
    val androidVersion: String,
    val sdk: Int,
    val abis: List<String>,
    val availableRam: Long,
    val totalRam: Long,
    val freeStorage: Long,
    val totalStorage: Long,
)

/** Public APIs only; none of these values needs a runtime permission. */
class DeviceInfoReader(private val context: Context) {
    fun read(): DeviceSnapshot {
        val memory = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        val storage = StatFs(context.filesDir.absolutePath)
        return DeviceSnapshot(
            model = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = Build.VERSION.RELEASE,
            sdk = Build.VERSION.SDK_INT,
            abis = Build.SUPPORTED_ABIS.toList(),
            availableRam = memory.availMem,
            totalRam = memory.totalMem,
            freeStorage = storage.availableBytes,
            totalStorage = storage.totalBytes,
        )
    }
}
