package com.kalimobile.app

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.kalimobile.ui.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kalimobile.bridge.DeviceSnapshot
import com.kalimobile.core.Capability
import com.kalimobile.core.Support
import com.kalimobile.linux.KaliArch
import com.kalimobile.ui.Gauge
import com.kalimobile.ui.Panel

@Composable
fun Dashboard(readDevice: () -> DeviceSnapshot, modifier: Modifier) {
    var device by remember { mutableStateOf(readDevice()) }

    ScreenList(R.string.app_name, modifier) {
        item { Hero() }
        item { EngineSection() }
        item { KaliSection() }
        item { DeviceCard(device, onRefresh = { device = readDevice() }) }
        item {
            Section(R.string.capabilities_title) {
                Capability.entries.forEach {
                    Text("${stringResource(it.label())}: ${stringResource(it.support.label())}")
                }
            }
        }
    }
}

private fun used(free: Long, total: Long): Float = if (total > 0) 1f - free.toFloat() / total else 0f

@Composable
private fun Hero() {
    val green = MaterialTheme.colorScheme.primary
    Panel {
        Text(
            "KALI//MOBILE",
            color = green,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Black,
                shadow = Shadow(green.copy(alpha = 0.8f), blurRadius = 28f),
            ),
            maxLines = 1,
        )
        Text(
            if (KaliState.installed) "[ OK ] kali rootfs" else "[ -- ] kali rootfs",
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(stringResource(R.string.phase_notice), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DeviceCard(device: DeviceSnapshot, onRefresh: () -> Unit) {
    val context = LocalContext.current
    fun size(bytes: Long) = Formatter.formatFileSize(context, bytes)

    Section(R.string.device_title) {
        Text(device.model)
        Text(stringResource(R.string.android_version, device.androidVersion, device.sdk))
        val arch = KaliArch.fromAbis(device.abis)?.debianName ?: stringResource(R.string.unsupported)
        Text(stringResource(R.string.kali_arch, arch))
        Gauge(
            stringResource(R.string.ram, size(device.availableRam), size(device.totalRam)),
            used(device.availableRam, device.totalRam),
        )
        Gauge(
            stringResource(R.string.storage, size(device.freeStorage), size(device.totalStorage)),
            used(device.freeStorage, device.totalStorage),
        )
        TextButton(onClick = onRefresh) { Text(stringResource(R.string.refresh)) }
    }
}

@StringRes
private fun Capability.label(): Int = when (this) {
    Capability.DEVICE_INFO -> R.string.cap_device_info
    Capability.FILES_VIA_SAF -> R.string.cap_files
    Capability.CAMERA -> R.string.cap_camera
    Capability.MICROPHONE -> R.string.cap_microphone
    Capability.WIFI_INFO -> R.string.cap_wifi_info
    Capability.WIFI_SCAN -> R.string.cap_wifi_scan
    Capability.MONITOR_MODE -> R.string.cap_monitor
    Capability.PACKET_INJECTION -> R.string.cap_injection
    Capability.RAW_SOCKETS -> R.string.cap_raw
}

@StringRes
private fun Support.label(): Int = when (this) {
    Support.AVAILABLE -> R.string.support_available
    Support.NEEDS_PERMISSION -> R.string.support_permission
    Support.NEEDS_ROOT -> R.string.support_root
}
