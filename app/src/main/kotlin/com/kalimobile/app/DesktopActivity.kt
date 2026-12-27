package com.kalimobile.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kalimobile.desktop.DesktopScript

/** Full-screen noVNC view of the running desktop. Leaving it keeps the desktop running. */
class DesktopActivity : Activity() {
    private var web: WebView? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageStore.wrap(newBase))
    }

    // noVNC is JavaScript; only the local page can load, and no Java object is exposed to it.
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = DesktopState.url ?: return finish()
        requestedOrientation = if (DesktopState.landscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        val view = WebView(this)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.allowFileAccess = false
        view.settings.allowContentAccess = false
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                !request.url.toString().startsWith("http://127.0.0.1:${DesktopScript.WEB_PORT}/")
        }
        val frame = FrameLayout(this).apply { addView(view) }
        // Keeps the desktop above the on-screen keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(frame) { target, insets ->
            target.setPadding(0, 0, 0, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
            insets
        }
        setContentView(frame)
        view.loadUrl(url)
        web = view
    }

    override fun onResume() {
        super.onResume()
        if (DesktopState.url == null) finish()
    }

    override fun onDestroy() {
        web?.destroy()
        super.onDestroy()
    }
}
