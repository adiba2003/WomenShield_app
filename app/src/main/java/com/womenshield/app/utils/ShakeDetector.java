package com.womenshield.app.utils;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

public class ShakeDetector implements SensorEventListener {
    public interface SensitivityProvider {
        int getSensitivity();
    }

    public interface OnShakeListener {
        void onShakeTriggered();
    }

    private final SensitivityProvider sensitivityProvider;
    private final OnShakeListener listener;
    private int shakeCount = 0;
    private long lastShakeTimeMs = 0L;
    private long lastTriggerTimeMs = 0L;

    public ShakeDetector(SensitivityProvider sensitivityProvider, OnShakeListener listener) {
        this.sensitivityProvider = sensitivityProvider;
        this.listener = listener;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;

        float gX = event.values[0] / SensorManager.GRAVITY_EARTH;
        float gY = event.values[1] / SensorManager.GRAVITY_EARTH;
        float gZ = event.values[2] / SensorManager.GRAVITY_EARTH;
        double gForce = Math.sqrt(gX * gX + gY * gY + gZ * gZ);

        int sens = Math.max(1, Math.min(10, sensitivityProvider.getSensitivity()));
        double threshold = 3.8 - (sens * 0.2);

        long now = System.currentTimeMillis();
        if (gForce > threshold) {
            if (now - lastShakeTimeMs > 1800L) {
                shakeCount = 0;
            }
            lastShakeTimeMs = now;
            shakeCount++;
            if (shakeCount >= 3 && now - lastTriggerTimeMs > 10000L) {
                shakeCount = 0;
                lastTriggerTimeMs = now;
                listener.onShakeTriggered();
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
