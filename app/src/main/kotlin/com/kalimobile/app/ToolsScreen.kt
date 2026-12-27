package com.kalimobile.app

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@Composable
fun ToolsScreen(modifier: Modifier, onOpenManager: () -> Unit, onOpenDesktop: () -> Unit, onOpenNetwork: () -> Unit, onOpenFiles: () -> Unit, onOpenCamera: () -> Unit, onOpenSecurity: () -> Unit, onOpenProcesses: () -> Unit) {
    ScreenList(R.string.nav_tools, modifier) {
        item {
            Section(R.string.tool_packages) {
                Button(onClick = onOpenManager) { Text(stringResource(R.string.open)) }
            }
        }
        item {
            Section(R.string.tool_desktop) {
                Button(onClick = onOpenDesktop) { Text(stringResource(R.string.open)) }
            }
        }
        item {
            Section(R.string.processes_title) {
                Button(onClick = onOpenProcesses) { Text(stringResource(R.string.open)) }
            }
        }
        item {
            Section(R.string.tool_security) {
                Button(onClick = onOpenSecurity) { Text(stringResource(R.string.open)) }
            }
        }
        item {
            Section(R.string.tool_camera) {
                Button(onClick = onOpenCamera) { Text(stringResource(R.string.open)) }
            }
        }
        item {
            Section(R.string.tool_files) {
                Button(onClick = onOpenFiles) { Text(stringResource(R.string.open)) }
            }
        }
        item {
            Section(R.string.tool_network) {
                Button(onClick = onOpenNetwork) { Text(stringResource(R.string.open)) }
            }
        }
    }
}
