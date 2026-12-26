package com.kalimobile.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import com.kalimobile.security.LocalScanner
import com.kalimobile.security.LogAnalyzer
import com.kalimobile.security.TargetPolicy
import com.kalimobile.security.WebInspector
import java.net.Inet4Address
import kotlin.concurrent.thread

/** One job at a time; it survives screen changes. */
private object Scan {
    var running by mutableStateOf(false)
    var output by mutableStateOf("")
    private var worker: Thread? = null

    fun run(work: () -> String) {
        if (running) return
        running = true
        output = ""
        worker = thread {
            output = try {
                work()
            } catch (e: InterruptedException) {
                "Cancelled"
            } catch (e: Exception) {
                e.message ?: e.toString()
            }
            running = false
        }
    }

    fun cancel() {
        worker?.interrupt()
    }
}

/** The phone's own IPv4 address on Wi-Fi or Ethernet; null on mobile data or VPN. */
private fun lanAddress(context: Context): String? {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val network = manager.activeNetwork ?: return null
    val capabilities = manager.getNetworkCapabilities(network) ?: return null
    val local = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    if (!local || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return null
    return manager.getLinkProperties(network)?.linkAddresses
        ?.map { it.address }?.firstOrNull { it is Inet4Address }?.hostAddress
}

private const val LOG_LIMIT = 200_000

private fun analyze(context: Context, uri: Uri): String {
    val analyzer = LogAnalyzer()
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
        reader.lineSequence().take(LOG_LIMIT).forEach(analyzer::add)
    } ?: return "Cannot read the file"
    return analyzer.report()
}

@Composable
fun SecurityScreen(modifier: Modifier) {
    val context = LocalContext.current.applicationContext
    var authorized by rememberSaveable { mutableStateOf(false) }
    var target by rememberSaveable { mutableStateOf("") }
    var site by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) Scan.run { analyze(context, uri) }
    }
    val ltr = TextStyle(textDirection = TextDirection.Ltr)

    ScreenList(R.string.tool_security, modifier) {
        item {
            Section(R.string.local_scan_title) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = authorized, onCheckedChange = { authorized = it })
                    Text(stringResource(R.string.i_am_authorized), Modifier.weight(1f))
                }
                Button(enabled = authorized && !Scan.running, onClick = {
                    Scan.run {
                        val own = lanAddress(context) ?: return@run context.getString(R.string.need_lan)
                        Bridge.record(context, "network discovery")
                        val found = LocalScanner().discover(own)
                        "${found.size} devices (this phone: $own)\n" + found.joinToString("\n")
                    }
                }) { Text(stringResource(R.string.discover_devices)) }
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it.trim() },
                    label = { Text(stringResource(R.string.private_ip)) },
                    singleLine = true,
                    textStyle = ltr,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = authorized && !Scan.running && TargetPolicy.isLocalTarget(target),
                    onClick = {
                        val address = target
                        Bridge.record(context, "port scan: $address")
                        Scan.run {
                            val open = LocalScanner().scanPorts(address)
                            if (open.isEmpty()) {
                                "No common port is open on $address"
                            } else {
                                open.joinToString("\n") { port ->
                                    "${port.port}  ${port.service}" + port.advice?.let { "\n    → $it" }.orEmpty()
                                }
                            }
                        }
                    },
                ) { Text(stringResource(R.string.scan_ports)) }
            }
        }
        item {
            Section(R.string.web_title) {
                OutlinedTextField(
                    value = site,
                    onValueChange = { site = it.trim() },
                    label = { Text(stringResource(R.string.host)) },
                    singleLine = true,
                    textStyle = ltr,
                    modifier = Modifier.fillMaxWidth(),
                )
                val ready = site.isNotEmpty() && !Scan.running
                Row {
                    OutlinedButton(enabled = ready, onClick = {
                        val host = site
                        Scan.run { WebInspector.tls(host) }
                    }) { Text("SSL/TLS") }
                    OutlinedButton(enabled = ready, onClick = {
                        val host = site
                        Scan.run { WebInspector.headers(host) }
                    }) { Text(stringResource(R.string.http_headers)) }
                }
            }
        }
        item {
            Section(R.string.log_title) {
                Text(stringResource(R.string.log_description))
                OutlinedButton(enabled = !Scan.running, onClick = { picker.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.choose_log))
                }
            }
        }
        item {
            Section(R.string.result_title) {
                if (Scan.running) {
                    Text(stringResource(R.string.working))
                    TextButton(onClick = { Scan.cancel() }) { Text(stringResource(R.string.cancel)) }
                }
                SelectionContainer {
                    Text(Scan.output, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr))
                }
            }
        }
    }
}
