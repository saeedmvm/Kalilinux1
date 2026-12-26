package com.kalimobile.app

import android.graphics.Color
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.termux.view.TerminalView

@Composable
fun TerminalScreen(modifier: Modifier) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { if (!KaliState.busy) KaliState.refresh(context) }

    if (!KaliState.installed && Terminals.shells.isEmpty()) {
        Text(stringResource(R.string.terminal_needs_kali), modifier.padding(16.dp))
        return
    }
    var bridge by remember { mutableStateOf<TerminalViewBridge?>(null) }

    // A shell is left-to-right in every UI language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier) {
            SessionBar(onKeyboard = { bridge?.showKeyboard() })
            Terminals.error?.let { Text(it, Modifier.padding(8.dp)) }
            val shell = Terminals.shells.getOrNull(Terminals.current)
            if (shell == null) {
                Text(stringResource(R.string.no_sessions), Modifier.padding(16.dp))
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    factory = { viewContext ->
                        val size = (13 * viewContext.resources.displayMetrics.scaledDensity).toInt()
                        TerminalView(viewContext, null).also { view ->
                            val client = TerminalViewBridge(view, size)
                            bridge = client
                            view.setTerminalViewClient(client)
                            view.setTextSize(size)
                            view.setBackgroundColor(Color.BLACK)
                            view.layoutDirection = View.LAYOUT_DIRECTION_LTR
                            view.isFocusable = true
                            view.isFocusableInTouchMode = true
                            view.keepScreenOn = true
                            Terminals.view = view
                        }
                    },
                    update = { view ->
                        if (view.attachSession(shell.session)) view.onScreenUpdated()
                    },
                    onRelease = { view -> if (Terminals.view === view) Terminals.view = null },
                )
                ExtraKeys(bridge)
            }
        }
    }
}

@Composable
private fun SessionBar(onKeyboard: () -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        Terminals.shells.forEachIndexed { index, shell ->
            FilterChip(
                selected = index == Terminals.current,
                onClick = { Terminals.current = index },
                label = { Text(if (shell.finished) "${shell.number} ■" else "${shell.number}") },
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        TextButton(onClick = { Terminals.open(context) }, enabled = KaliState.installed && !KaliState.busy) {
            Text(stringResource(R.string.new_session))
        }
        Terminals.shells.getOrNull(Terminals.current)?.let { shell ->
            TextButton(onClick = { Terminals.close(shell) }) { Text(stringResource(R.string.close_session)) }
            TextButton(onClick = onKeyboard) { Text("⌨") }
        }
    }
}

/** Keys that phone keyboards do not have. */
@Composable
private fun ExtraKeys(bridge: TerminalViewBridge?) {
    fun send(keyCode: Int) {
        val view = Terminals.view ?: return
        if (view.mEmulator != null) view.handleKeyCode(keyCode, 0)
    }
    fun type(text: String) {
        Terminals.shells.getOrNull(Terminals.current)?.session?.write(text)
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        TextButton(onClick = { send(KeyEvent.KEYCODE_ESCAPE) }) { Text("ESC") }
        TextButton(onClick = { send(KeyEvent.KEYCODE_TAB) }) { Text("TAB") }
        FilterChip(
            selected = bridge?.control == true,
            onClick = { bridge?.let { it.control = !it.control } },
            label = { Text("CTRL") },
        )
        TextButton(onClick = { type("\u0003") }) { Text("^C") }
        TextButton(onClick = { send(KeyEvent.KEYCODE_DPAD_UP) }) { Text("↑") }
        TextButton(onClick = { send(KeyEvent.KEYCODE_DPAD_DOWN) }) { Text("↓") }
        TextButton(onClick = { send(KeyEvent.KEYCODE_DPAD_LEFT) }) { Text("←") }
        TextButton(onClick = { send(KeyEvent.KEYCODE_DPAD_RIGHT) }) { Text("→") }
        listOf("/", "-", "|", "~").forEach { symbol ->
            TextButton(onClick = { type(symbol) }) { Text(symbol) }
        }
    }
}
