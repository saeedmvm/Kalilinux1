package com.kalimobile.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimobile.security.Compatibility
import com.kalimobile.security.DpkgStatus
import com.kalimobile.security.Tool
import com.kalimobile.security.ToolCatalog
import java.io.File
import java.io.IOException

private fun installedVersions(rootfs: File): Map<String, String> = try {
    File(rootfs, "var/lib/dpkg/status").useLines { lines ->
        DpkgStatus.installedVersions(lines, ToolCatalog.tools.mapTo(HashSet()) { it.packageName })
    }
} catch (_: IOException) {
    emptyMap()
}

@Composable
fun ToolManagerScreen(modifier: Modifier, onOpenTerminal: () -> Unit) {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    LaunchedEffect(Unit) { if (!KaliState.busy) KaliState.refresh(context) }
    val busy = ToolState.busy
    // Read again whenever apt finishes.
    val versions = remember(busy, KaliState.installed) {
        installedVersions(KaliState.installer(context).rootfs.directory)
    }
    // apt allows one job at a time.
    val free = busy == null && !KaliState.busy && DesktopState.status != DesktopStatus.INSTALLING

    ScreenList(R.string.tool_packages, modifier) {
        item {
            Text(stringResource(if (KaliState.installed) R.string.tools_notice else R.string.desktop_needs_kali))
        }
        items(ToolCatalog.tools) { tool ->
            ToolCard(tool, language, versions[tool.packageName], free && KaliState.installed, onOpenTerminal)
        }
    }
}

@Composable
private fun ToolCard(tool: Tool, language: String, version: String?, enabled: Boolean, onOpenTerminal: () -> Unit) {
    val context = LocalContext.current
    var confirmRemove by remember { mutableStateOf(false) }
    val working = ToolState.busy == tool.packageName

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tool.title, style = MaterialTheme.typography.titleMedium)
            Text(tool.description.get(language))
            Text(
                if (version == null) {
                    stringResource(R.string.tools_missing)
                } else {
                    stringResource(R.string.tools_installed, version)
                },
                color = MaterialTheme.colorScheme.primary,
            )
            val compatibility = when (tool.compatibility) {
                Compatibility.EXPECTED -> R.string.tools_expected
                Compatibility.LIMITED -> R.string.tools_limited
            }
            Text(stringResource(compatibility), style = MaterialTheme.typography.bodySmall)
            Text(tool.requirements.get(language), style = MaterialTheme.typography.bodySmall)
            Text(tool.guide.get(language), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    working -> OutlinedButton(onClick = { ToolService.stop(context) }) {
                        Text(stringResource(R.string.desktop_stop))
                    }
                    version == null -> Button(
                        enabled = enabled,
                        onClick = { ToolService.install(context, tool.packageName) },
                    ) { Text(stringResource(R.string.tools_install)) }
                    else -> {
                        Button(
                            enabled = enabled,
                            onClick = {
                                Terminals.open(context, tool.runCommand)
                                onOpenTerminal()
                            },
                        ) { Text(stringResource(R.string.tools_run)) }
                        OutlinedButton(enabled = enabled, onClick = { confirmRemove = true }) {
                            Text(stringResource(R.string.tools_remove))
                        }
                    }
                }
            }
            if (ToolState.last == tool.packageName && ToolState.output.isNotEmpty()) {
                Text(ToolState.output, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(tool.title) },
            text = { Text(stringResource(R.string.tools_confirm_remove)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    ToolService.remove(context, tool.packageName)
                }) { Text(stringResource(R.string.tools_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}
