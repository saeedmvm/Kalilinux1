package com.kalimobile.bridge

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager

data class AccessPoint(
    val ssid: String,
    val bssid: String,
    val signalDbm: Int,
    val frequencyMhz: Int,
    val capabilities: String,
)

data class Connection(
    val ssid: String,
    val bssid: String,
    val signalDbm: Int,
    val linkMbps: Int,
    val frequencyMhz: Int,
)

/**
 * Ordinary station-mode information. Android only reveals network names to apps holding precise
 * location while location is switched on. This is not monitor mode.
 */
@SuppressLint("MissingPermission") // every location-guarded call checks hasPermission first
@Suppress("DEPRECATION") // connectionInfo and startScan still work and cover Android 10-16
class WifiReader(private val context: Context) {
    private val wifi = context.applicationContext.getSystemService(WifiManager::class.java)

    val hasPermission: Boolean
        get() = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    val locationOn: Boolean
        get() = context.getSystemService(LocationManager::class.java).isLocationEnabled

    val wifiOn: Boolean get() = wifi.isWifiEnabled

    fun connection(): Connection? {
        if (!hasPermission) return null
        val info = wifi.connectionInfo ?: return null
        if (info.networkId == -1 && info.bssid == null) return null
        return Connection(
            info.ssid.removeSurrounding("\""),
            info.bssid.orEmpty(),
            info.rssi,
            info.linkSpeed,
            info.frequency,
        )
    }

    /** False when Android throttles scanning (four per two minutes); old results remain. */
    fun requestScan(): Boolean = hasPermission && wifi.startScan()

    fun results(): List<AccessPoint> {
        if (!hasPermission) return emptyList()
        return wifi.scanResults
            .map { AccessPoint(it.SSID.orEmpty(), it.BSSID.orEmpty(), it.level, it.frequency, it.capabilities.orEmpty()) }
            .sortedByDescending { it.signalDbm }
    }
}
