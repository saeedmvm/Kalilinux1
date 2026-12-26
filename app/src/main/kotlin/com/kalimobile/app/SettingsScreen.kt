package com.kalimobile.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.kalimobile.core.AppLanguage

@Composable
fun SettingsScreen(
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier,
) {
    ScreenList(R.string.nav_settings, modifier) {
        item {
            Section(R.string.language_title) {
                AppLanguage.entries.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = option == language,
                            role = Role.RadioButton,
                            onClick = { if (option != language) onLanguage(option) },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == language, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(option.label()))
                    }
                }
            }
        }
        item {
            Section(R.string.permissions_title) {
                val context = LocalContext.current
                val location = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                Text(stringResource(if (location) R.string.location_granted else R.string.location_not_granted))
                listOf(
                    Manifest.permission.CAMERA to R.string.camera_title,
                    Manifest.permission.RECORD_AUDIO to R.string.microphone_title,
                ).forEach { (permission, title) ->
                    val state = if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
                        R.string.allowed
                    } else {
                        R.string.not_allowed
                    }
                    Text("${stringResource(title)}: ${stringResource(state)}")
                }
                Text(stringResource(R.string.no_permissions))
                OutlinedButton(onClick = onOpenSystemSettings) {
                    Text(stringResource(R.string.open_system_settings))
                }
            }
        }
        item {
            Section(R.string.activity_log) {
                Bridge.log.takeLast(20).asReversed().forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { DiagnosticsSection() }
        item {
            val context = LocalContext.current
            Section(R.string.about_title) {
                Text(stringResource(R.string.version, BuildConfig.VERSION_NAME))
                var showLicenses by remember { mutableStateOf(false) }
                TextButton(onClick = { showLicenses = !showLicenses }) {
                    Text(stringResource(R.string.licenses))
                }
                if (showLicenses) {
                    val notices = remember {
                        context.assets.open("notices.txt").bufferedReader().use { it.readText() }
                    }
                    Text(notices, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr))
                }
            }
        }
    }
}

@StringRes
private fun AppLanguage.label(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.PERSIAN -> R.string.language_persian
}
