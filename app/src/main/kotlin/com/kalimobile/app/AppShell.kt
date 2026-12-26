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
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.kalimobile.bridge.DeviceSnapshot
import com.kalimobile.core.AppLanguage

private enum class Screen(@StringRes val title: Int, @DrawableRes val icon: Int) {
    DASHBOARD(R.string.nav_dashboard, R.drawable.ic_dashboard),
    TERMINAL(R.string.nav_terminal, R.drawable.ic_shell),
    HARDWARE(R.string.nav_hardware, R.drawable.ic_chip),
    TOOLS(R.string.nav_tools, R.drawable.ic_tools),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
}

@Composable
fun AppShell(
    readDevice: () -> DeviceSnapshot,
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.DASHBOARD) }
    BackHandler(enabled = screen != Screen.DASHBOARD) { screen = Screen.DASHBOARD }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                Screen.entries.forEach { item ->
                    NavigationBarItem(
                        selected = item == screen,
                        onClick = { screen = item },
                        icon = { Icon(painterResource(item.icon), contentDescription = null) },
                        label = { Text(stringResource(item.title)) },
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
            Screen.TOOLS -> ToolsScreen(modifier)
            Screen.SETTINGS -> SettingsScreen(language, onLanguage, onOpenSystemSettings, modifier)
        }
    }
}
