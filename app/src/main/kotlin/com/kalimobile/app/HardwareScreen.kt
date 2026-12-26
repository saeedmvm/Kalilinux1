package com.kalimobile.app

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import com.kalimobile.bridge.BridgeCommand
import com.kalimobile.bridge.HardwareReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun HardwareScreen(modifier: Modifier) {
    val context = LocalContext.current.applicationContext
    val reader = remember { HardwareReader(context) }
    var reports by remember { mutableStateOf(emptyMap<BridgeCommand, String>()) }
    var showSensors by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        Bridge.sync(context)
        while (true) {
            reports = withContext(Dispatchers.IO) { BridgeCommand.entries.associateWith { reader.read(it) } }
            delay(2_000)
        }
    }

    ScreenList(R.string.tool_hardware, modifier) {
        item {
            Section(R.string.bridge_title) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(if (Bridge.enabled) R.string.bridge_on else R.string.bridge_off))
                    Switch(checked = Bridge.enabled, onCheckedChange = { Bridge.setEnabled(context, it) })
                }
                Text(stringResource(R.string.bridge_description), style = MaterialTheme.typography.bodySmall)
                Bridge.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Bridge.log.takeLast(8).asReversed().forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(BridgeCommand.entries) { command ->
            Section(command.title()) {
                val report = reports[command].orEmpty()
                val hidden = command == BridgeCommand.SENSORS && !showSensors
                SelectionContainer {
                    Text(
                        if (hidden) report.substringBefore('\n') else report,
                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    )
                }
                if (command == BridgeCommand.SENSORS) {
                    TextButton(onClick = { showSensors = !showSensors }) {
                        Text(stringResource(if (showSensors) R.string.hide else R.string.show_all))
                    }
                }
            }
        }
    }
}

@StringRes
private fun BridgeCommand.title(): Int = when (this) {
    BridgeCommand.BATTERY -> R.string.hw_battery
    BridgeCommand.DEVICE -> R.string.device_title
    BridgeCommand.MEMORY -> R.string.hw_memory
    BridgeCommand.STORAGE -> R.string.hw_storage
    BridgeCommand.CPU -> R.string.hw_cpu
    BridgeCommand.SENSORS -> R.string.hw_sensors
    BridgeCommand.NETWORK -> R.string.hw_network
}
