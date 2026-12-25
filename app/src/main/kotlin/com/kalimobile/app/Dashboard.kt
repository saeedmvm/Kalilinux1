package com.kalimobile.app

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kalimobile.bridge.DeviceSnapshot
import com.kalimobile.core.Capability
import com.kalimobile.core.Support
import com.kalimobile.linux.KaliArch

@Composable
fun Dashboard(readDevice: () -> DeviceSnapshot) {
    var device by remember { mutableStateOf(readDevice()) }

    Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.phase_notice))
            }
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
        Text(stringResource(R.string.ram, size(device.availableRam), size(device.totalRam)))
        Text(stringResource(R.string.storage, size(device.freeStorage), size(device.totalStorage)))
        TextButton(onClick = onRefresh) { Text(stringResource(R.string.refresh)) }
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            content()
        }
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
