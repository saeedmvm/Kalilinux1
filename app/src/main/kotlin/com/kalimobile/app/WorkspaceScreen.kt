package com.kalimobile.app

import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kalimobile.security.Finding
import com.kalimobile.security.Project
import com.kalimobile.security.ReportHtml
import com.kalimobile.security.Severity
import com.kalimobile.ui.Button
import com.kalimobile.ui.OutlinedButton
import com.kalimobile.ui.Panel
import com.kalimobile.ui.TextButton
import java.io.IOException
import java.util.UUID

@Composable
fun WorkspaceScreen(modifier: Modifier) {
    val context = LocalContext.current
    val store = remember { WorkspaceStore(context) }
    var projects by remember { mutableStateOf(store.list()) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun save(project: Project) {
        try {
            store.save(project)
            error = null
        } catch (e: IOException) {
            error = e.message ?: e.toString()
        }
        projects = store.list()
    }

    val open = projects.find { it.id == openId }
    BackHandler(enabled = open != null) { openId = null }

    if (open == null) {
        ScreenList(R.string.workspace_title, modifier) {
            error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            item {
                NewProject { project ->
                    save(project)
                    Bridge.record(context, "project created: ${project.name}")
                    openId = project.id
                }
            }
            projects.forEach { project ->
                item(key = project.id) {
                    Panel {
                        Text(project.name, style = MaterialTheme.typography.titleMedium)
                        Text(ReportHtml.date(project.created), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.workspace_findings_count, project.findings.size))
                        Button(onClick = { openId = project.id }) { Text(stringResource(R.string.open)) }
                    }
                }
            }
        }
    } else {
        ProjectScreen(
            project = open,
            error = error,
            modifier = modifier,
            onChange = ::save,
            onBack = { openId = null },
            onDelete = {
                store.delete(open.id)
                Bridge.record(context, "project deleted: ${open.name}")
                openId = null
                projects = store.list()
            },
        )
    }
}

@Composable
private fun NewProject(onCreate: (Project) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var authorization by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf("") }
    var confirmed by rememberSaveable { mutableStateOf(false) }

    Section(R.string.workspace_new) {
        Field(R.string.workspace_name, name, lines = 1) { name = it }
        Field(R.string.workspace_authorization, authorization) { authorization = it }
        Field(R.string.workspace_scope, scope) { scope = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
            Text(stringResource(R.string.workspace_confirm))
        }
        Button(
            enabled = confirmed && name.isNotBlank() && authorization.isNotBlank() && scope.isNotBlank(),
            onClick = {
                onCreate(
                    Project(
                        UUID.randomUUID().toString(), name.trim(), authorization.trim(), scope.trim(),
                        System.currentTimeMillis(),
                    ),
                )
                name = ""
                authorization = ""
                scope = ""
                confirmed = false
            },
        ) { Text(stringResource(R.string.workspace_create)) }
    }
}

