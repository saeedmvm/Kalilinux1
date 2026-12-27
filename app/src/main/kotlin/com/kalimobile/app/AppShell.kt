package com.kalimobile.app

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.kalimobile.bridge.DeviceSnapshot
import com.kalimobile.core.AppLanguage
import com.kalimobile.ui.hackerBackground

private enum class Screen(@StringRes val title: Int, @DrawableRes val icon: Int, val inBar: Boolean = true) {
    DASHBOARD(R.string.nav_dashboard, R.drawable.ic_dashboard),
    TERMINAL(R.string.nav_terminal, R.drawable.ic_shell),
    HARDWARE(R.string.nav_hardware, R.drawable.ic_chip),
    TOOLS(R.string.nav_tools, R.drawable.ic_tools),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
    NETWORK(R.string.tool_network, R.drawable.ic_tools, inBar = false),
    FILES(R.string.tool_files, R.drawable.ic_tools, inBar = false),
    CAMERA(R.string.tool_camera, R.drawable.ic_tools, inBar = false),
    SECURITY(R.string.tool_security, R.drawable.ic_tools, inBar = false),
    PROCESSES(R.string.processes_title, R.drawable.ic_tools, inBar = false),
    DESKTOP(R.string.tool_desktop, R.drawable.ic_tools, inBar = false),
    MANAGER(R.string.tool_packages, R.drawable.ic_tools, inBar = false),
    WORKSPACE(R.string.workspace_title, R.drawable.ic_tools, inBar = false),
}

@Composable
fun AppShell(
    readDevice: () -> DeviceSnapshot,
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.DASHBOARD) }
    BackHandler(enabled = screen != Screen.DASHBOARD) {
        screen = if (!screen.inBar) Screen.TOOLS else Screen.DASHBOARD
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().hackerBackground(),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = {
            NavigationBar(containerColor = Color(0xF2050C07), tonalElevation = 0.dp) {
                Screen.entries.filter { it.inBar }.forEach { item ->
                    NavigationBarItem(
                        selected = item == screen || (item == Screen.TOOLS && !screen.inBar),
                        onClick = { screen = item },
                        icon = { Icon(painterResource(item.icon), contentDescription = null) },
                        label = { Text(stringResource(item.title), maxLines = 1, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        when (screen) {
            Screen.DASHBOARD -> Dashboard(readDevice, modifier)
            Screen.TERMINAL -> TerminalScreen(modifier.imePadding())
            Screen.HARDWARE -> HardwareScreen(modifier)
            Screen.TOOLS -> ToolsScreen(
                modifier,
                onOpenWorkspace = { screen = Screen.WORKSPACE },
                onOpenManager = { screen = Screen.MANAGER },
                onOpenDesktop = { screen = Screen.DESKTOP },
                onOpenNetwork = { screen = Screen.NETWORK },
                onOpenFiles = { screen = Screen.FILES },
                onOpenCamera = { screen = Screen.CAMERA },
                onOpenSecurity = { screen = Screen.SECURITY },
                onOpenProcesses = { screen = Screen.PROCESSES },
            )
            Screen.WORKSPACE -> WorkspaceScreen(modifier.imePadding())
            Screen.MANAGER -> ToolManagerScreen(modifier, onOpenTerminal = { screen = Screen.TERMINAL })
            Screen.DESKTOP -> DesktopScreen(modifier)
            Screen.FILES -> FilesScreen(modifier)
            Screen.CAMERA -> CameraScreen(modifier)
            Screen.PROCESSES -> ProcessScreen(modifier)
            Screen.SECURITY -> SecurityScreen(modifier.imePadding())
            Screen.NETWORK -> NetworkScreen(modifier.imePadding())
            Screen.SETTINGS -> SettingsScreen(language, onLanguage, onOpenSystemSettings, modifier)
        }
    }
}
