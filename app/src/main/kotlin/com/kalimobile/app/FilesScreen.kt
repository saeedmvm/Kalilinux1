package com.kalimobile.app

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kalimobile.linux.FileEntry
import com.kalimobile.linux.FileSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A name prompt: [apply] receives the text. */
private class Prompt(val title: Int, val initial: String, val apply: (String) -> Unit)

@Composable
fun FilesScreen(modifier: Modifier) {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(Unit) { if (!KaliState.busy) KaliState.refresh(context) }
    if (!KaliState.installed) {
        ScreenList(R.string.tool_files, modifier) {
            item { Text(stringResource(R.string.terminal_needs_kali)) }
        }
        return
    }

    val space = remember { FileSpace(KaliState.installer(context).rootfs.directory) }
    val scope = rememberCoroutineScope()
    var path by rememberSaveable { mutableStateOf("root") }
    val directory = path.split('/').filter { it.isNotEmpty() }
    var entries by remember { mutableStateOf(emptyList<FileEntry>()) }
    var shared by remember { mutableStateOf(SharedFolder.current(context)) }
    var sharedFiles by remember { mutableStateOf(emptyList<SharedFile>()) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<FileEntry?>(null) }
    var prompt by remember { mutableStateOf<Prompt?>(null) }
    var deleting by remember { mutableStateOf<FileEntry?>(null) }
    var exporting by rememberSaveable { mutableStateOf<String?>(null) }

    /** File work runs off the main thread; errors are shown, then everything is reloaded. */
    fun work(action: () -> String?) {
        scope.launch {
            busy = true
            message = try {
                withContext(Dispatchers.IO) { action() }
            } catch (e: Exception) {
                e.message ?: e.toString()
            }
            busy = false
            version++
        }
    }

    LaunchedEffect(path, version, shared) {
        try {
            entries = withContext(Dispatchers.IO) { space.list(directory) }
            sharedFiles = withContext(Dispatchers.IO) {
                shared?.let { SharedFolder.files(context, it) }.orEmpty()
            }
        } catch (e: Exception) {
            entries = emptyList()
            message = e.message ?: e.toString()
        }
    }
    BackHandler(enabled = directory.isNotEmpty()) { path = directory.dropLast(1).joinToString("/") }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            work {
                uris.forEach { uri ->
                    SharedFolder.read(context, uri).use {
                        space.import(directory, SharedFolder.displayName(context, uri), it)
                    }
                }
                null
            }
        }
    }
    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { target ->
        val name = exporting
        if (target != null && name != null) {
            work {
                space.open(directory, name).use { SharedFolder.write(context, target, it) }
                null
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            try {
                SharedFolder.link(context, tree)
                shared = SharedFolder.current(context)
            } catch (e: SecurityException) {
                message = e.message
            }
        }
    }

    ScreenList(R.string.tool_files, modifier) {
        item {
            Section(R.string.shared_title) {
                val folder = shared
                if (folder == null) {
                    Text(stringResource(R.string.shared_none))
                    OutlinedButton(onClick = { picker.launch(null) }) {
                        Text(stringResource(R.string.shared_choose))
                    }
                } else {
                    Text(folder.lastPathSegment.orEmpty())
                    TextButton(onClick = {
                        SharedFolder.unlink(context)
                        shared = null
                    }) { Text(stringResource(R.string.shared_remove)) }
                    sharedFiles.forEach { file ->
                        TextButton(enabled = !busy, onClick = {
                            work {
                                SharedFolder.read(context, file.uri).use { space.import(directory, file.name, it) }
                                null
                            }
                        }) { Text("⬇ ${file.name}") }
                    }
                }
            }
        }
        item {
            Text("/$path")
            Row {
                TextButton(
                    enabled = directory.isNotEmpty(),
                    onClick = { path = directory.dropLast(1).joinToString("/") },
                ) { Text(stringResource(R.string.up)) }
                TextButton(enabled = !busy, onClick = {
                    prompt = Prompt(R.string.new_folder, "") { name ->
                        work {
                            space.createFolder(directory, name)
                            null
                        }
                    }
                }) { Text(stringResource(R.string.new_folder)) }
                TextButton(enabled = !busy, onClick = { importer.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.import_files))
                }
            }
            if (busy) Text(stringResource(R.string.working))
            message?.let { Text(it) }
        }
        items(entries, key = { it.name }) { entry ->
            val label = when {
                entry.isDirectory -> "📁 ${entry.name}"
                else -> "📄 ${entry.name}  (${Formatter.formatFileSize(context, entry.size)})"
            }
            Row(Modifier.fillMaxWidth()) {
                Text(
                    if (entry.isLink) "$label ↪" else label,
                    Modifier.weight(1f).clickable {
                        if (entry.isDirectory) path = (directory + entry.name).joinToString("/")
                        else selected = entry
                    },
                )
                TextButton(onClick = { selected = entry }) { Text("⋮") }
            }
        }
    }

    selected?.let { entry ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(entry.name) },
            text = {
                androidx.compose.foundation.layout.Column {
                    if (!entry.isDirectory) {
                        TextButton(onClick = {
                            selected = null
                            exporting = entry.name
                            exporter.launch(entry.name)
                        }) { Text(stringResource(R.string.export_file)) }
                        shared?.let { folder ->
                            TextButton(onClick = {
                                selected = null
                                work {
                                    space.open(directory, entry.name).use {
                                        SharedFolder.save(context, folder, entry.name, it)
                                    }
                                    null
                                }
                            }) { Text(stringResource(R.string.copy_to_shared)) }
                        }
                    }
                    TextButton(onClick = {
                        selected = null
                        prompt = Prompt(R.string.rename, entry.name) { name ->
                            work {
                                space.rename(directory, entry.name, name)
                                null
                            }
                        }
                    }) { Text(stringResource(R.string.rename)) }
                    TextButton(onClick = {
                        selected = null
                        deleting = entry
                    }) { Text(stringResource(R.string.delete)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    deleting?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(entry.name) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    work {
                        space.delete(directory, entry.name)
                        null
                    }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    prompt?.let { current ->
        var text by remember(current) { mutableStateOf(current.initial) }
        AlertDialog(
            onDismissRequest = { prompt = null },
            title = { Text(stringResource(current.title)) },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = {
                Button(enabled = text.isNotBlank(), onClick = {
                    prompt = null
                    current.apply(text)
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { prompt = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
