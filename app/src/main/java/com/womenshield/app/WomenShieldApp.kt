package com.womenshield.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.womenshield.app.data.db.ShieldDatabase
import org.osmdroid.config.Configuration

class WomenShieldApp : Application() {

    companion object {
        const val CHANNEL_SOS = "channel_womenshield_sos"
        const val CHANNEL_GUARD = "channel_womenshield_guard"
    }

    override fun onCreate() {
        super.onCreate()
        // Initialize OSMDroid user agent (required for OpenStreetMap tiles)
        Configuration.getInstance().userAgentValue = packageName
        Configuration.getInstance().osmdroidBasePath = filesDir
        Configuration.getInstance().osmdroidTileCache = cacheDir

        // Pre-warm database & seed community safe/unsafe markers
        ShieldDatabase.getInstance(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val sosChannel = NotificationChannel(
                CHANNEL_SOS,
                getString(R.string.channel_sos_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.channel_sos_desc)
                enableVibration(true)
            }
            val guardChannel = NotificationChannel(
                CHANNEL_GUARD,
                getString(R.string.channel_guard_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_guard_desc)
            }
            nm.createNotificationChannel(sosChannel)
            nm.createNotificationChannel(guardChannel)
        }
    }
}
