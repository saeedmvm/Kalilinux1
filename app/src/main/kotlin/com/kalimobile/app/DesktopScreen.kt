package com.kalimobile.app

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimobile.desktop.DesktopProfile

@Composable
fun DesktopScreen(modifier: Modifier) {
    val context = LocalContext.current
    var profile by rememberSaveable { mutableStateOf(DesktopProfile.XFCE) }
    val status = DesktopState.status
    val idle = status == DesktopStatus.IDLE
    // Reading the status makes this check run again when an install finishes.
    val installed = idle && DesktopState.isInstalled(context, profile)

    ScreenList(R.string.tool_desktop, modifier) {
        item {
            Section(R.string.desktop_setup) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesktopProfile.entries.forEach {
                        FilterChip(
                            selected = it == profile,
                            enabled = idle,
                            onClick = { profile = it },
                            label = {
                                val name = if (it == DesktopProfile.XFCE) R.string.desktop_xfce else R.string.desktop_lite
                                Text(stringResource(name))
                            },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to R.string.desktop_portrait, true to R.string.desktop_landscape).forEach { (value, name) ->
                        FilterChip(
                            selected = DesktopState.landscape == value,
                            enabled = idle,
                            onClick = { DesktopState.landscape = value },
                            label = { Text(stringResource(name)) },
                        )
                    }
                }
                when (status) {
                    DesktopStatus.IDLE -> if (installed) {
                        Button(onClick = { DesktopService.start(context, profile) }) {
                            Text(stringResource(R.string.desktop_start))
                        }
                    } else {
                        Text(stringResource(R.string.desktop_install_note))
                        Button(onClick = { DesktopService.install(context, profile) }) {
                            Text(stringResource(R.string.desktop_install))
                        }
                    }
                    DesktopStatus.INSTALLING -> Text(stringResource(R.string.desktop_installing))
                    DesktopStatus.STARTING -> Text(stringResource(R.string.desktop_starting))
                    DesktopStatus.RUNNING -> Button(
                        onClick = { context.startActivity(Intent(context, DesktopActivity::class.java)) },
                    ) { Text(stringResource(R.string.desktop_show)) }
                }
                if (!idle) {
                    OutlinedButton(onClick = { DesktopService.stop(context) }) {
                        Text(stringResource(R.string.desktop_stop))
                    }
                }
            }
        }
        if (DesktopState.output.isNotEmpty()) {
            item {
                Section(R.string.desktop_output) {
                    Text(DesktopState.output, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        }
    }
}
