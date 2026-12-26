package com.kalimobile.app

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kalimobile.linux.EngineProbe
import com.kalimobile.linux.PRootEngine
import com.kalimobile.linux.ProbeResult
import com.kalimobile.linux.ProbeStep
import java.io.File
import kotlin.concurrent.thread

/** Process-wide, so a running test survives activity recreation (e.g. a language change). */
object ProbeState {
    var running by mutableStateOf(false)
    var results by mutableStateOf<List<ProbeResult>>(emptyList())
    var error by mutableStateOf<String?>(null)

    /** All three checks succeeded; installing Kali is pointless otherwise. */
    val passed: Boolean get() = results.size == ProbeStep.entries.size && results.all { it.passed }

    fun start(context: Context) {
        if (running) return
        running = true
        results = emptyList()
        error = null
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val workDir = File(context.filesDir, "linux")
        thread {
            try {
                workDir.mkdirs()
                results = EngineProbe(PRootEngine(nativeDir, workDir), workDir).run()
            } catch (e: Exception) {
                // Shown on screen so it can be reported instead of crashing the app.
                error = e.toString()
            } finally {
                running = false
            }
        }
    }
}

@Composable
fun EngineSection() {
    val context = LocalContext.current.applicationContext
    Section(R.string.engine_title) {
        Text(stringResource(R.string.engine_description))
        Button(onClick = { ProbeState.start(context) }, enabled = !ProbeState.running) {
            Text(stringResource(if (ProbeState.running) R.string.engine_running else R.string.engine_test))
        }
        SelectionContainer {
            androidx.compose.foundation.layout.Column {
                ProbeState.results.forEach { result ->
                    val mark = if (result.passed) "✅" else "❌"
                    Text("$mark ${stringResource(result.step.label())}")
                    Text(result.output, style = MaterialTheme.typography.bodySmall)
                }
                ProbeState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@StringRes
private fun ProbeStep.label(): Int = when (this) {
    ProbeStep.START -> R.string.probe_start
    ProbeStep.FAKE_ROOT -> R.string.probe_root
    ProbeStep.APP_DATA_EXEC -> R.string.probe_exec
}
