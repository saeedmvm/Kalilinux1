package com.kalimobile.app

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** A roadmap, not buttons: nothing here is clickable until the feature exists. */
private enum class Feature(@StringRes val title: Int, val phase: Int?) {
    PACKAGES(R.string.tool_packages, null),
}

@Composable
fun ToolsScreen(modifier: Modifier, onOpenDesktop: () -> Unit, onOpenNetwork: () -> Unit, onOpenFiles: () -> Unit, onOpenCamera: () -> Unit, onOpenSecurity: () -> Unit, onOpenProcesses: () -> Unit) {
    ScreenList(R.string.nav_tools, modifier) {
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
        items(Feature.entries) { feature ->
            Section(feature.title) {
                Text(
                    feature.phase?.let { stringResource(R.string.planned_phase, it) }
                        ?: stringResource(R.string.not_scheduled),
                )
            }
        }
    }
}
