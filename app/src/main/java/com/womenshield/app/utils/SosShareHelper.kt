package com.womenshield.app.utils

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.womenshield.app.data.model.TrustedContact
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SosShareHelper {

    fun buildMapsUrl(lat: Double, lng: Double): String {
        val latStr = String.format(Locale.US, "%.6f", lat)
        val lngStr = String.format(Locale.US, "%.6f", lng)
        return "https://maps.google.com/?q=$latStr,$lngStr"
    }

    fun buildEmergencyMessage(
        baseMessage: String,
        lat: Double,
        lng: Double,
        batteryPercent: Int,
        speedKmh: Float,
        alertMode: String,
        sessionId: String?
    ): String {
        val timeStr = SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date())
        val tag = when (alertMode) {
            "DURESS_SILENT" -> "[CRITICAL DURESS - DO NOT CALL BACK]"
            "LOW_BATTERY" -> "[LAST BREATH LOW-BATTERY BEACON]"
            "WALK_TIMEOUT" -> "[WALK CHECK-IN MISSED]"
            else -> "[WOMENSHIELD SOS]"
        }
        val mapsLink = buildMapsUrl(lat, lng)
        val sessionTag = sessionId?.takeLast(6)?.let { " | ID:$it" } ?: ""
        return "$tag $baseMessage\nLive Map: $mapsLink\nBattery: $batteryPercent% | Speed: ${"%.1f".format(Locale.US, speedKmh)} km/h | Time: $timeStr$sessionTag"
    }

    /**
     * Attempts silent SMS dispatch to all SMS-enabled contacts when SEND_SMS is granted.
     * Returns number of messages dispatched.
     */
    fun dispatchEmergencySms(
        context: Context,
        contacts: List<TrustedContact>,
        message: String
    ): Int {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return 0

        val targets = contacts.filter { it.smsEnabled && it.phone.isNotBlank() }
        if (targets.isEmpty()) return 0

        val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        var sent = 0
        for (contact in targets) {
            try {
                val parts = smsManager.divideMessage(message)
                smsManager.sendMultipartTextMessage(contact.phone, null, parts, null, null)
                sent++
            } catch (_: Exception) {
                // Continue sending to remaining guardians even if one fails
            }
        }
        return sent
    }

    fun openShareSheet(context: Context, message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "WomenShield Live Safety Location")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(intent, "Share live location via"))
    }

    fun dialEmergencyNumber(context: Context, number: String) {
        val canCall = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        val action = if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$number")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun openSmsComposer(context: Context, phone: String, message: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
            putExtra("sms_body", message)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}
