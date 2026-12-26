package com.kalimobile.app

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** A roadmap, not buttons: nothing here is clickable until the feature exists. */
private enum class Feature(@StringRes val title: Int, val phase: Int?) {
    TERMINAL(R.string.tool_terminal, 5),
    PACKAGES(R.string.tool_packages, 5),
    HARDWARE(R.string.tool_hardware, 6),
    NETWORK(R.string.tool_network, 7),
    FILES(R.string.tool_files, 8),
    CAMERA(R.string.tool_camera, 9),
    SECURITY(R.string.tool_security, 10),
    DESKTOP(R.string.tool_desktop, null),
}

@Composable
fun ToolsScreen(modifier: Modifier) {
    ScreenList(R.string.nav_tools, modifier) {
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
