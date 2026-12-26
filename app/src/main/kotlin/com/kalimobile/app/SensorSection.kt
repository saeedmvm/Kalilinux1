package com.kalimobile.app

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import java.util.Locale

/** Motion and environment sensors that need no permission, with their units and value count. */
private val SENSORS = listOf(
    Triple(Sensor.TYPE_ACCELEROMETER, "m/s²", 3),
    Triple(Sensor.TYPE_GYROSCOPE, "rad/s", 3),
    Triple(Sensor.TYPE_MAGNETIC_FIELD, "µT", 3),
    Triple(Sensor.TYPE_GRAVITY, "m/s²", 3),
    Triple(Sensor.TYPE_LIGHT, "lx", 1),
    Triple(Sensor.TYPE_PROXIMITY, "cm", 1),
    Triple(Sensor.TYPE_PRESSURE, "hPa", 1),
    Triple(Sensor.TYPE_AMBIENT_TEMPERATURE, "°C", 1),
    Triple(Sensor.TYPE_RELATIVE_HUMIDITY, "%", 1),
)

@Composable
fun SensorSection() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(SensorManager::class.java) }
    val present = remember { SENSORS.mapNotNull { info -> manager.getDefaultSensor(info.first)?.let { it to info } } }
    val values = remember { mutableStateMapOf<Int, String>() }

    DisposableEffect(Unit) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val info = SENSORS.find { it.first == event.sensor.type } ?: return
                values[info.first] = event.values.take(info.third)
                    .joinToString("  ") { String.format(Locale.US, "%.2f", it) } + " ${info.second}"
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        present.forEach { manager.registerListener(listener, it.first, SensorManager.SENSOR_DELAY_UI) }
        onDispose { manager.unregisterListener(listener) }
    }

    Section(R.string.hw_sensors) {
        present.forEach { (sensor, info) ->
            Text(sensor.name, style = MaterialTheme.typography.labelMedium)
            Text(
                values[info.first] ?: stringResource(R.string.sensor_waiting),
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
            )
        }
    }
}
