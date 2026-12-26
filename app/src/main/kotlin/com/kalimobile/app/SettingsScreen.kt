package com.kalimobile.app

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
                Text(stringResource(R.string.no_permissions))
                OutlinedButton(onClick = onOpenSystemSettings) {
                    Text(stringResource(R.string.open_system_settings))
                }
            }
        }
        item {
            Section(R.string.about_title) {
                Text(stringResource(R.string.version, BuildConfig.VERSION_NAME))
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
