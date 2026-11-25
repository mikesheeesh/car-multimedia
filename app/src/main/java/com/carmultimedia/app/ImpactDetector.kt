package com.carmultimedia.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

/** Ανιχνεύει απότομο χτύπημα/φρενάρισμα και καλεί onImpact. thresholdG <= 0 = ανενεργό. */
class ImpactDetector(
    context: Context,
    private val thresholdG: Float,
    private val onImpact: () -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val gravity = FloatArray(3)
    private var samples = 0
    private var lastTrigger = 0L

    fun start() {
        if (thresholdG <= 0f) return
        val sm = sensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return
        samples = 0
        sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        var x = event.values[0]
        var y = event.values[1]
        var z = event.values[2]
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            // Αφαίρεση βαρύτητας με φίλτρο χαμηλών συχνοτήτων.
            if (samples == 0) {
                gravity[0] = x; gravity[1] = y; gravity[2] = z
            } else {
                val a = 0.9f
                gravity[0] = a * gravity[0] + (1 - a) * x
                gravity[1] = a * gravity[1] + (1 - a) * y
                gravity[2] = a * gravity[2] + (1 - a) * z
            }
            x -= gravity[0]; y -= gravity[1]; z -= gravity[2]
        }
        samples++
        if (samples < 50) return // προθέρμανση φίλτρου
        val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val now = SystemClock.elapsedRealtime()
        if (g >= thresholdG && now - lastTrigger > 10_000) {
            lastTrigger = now
            onImpact()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
