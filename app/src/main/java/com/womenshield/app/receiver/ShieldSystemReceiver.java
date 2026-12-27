package com.womenshield.app.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.service.ShieldForegroundService;

public class ShieldSystemReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        ShieldPreferences prefs = new ShieldPreferences(context);
        if (Intent.ACTION_BATTERY_LOW.equals(intent.getAction()) && prefs.isLowBatteryBeaconEnabled()) {
            try {
                Intent svc = new Intent(context, ShieldForegroundService.class);
                svc.setAction(ShieldForegroundService.ACTION_BATTERY_LAST_BREATH);
                context.startForegroundService(svc);
            } catch (Exception ignored) {}
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) && prefs.isShakeEnabled()) {
            try {
                ShieldForegroundService.startMonitoring(context);
            } catch (Exception ignored) {}
        }
    }
}
