package com.kalimobile.app

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import com.kalimobile.bridge.AccessPoint
import com.kalimobile.bridge.BridgeCommand
import com.kalimobile.bridge.HardwareReader
import com.kalimobile.bridge.WifiReader
import com.kalimobile.security.NetTools
import com.kalimobile.security.WifiSecurity
import kotlin.concurrent.thread
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Process-wide so a running diagnostic survives rotation and screen changes. */
private object Diagnostics {
    var running by mutableStateOf(false)
    var output by mutableStateOf("")

    fun run(work: ((String) -> Unit) -> Unit) {
        if (running) return
        running = true
        output = ""
        thread {
            try {
                work { line -> output = if (output.isEmpty()) line else "$output\n$line" }
            } catch (e: Exception) {
                output = e.toString()
            } finally {
                running = false
            }
        }
    }
}

@Composable
fun NetworkScreen(modifier: Modifier) {
    val context = LocalContext.current
    val wifi = remember { WifiReader(context.applicationContext) }
    val hardware = remember { HardwareReader(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var networks by remember { mutableStateOf(emptyList<AccessPoint>()) }
    var throttled by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("443") }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Bridge.record(context.applicationContext, "location permission: ${if (wifi.hasPermission) "granted" else "denied"}")
        tick++
    }
    // Refreshes signal strength and notices permission or location changes.
    LaunchedEffect(Unit) {
        while (true) {
            delay(3_000)
            tick++
        }
    }

    val ltr = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr)
    ScreenList(R.string.tool_network, modifier) {
        item {
            Section(R.string.hw_network) {
                val report = remember(tick) { hardware.read(BridgeCommand.NETWORK) }
                SelectionContainer { Text(report, style = ltr) }
            }
        }
        item {
            Section(R.string.wifi_title) {
                val state = remember(tick) { Triple(wifi.hasPermission, wifi.locationOn, wifi.wifiOn) }
                val connection = remember(tick) { wifi.connection() }
                val (allowed, locationOn, wifiOn) = state
                when {
                    !allowed -> {
                        Text(stringResource(R.string.wifi_why_location))
                        Button(onClick = {
                            permission.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                ),
                            )
                        }) { Text(stringResource(R.string.allow_location)) }
                    }
                    !locationOn -> {
                        Text(stringResource(R.string.location_off))
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        }) { Text(stringResource(R.string.open_location_settings)) }
                    }
                    !wifiOn -> Text(stringResource(R.string.wifi_off))
                    else -> {
                        if (connection == null) {
                            Text(stringResource(R.string.wifi_not_connected))
                        } else {
                            val match = networks.find { it.bssid == connection.bssid }
                            Text("SSID: ${connection.ssid}", style = ltr)
                            Text("BSSID: ${connection.bssid}", style = ltr)
                            Text("${connection.signalDbm} dBm · ${connection.linkMbps} Mbps · ${connection.frequencyMhz} MHz", style = ltr)
                            match?.let { SecurityLine(WifiSecurity.from(it.capabilities), ltr) }
                        }
                        Button(
                            enabled = !scanning,
                            onClick = {
                                scanning = true
                                scope.launch {
                                    try {
                                        throttled = !wifi.requestScan()
                                        Bridge.record(context.applicationContext, "wifi scan")
                                        delay(4_000)
                                        networks = wifi.results()
                                    } finally {
                                        scanning = false
                                    }
                                }
                            },
                        ) { Text(stringResource(if (scanning) R.string.scanning else R.string.scan_wifi)) }
                        if (throttled) Text(stringResource(R.string.scan_throttled))
                    }
                }
            }
        }
        items(networks) { network ->
            Section(R.string.wifi_network) {
                Text(network.ssid.ifEmpty { stringResource(R.string.hidden_network) })
                Text("${network.bssid} · ${network.signalDbm} dBm · ${network.frequencyMhz} MHz", style = ltr)
                SecurityLine(WifiSecurity.from(network.capabilities), ltr)
            }
        }
        item {
            Section(R.string.diagnostics_title) {
                Text(stringResource(R.string.authorized_only), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it.trim() },
                    label = { Text(stringResource(R.string.host)) },
                    singleLine = true,
                    textStyle = TextStyle(textDirection = TextDirection.Ltr),
                    modifier = Modifier.fillMaxWidth(),
                )
                val ready = NetTools.isHost(host) && !Diagnostics.running
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(enabled = ready, onClick = {
                        val target = host
                        Diagnostics.run { it(NetTools().ping(target)) }
                    }) { Text("Ping") }
                    OutlinedButton(enabled = ready, onClick = {
                        val target = host
                        Diagnostics.run { it(NetTools().dns(target)) }
                    }) { Text("DNS") }
                    OutlinedButton(enabled = ready, onClick = {
                        val target = host
                        Diagnostics.run { NetTools().traceroute(target, onHop = it) }
                    }) { Text("Trace") }
                }
                OutlinedTextField(
                    value = port,
                    onValueChange = { text -> port = text.filter { it in '0'..'9' }.take(5) },
                    label = { Text(stringResource(R.string.port)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(enabled = ready && port.isNotEmpty(), onClick = {
                    val target = host
                    val number = port.toInt()
                    Diagnostics.run { it(NetTools().tcpPort(target, number)) }
                }) { Text(stringResource(R.string.check_port)) }
                if (Diagnostics.running) Text(stringResource(R.string.working))
                SelectionContainer { Text(Diagnostics.output, style = ltr) }
            }
        }
    }
}

@Composable
private fun SecurityLine(security: WifiSecurity, style: TextStyle) {
    val color = if (security.weak) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
    Text(security.label, style = style, color = color)
    if (security.weak) Text(stringResource(R.string.weak_security), color = color)
}
