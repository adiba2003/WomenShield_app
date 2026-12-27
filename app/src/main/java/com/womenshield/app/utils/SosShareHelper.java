package com.womenshield.app.utils;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.telephony.SmsManager;

import androidx.core.content.ContextCompat;

import com.womenshield.app.data.model.TrustedContact;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SosShareHelper {

    public static String buildMapsUrl(double lat, double lng) {
        return String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", lat, lng);
    }

    public static String buildEmergencyMessage(String baseMessage, double lat, double lng,
                                               int batteryPercent, float speedKmh,
                                               String alertMode, String sessionId) {
        String timeStr = new SimpleDateFormat("hh:mm:ss a", Locale.US).format(new Date());
        String tag;
        if ("DURESS_SILENT".equals(alertMode)) {
            tag = "[CRITICAL DURESS - DO NOT CALL BACK]";
        } else if ("LOW_BATTERY".equals(alertMode)) {
            tag = "[LAST BREATH LOW-BATTERY BEACON]";
        } else if ("WALK_TIMEOUT".equals(alertMode)) {
            tag = "[WALK CHECK-IN MISSED]";
        } else {
            tag = "[WOMENSHIELD SOS]";
        }
        String mapsLink = buildMapsUrl(lat, lng);
        String sessionTag = (sessionId != null && sessionId.length() >= 6)
                ? " | ID:" + sessionId.substring(sessionId.length() - 6)
                : "";
        return tag + " " + baseMessage
                + "\nLive Map: " + mapsLink
                + "\nBattery: " + batteryPercent + "% | Speed: "
                + String.format(Locale.US, "%.1f", speedKmh)
                + " km/h | Time: " + timeStr + sessionTag;
    }

    public static int dispatchEmergencySms(Context context, List<TrustedContact> contacts, String message) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            return 0;
        }
        SmsManager smsManager = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? context.getSystemService(SmsManager.class)
                : SmsManager.getDefault();
        if (smsManager == null) return 0;

        int sent = 0;
        for (TrustedContact c : contacts) {
            if (!c.smsEnabled || c.phone == null || c.phone.trim().isEmpty()) continue;
            try {
                ArrayList<String> parts = smsManager.divideMessage(message);
                smsManager.sendMultipartTextMessage(c.phone, null, parts, null, null);
                sent++;
            } catch (Exception ignored) {
            }
        }
        return sent;
    }

    public static void openShareSheet(Context context, String message) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "WomenShield Live Safety Location");
        intent.putExtra(Intent.EXTRA_TEXT, message);
        context.startActivity(Intent.createChooser(intent, "Share live location via"));
    }

    public static void dialEmergencyNumber(Context context, String number) {
        boolean canCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
                == PackageManager.PERMISSION_GRANTED;
        String action = canCall ? Intent.ACTION_CALL : Intent.ACTION_DIAL;
        Intent intent = new Intent(action, Uri.parse("tel:" + number));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public static void openSmsComposer(Context context, String phone, String message) {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone));
        intent.putExtra("sms_body", message);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
}
