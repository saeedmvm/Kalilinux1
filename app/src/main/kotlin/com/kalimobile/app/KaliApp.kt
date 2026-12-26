package com.kalimobile.app

import android.app.Application
import android.content.Context
import java.io.File
import java.io.IOException
import java.util.Date

/** Keeps the last crash on the device so it can be copied into a bug report. Nothing is sent. */
class KaliApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                crashFile(this).writeText(
                    "${Date()}  ${BuildConfig.VERSION_NAME}  thread ${thread.name}\n" +
                        error.stackTraceToString().take(6_000),
                )
            } catch (_: IOException) {
                // Storage full: still let Android handle the crash.
            }
            previous?.uncaughtException(thread, error)
        }
    }

    companion object {
        fun crashFile(context: Context) = File(context.filesDir, "crash.txt")
    }
}
