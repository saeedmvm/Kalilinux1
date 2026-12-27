package com.kalimobile.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kalimobile.desktop.DesktopScript
import com.kalimobile.linux.PRootEngine
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import java.io.File

class Shell(val number: Int, val session: TerminalSession) {
    var finished by mutableStateOf(false)
}

/** Sessions belong to the process, so they survive screen changes and rotation. Main thread only. */
object Terminals : TerminalSessionClient {
    val shells = mutableStateListOf<Shell>()
    var current by mutableIntStateOf(0)
    var error by mutableStateOf<String?>(null)

    /** The view currently on screen, if any. */
    var view: TerminalView? = null

    private var nextNumber = 1
    private lateinit var appContext: Context

    /** [command] must be a constant of the app; the shell stays open after it. */
    fun open(context: Context, command: String? = null) {
        appContext = context.applicationContext
        error = null
        try {
            val workDir = File(appContext.filesDir, "linux")
            val engine = PRootEngine(File(appContext.applicationInfo.nativeLibraryDir), workDir)
            check(engine.isBundled) { "PRoot is not bundled for this CPU architecture" }
            val rootfs = KaliState.installer(appContext).rootfs
            Bridge.sync(appContext) // a fresh Kali gets the kalimobile command
            if (rootfs.isInstalled) rootfs.write(DesktopScript.PATH, DesktopScript.text, executable = true)
            val environment = engine.environment().map { "${it.key}=${it.value}" }
            val session = TerminalSession(
                engine.executable.absolutePath,
                workDir.absolutePath,
                (listOf(engine.executable.absolutePath) + if (command == null) {
                    rootfs.shellArguments()
                } else {
                    rootfs.shellArguments("/usr/bin/bash", "--login", "-c", "$command; exec /usr/bin/bash --login")
                }).toTypedArray(),
                environment.toTypedArray(),
                3000,
                this,
            )
            shells.add(Shell(nextNumber++, session))
            current = shells.lastIndex
            TerminalService.start(appContext)
        } catch (e: Exception) {
            error = e.message ?: e.toString()
        }
    }

    fun close(shell: Shell) {
        shell.session.finishIfRunning()
        shells.remove(shell)
        current = current.coerceAtMost(shells.lastIndex).coerceAtLeast(0)
        if (shells.isEmpty()) TerminalService.stop(appContext)
    }

    fun closeAll() = shells.toList().forEach(::close)

    override fun onTextChanged(changedSession: TerminalSession) {
        view?.takeIf { it.currentSession === changedSession }?.onScreenUpdated()
    }

    override fun onSessionFinished(finishedSession: TerminalSession) {
        shells.find { it.session === finishedSession }?.finished = true
        onTextChanged(finishedSession)
    }

    override fun onCopyTextToClipboard(session: TerminalSession, text: String) {
        appContext.getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("terminal", text))
    }

    override fun onPasteTextFromClipboard(session: TerminalSession) {
        val clip = appContext.getSystemService(ClipboardManager::class.java).primaryClip ?: return
        if (clip.itemCount == 0) return
        val text = clip.getItemAt(0).coerceToText(appContext).toString()
        session.emulator?.paste(text)
    }

    override fun onTitleChanged(changedSession: TerminalSession) = Unit
    override fun onBell(session: TerminalSession) = Unit
    override fun onColorsChanged(session: TerminalSession) = Unit
    override fun onTerminalCursorStateChange(state: Boolean) = Unit
    override fun getTerminalCursorStyle(): Int? = null
    override fun logError(tag: String?, message: String?) = Unit
    override fun logWarn(tag: String?, message: String?) = Unit
    override fun logInfo(tag: String?, message: String?) = Unit
    override fun logDebug(tag: String?, message: String?) = Unit
    override fun logVerbose(tag: String?, message: String?) = Unit
    override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) = Unit
    override fun logStackTrace(tag: String?, e: Exception?) = Unit
}
