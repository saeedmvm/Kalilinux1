package com.kalimobile.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kalimobile.bridge.DeviceInfoReader

/** No addresses, network names or files: only what helps to debug a problem. */
private fun report(context: Context): String {
    val device = DeviceInfoReader(context).read()
    KaliState.refresh(context)
    return buildString {
        appendLine("KALI MOBILE ${BuildConfig.VERSION_NAME}")
        appendLine("${device.model}, Android ${device.androidVersion} (API ${Build.VERSION.SDK_INT})")
        appendLine("ABIs: ${device.abis.joinToString()}")
        appendLine("RAM free/total MB: ${device.availableRam / 1_000_000}/${device.totalRam / 1_000_000}")
        appendLine("Storage free MB: ${device.freeStorage / 1_000_000}")
        appendLine("Kali installed: ${KaliState.installed}")
        ProbeState.results.forEach { appendLine("Engine ${it.step}: ${if (it.passed) "ok" else "FAILED ${it.output.take(300)}"}") }
        val crash = KaliApp.crashFile(context)
        appendLine(if (crash.isFile) "Last crash:\n${crash.readText()}" else "No crash recorded")
    }.trim()
}

@Composable
fun DiagnosticsSection() {
    val context = LocalContext.current.applicationContext
    var text by remember { mutableStateOf<String?>(null) }
    Section(R.string.diagnostic_report) {
        Button(onClick = {
            val result = report(context)
            text = result
            context.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("KALI MOBILE report", result))
        }) { Text(stringResource(R.string.copy_report)) }
        text?.let {
            Text(it, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = {
                KaliApp.crashFile(context).delete()
                text = null
            }) { Text(stringResource(R.string.clear_crash)) }
        }
    }
}
