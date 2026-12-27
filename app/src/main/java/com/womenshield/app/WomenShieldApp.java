package com.womenshield.app;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.womenshield.app.data.db.ShieldDatabase;

import org.osmdroid.config.Configuration;

public class WomenShieldApp extends Application {
    public static final String CHANNEL_SOS = "channel_womenshield_sos";
    public static final String CHANNEL_GUARD = "channel_womenshield_guard";

    @Override
    public void onCreate() {
        super.onCreate();
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setOsmdroidBasePath(getFilesDir());
        Configuration.getInstance().setOsmdroidTileCache(getCacheDir());
        ShieldDatabase.getInstance(this);
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel sosChannel = new NotificationChannel(
                    CHANNEL_SOS, getString(R.string.channel_sos_name), NotificationManager.IMPORTANCE_HIGH);
            sosChannel.setDescription(getString(R.string.channel_sos_desc));
            sosChannel.enableVibration(true);

            NotificationChannel guardChannel = new NotificationChannel(
                    CHANNEL_GUARD, getString(R.string.channel_guard_name), NotificationManager.IMPORTANCE_LOW);
            guardChannel.setDescription(getString(R.string.channel_guard_desc));

            nm.createNotificationChannel(sosChannel);
            nm.createNotificationChannel(guardChannel);
        }
    }
}