@Composable
private fun Field(label: Int, value: String, lines: Int = 2, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = lines == 1,
        minLines = lines,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ProjectScreen(
    project: Project,
    error: String?,
    modifier: Modifier,
    onChange: (Project) -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
) {
    val language = LocalConfiguration.current.locales[0].language
    var confirmDelete by remember { mutableStateOf(false) }

    ScreenList(R.string.workspace_title, modifier) {
        item {
            Panel {
                TextButton(onClick = onBack) { Text(stringResource(R.string.workspace_all)) }
                Text(project.name, style = MaterialTheme.typography.titleLarge)
                Text(ReportHtml.date(project.created), style = MaterialTheme.typography.bodySmall)
                Text("${stringResource(R.string.workspace_authorization)}: ${project.authorization}")
                Text("${stringResource(R.string.workspace_scope)}: ${project.scope}")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        item(key = "assets") { Assets(project, onChange) }
        findings(project, language, onChange)
        item(key = "new-finding") { NewFinding(project, language, onChange) }
        item(key = "export") { Export(project, language) }
        item {
            OutlinedButton(onClick = { confirmDelete = true }) {
                Text(stringResource(R.string.workspace_delete))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(project.name) },
            text = { Text(stringResource(R.string.workspace_delete_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.workspace_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun Assets(project: Project, onChange: (Project) -> Unit) {
    var asset by rememberSaveable { mutableStateOf("") }
    Section(R.string.workspace_assets) {
        project.assets.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(it, Modifier.weight(1f))
                TextButton(enabled = project.canRemove(it), onClick = { onChange(project.removeAsset(it)) }) {
                    Text("✕")
                }
            }
        }
        Field(R.string.workspace_asset_hint, asset, lines = 1) { asset = it }
        Button(
            enabled = asset.isNotBlank(),
            onClick = {
                onChange(project.addAsset(asset))
                asset = ""
            },
        ) { Text(stringResource(R.string.workspace_add)) }
    }
}

private fun LazyListScope.findings(project: Project, language: String, onChange: (Project) -> Unit) {
    itemsIndexed(project.findings) { index, finding ->
        Panel {
            Text(finding.title, style = MaterialTheme.typography.titleMedium)
            val color = if (finding.severity <= Severity.HIGH) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.tertiary
            }
            Text("${finding.severity.label.get(language)} · ${finding.asset}", color = color)
            Text(ReportHtml.date(finding.created), style = MaterialTheme.typography.bodySmall)
            if (finding.description.isNotEmpty()) Text(finding.description)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = finding.fixed,
                    onCheckedChange = { fixed ->
                        val changed = project.findings.toMutableList()
                        changed[index] = finding.copy(fixed = fixed)
                        onChange(project.copy(findings = changed))
                    },
                )
                Text(stringResource(R.string.workspace_fixed), Modifier.weight(1f))
                TextButton(onClick = {
                    onChange(project.copy(findings = project.findings.filterIndexed { i, _ -> i != index }))
                }) { Text(stringResource(R.string.tools_remove)) }
            }
        }
    }
}

@Composable
private fun NewFinding(project: Project, language: String, onChange: (Project) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var asset by rememberSaveable { mutableStateOf("") }
    var severity by rememberSaveable { mutableStateOf(Severity.MEDIUM) }
    var description by rememberSaveable { mutableStateOf("") }
    var evidence by rememberSaveable { mutableStateOf("") }
    var remediation by rememberSaveable { mutableStateOf("") }

    Section(R.string.workspace_new_finding) {
        if (project.assets.isEmpty()) {
            Text(stringResource(R.string.workspace_need_asset))
            return@Section
        }
        Field(R.string.workspace_finding_title, title, lines = 1) { title = it }
        Text(stringResource(R.string.workspace_asset))
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            project.assets.forEach {
                FilterChip(selected = it == asset, onClick = { asset = it }, label = { Text(it) })
            }
        }
        Text(stringResource(R.string.workspace_risk))
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            Severity.entries.forEach {
                FilterChip(selected = it == severity, onClick = { severity = it }, label = { Text(it.label.get(language)) })
            }
        }
        Field(R.string.workspace_description, description) { description = it }
        Field(R.string.workspace_evidence, evidence) { evidence = it }
        Field(R.string.workspace_remediation, remediation) { remediation = it }
        Button(
            enabled = title.isNotBlank() && asset in project.assets,
            onClick = {
                onChange(
                    project.addFinding(
                        Finding(
                            title.trim(), asset, severity, description.trim(), evidence.trim(), remediation.trim(),
                            System.currentTimeMillis(),
                        ),
                    ),
                )
                title = ""
                description = ""
                evidence = ""
                remediation = ""
            },
        ) { Text(stringResource(R.string.workspace_add)) }
    }
}

@Composable
private fun Export(project: Project, language: String) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<Int?>(null) }
    // Held until the print system has read the page.
    var printing by remember { mutableStateOf<WebView?>(null) }
    val saveHtml = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri: Uri? ->
        if (uri != null) {
            message = if (write(context, uri, ReportHtml.render(project, language, System.currentTimeMillis()))) {
                Bridge.record(context, "report exported (HTML): ${project.name}")
                R.string.workspace_saved
            } else {
                R.string.workspace_save_failed
            }
        }
    }

    Section(R.string.workspace_report) {
        Text(stringResource(R.string.workspace_report_note))
        Button(onClick = { saveHtml.launch("report.html") }) { Text(stringResource(R.string.workspace_export_html)) }
        Button(onClick = {
            val view = WebView(context)
            view.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    context.getSystemService(PrintManager::class.java).print(
                        project.name,
                        view.createPrintDocumentAdapter(project.name),
                        PrintAttributes.Builder().build(),
                    )
                    Bridge.record(context, "report printed: ${project.name}")
                }
            }
            val html = ReportHtml.render(project, language, System.currentTimeMillis())
            view.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            printing = view
        }) { Text(stringResource(R.string.workspace_export_pdf)) }
        message?.let { Text(stringResource(it)) }
    }
}

private fun write(context: Context, uri: Uri, text: String): Boolean = try {
    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } != null
} catch (_: IOException) {
    false
} catch (_: SecurityException) {
    false
}
