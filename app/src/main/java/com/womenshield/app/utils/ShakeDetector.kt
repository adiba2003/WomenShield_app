package com.womenshield.app.utils

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Detects deliberate rapid phone shakes while ignoring normal walking/pocket movement.
 */
class ShakeDetector(
    private val sensitivityProvider: () -> Int,
    private val onShakeTriggered: () -> Unit
) : SensorEventListener {

    private var shakeCount = 0
    private var lastShakeTimeMs = 0L
    private var lastTriggerTimeMs = 0L

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val gX = x / SensorManager.GRAVITY_EARTH
        val gY = y / SensorManager.GRAVITY_EARTH
        val gZ = z / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        // Sensitivity 1 (strict: ~3.6G) .. 10 (sensitive: ~1.8G)
        val sens = sensitivityProvider().coerceIn(1, 10)
        val threshold = 3.8f - (sens * 0.2f)

        val now = System.currentTimeMillis()
        if (gForce > threshold) {
            if (now - lastShakeTimeMs > 1800L) {
                shakeCount = 0
            }
            lastShakeTimeMs = now
            shakeCount++

            if (shakeCount >= 3 && now - lastTriggerTimeMs > 10_000L) {
                shakeCount = 0
                lastTriggerTimeMs = now
                onShakeTriggered()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
