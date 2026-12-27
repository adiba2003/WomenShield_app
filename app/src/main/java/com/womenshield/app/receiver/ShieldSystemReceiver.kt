package com.womenshield.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.service.ShieldForegroundService

class ShieldSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = ShieldPreferences(context)
        when (intent.action) {
            Intent.ACTION_BATTERY_LOW -> {
                if (prefs.isLowBatteryBeaconEnabled) {
                    val svc = Intent(context, ShieldForegroundService::class.java).apply {
                        action = ShieldForegroundService.ACTION_BATTERY_LAST_BREATH
                    }
                    try {
                        context.startForegroundService(svc)
                    } catch (_: Exception) {
                        // Android 12+ background restriction fallback handled gracefully
                    }
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                if (prefs.isShakeEnabled) {
                    try {
                        ShieldForegroundService.startMonitoring(context)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
}
