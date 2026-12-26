package com.kalimobile.bridge

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import java.io.File
import java.io.IOException
import java.util.Locale

/** "key: value" reports from public APIs, shared by the app screen and the Linux command. */
class HardwareReader(private val context: Context) {
    fun read(command: BridgeCommand): String = when (command) {
        BridgeCommand.BATTERY -> battery()
        BridgeCommand.DEVICE -> device()
        BridgeCommand.MEMORY -> memory()
        BridgeCommand.STORAGE -> storage()
        BridgeCommand.CPU -> cpu()
        BridgeCommand.SENSORS -> sensors()
        BridgeCommand.NETWORK -> network()
    }

    private fun battery(): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return "unavailable"
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = when (intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "not charging"
            else -> "unknown"
        }
        return lines(
            "level" to "${level * 100 / scale}%",
            "status" to status,
            "temperature" to "${intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0} C",
            "voltage" to "${intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)} mV",
        )
    }

    private fun device(): String {
        val info = DeviceInfoReader(context).read()
        return lines(
            "model" to info.model,
            "android" to "${info.androidVersion} (API ${info.sdk})",
            "abis" to info.abis.joinToString(", "),
        )
    }

    private fun memory(): String {
        val info = DeviceInfoReader(context).read()
        return lines("available" to size(info.availableRam), "total" to size(info.totalRam))
    }

    private fun storage(): String {
        val info = DeviceInfoReader(context).read()
        return lines("free" to size(info.freeStorage), "total" to size(info.totalStorage))
    }

    private fun cpu(): String {
        val cores = Runtime.getRuntime().availableProcessors()
        val thermal = when (context.getSystemService(PowerManager::class.java).currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "normal"
            PowerManager.THERMAL_STATUS_LIGHT -> "light throttling"
            PowerManager.THERMAL_STATUS_MODERATE -> "moderate throttling"
            else -> "severe throttling"
        }
        val values = mutableListOf("cores" to "$cores", "thermal" to thermal)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) values.add("soc" to Build.SOC_MODEL)
        // Some phones hide the clock speed; total CPU usage is not readable by apps at all.
        for (core in 0 until cores) {
            val khz = try {
                File("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq").readText().trim().toLong()
            } catch (_: IOException) {
                null
            } catch (_: NumberFormatException) {
                null
            }
            values.add("cpu$core" to (khz?.let { "${it / 1000} MHz" } ?: "not readable"))
        }
        return lines(*values.toTypedArray())
    }

    private fun sensors(): String {
        val sensors = context.getSystemService(SensorManager::class.java).getSensorList(Sensor.TYPE_ALL)
        return "count: ${sensors.size}\n" + sensors.joinToString("\n") { "- ${it.name} (${it.vendor})" }
    }

    private fun network(): String {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val network = manager.activeNetwork ?: return "status: offline"
        val capabilities = manager.getNetworkCapabilities(network) ?: return "status: unknown"
        val link = manager.getLinkProperties(network)
        val transport = listOf(
            NetworkCapabilities.TRANSPORT_WIFI to "wifi",
            NetworkCapabilities.TRANSPORT_CELLULAR to "cellular",
            NetworkCapabilities.TRANSPORT_VPN to "vpn",
            NetworkCapabilities.TRANSPORT_ETHERNET to "ethernet",
        ).filter { capabilities.hasTransport(it.first) }.joinToString("+") { it.second }
        val internet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        return lines(
            "transport" to transport,
            "internet" to if (internet) "yes" else "not validated",
            "interface" to (link?.interfaceName ?: "-"),
            "addresses" to (link?.linkAddresses?.joinToString(", ") { it.toString() } ?: "-"),
            "dns" to (link?.dnsServers?.joinToString(", ") { it.hostAddress.orEmpty() } ?: "-"),
        )
    }

    private fun lines(vararg values: Pair<String, String>) =
        values.joinToString("\n") { "${it.first}: ${it.second}" }

    private fun size(bytes: Long) = String.format(Locale.US, "%.2f GB", bytes / 1e9)
}
