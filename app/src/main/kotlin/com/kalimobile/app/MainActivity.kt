package com.kalimobile.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kalimobile.bridge.DeviceInfoReader
import com.kalimobile.ui.KaliTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val reader = DeviceInfoReader(applicationContext)
        Bridge.sync(this)
        setContent {
            KaliTheme {
                AppShell(
                    readDevice = reader::read,
                    language = LanguageStore.current(this),
                    onLanguage = { LanguageStore.select(this, it) },
                    onOpenSystemSettings = ::openSystemSettings,
                )
            }
        }
    }

    private fun openSystemSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            ),
        )
    }
}
