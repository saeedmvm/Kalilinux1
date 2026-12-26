package com.kalimobile.app

import androidx.annotation.StringRes
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kalimobile.linux.InstallStage

@Composable
fun KaliSection() {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!KaliState.busy) KaliState.refresh(context) }

    Section(R.string.kali_title) {
        Text(stringResource(if (KaliState.installed) R.string.kali_installed else R.string.kali_missing))
        when {
            KaliState.busy -> {
                val progress = KaliState.progress
                if (progress != null) {
                    Text("${stringResource(progress.stage.label())} ${amount(progress.stage, progress.done, progress.total)}")
                } else {
                    Text(stringResource(R.string.working))
                }
                LinearProgressIndicator()
                TextButton(onClick = { KaliService.cancel(context) }) {
                    Text(stringResource(R.string.cancel))
                }
            }
            KaliState.installed -> {
                Button(onClick = { KaliService.start(context, KaliJob.BASE_PACKAGES) }) {
                    Text(stringResource(R.string.install_packages))
                }
                OutlinedButton(onClick = { confirmDelete = true }) {
                    Text(stringResource(R.string.delete_kali))
                }
            }
            else -> {
                Text(stringResource(R.string.download_warning))
                if (!ProbeState.passed) Text(stringResource(R.string.test_first))
                Button(
                    onClick = { KaliService.start(context, KaliJob.INSTALL_NANO) },
                    enabled = ProbeState.passed,
                ) { Text(stringResource(R.string.install_nano)) }
                OutlinedButton(
                    onClick = { KaliService.start(context, KaliJob.INSTALL_MINIMAL) },
                    enabled = ProbeState.passed,
                ) { Text(stringResource(R.string.install_minimal)) }
            }
        }
        KaliState.log?.let {
            SelectionContainer { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_kali)) },
            text = { Text(stringResource(R.string.delete_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    Terminals.closeAll()
                    KaliService.start(context, KaliJob.DELETE)
                }) { Text(stringResource(R.string.delete_kali)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun amount(stage: InstallStage, done: Long, total: Long): String = when (stage) {
    InstallStage.DOWNLOADING ->
        if (total > 0) "${done / 1_000_000} / ${total / 1_000_000} MB" else "${done / 1_000_000} MB"
    InstallStage.EXTRACTING -> "($done)"
    else -> ""
}

@StringRes
private fun InstallStage.label(): Int = when (this) {
    InstallStage.PREPARING -> R.string.stage_preparing
    InstallStage.DOWNLOADING -> R.string.stage_downloading
    InstallStage.VERIFYING -> R.string.stage_verifying
    InstallStage.EXTRACTING -> R.string.stage_extracting
    InstallStage.CONFIGURING -> R.string.stage_configuring
}
