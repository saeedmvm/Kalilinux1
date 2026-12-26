package com.kalimobile.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.kalimobile.core.AudioLevel
import java.util.Locale
import kotlin.concurrent.thread

/** A level meter. Samples are measured and discarded; nothing is stored or sent. */
private class Meter(private val onLevel: (Double) -> Unit) {
    @Volatile
    private var running = true

    @SuppressLint("MissingPermission") // created only after the permission check
    private val worker = thread {
        val rate = 44_100
        val minimum = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minimum <= 0) return@thread
        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, minimum * 2,
            )
        } catch (e: IllegalArgumentException) {
            return@thread
        }
        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) return@thread
            record.startRecording()
            val samples = ShortArray(rate / 10)
            while (running) {
                val count = record.read(samples, 0, samples.size)
                if (count <= 0) break
                onLevel(AudioLevel.dbfs(samples, count))
            }
        } finally {
            record.release()
        }
    }

    fun stop() {
        running = false
    }
}

@Composable
fun MicrophoneSection() {
    val context = LocalContext.current
    val activity = LocalActivity.current as ComponentActivity
    var on by remember { mutableStateOf(false) }
    var level by remember { mutableDoubleStateOf(AudioLevel.SILENCE) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        on = it
        Bridge.record(context.applicationContext, "microphone permission: ${if (it) "granted" else "denied"}")
    }

    if (on) {
        DisposableEffect(Unit) {
            val meter = Meter { level = it }
            // Never keep listening once the app is no longer visible.
            val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) on = false }
            activity.lifecycle.addObserver(observer)
            Bridge.record(context.applicationContext, "microphone on")
            onDispose {
                meter.stop()
                activity.lifecycle.removeObserver(observer)
                level = AudioLevel.SILENCE
                Bridge.record(context.applicationContext, "microphone off")
            }
        }
    }

    Section(R.string.microphone_title) {
        Text(stringResource(R.string.microphone_description))
        if (on) {
            Text(String.format(Locale.US, "%.0f dBFS", level))
            LinearProgressIndicator(progress = { (1 - level / AudioLevel.SILENCE).toFloat() })
            OutlinedButton(onClick = { on = false }) { Text(stringResource(R.string.stop)) }
        } else {
            Button(onClick = {
                if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    on = true
                } else {
                    permission.launch(Manifest.permission.RECORD_AUDIO)
                }
            }) { Text(stringResource(R.string.microphone_start)) }
        }
    }
}
