package com.womenshield.app.ui.fakecall;

import android.content.Context;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.databinding.ActivityFakeCallBinding;

import java.util.Locale;

public class FakeCallActivity extends AppCompatActivity {
    private ActivityFakeCallBinding binding;
    private Ringtone ringtone;
    private Vibrator vibrator;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int callSecs = 0;

    private final Runnable callTimer = new Runnable() {
        @Override
        public void run() {
            binding.tvActiveCallTimer.setText(String.format(Locale.US, "%02d:%02d", callSecs / 60, callSecs % 60));
            callSecs++;
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFakeCallBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ShieldPreferences prefs = new ShieldPreferences(this);
        String name = prefs.getFakeCallerName();
        binding.tvCallerName.setText(name);
        binding.tvCallerNumber.setText(prefs.getFakeCallerNumber());
        binding.tvCallerAvatar.setText(!name.isEmpty() ? name.substring(0, 1).toUpperCase() : "B");

        startRinging();

        binding.btnDeclineCall.setOnClickListener(v -> { stopRinging(); finish(); });
        binding.btnAcceptCall.setOnClickListener(v -> {
            stopRinging();
            binding.rowIncoming.setVisibility(View.GONE);
            binding.rowActiveCall.setVisibility(View.VISIBLE);
            binding.tvCallStatus.setText("On call");
            handler.post(callTimer);
        });
        binding.btnEndActiveCall.setOnClickListener(v -> {
            handler.removeCallbacks(callTimer);
            finish();
        });
    }

    private void startRinging() {
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            ringtone = RingtoneManager.getRingtone(this, uri);
            if (ringtone != null) ringtone.play();
        } catch (Exception ignored) {}

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = vm.getDefaultVibrator();
            } else {
                vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            }
            long[] pattern = {0, 700, 600, 700};
            if (vibrator != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        } catch (Exception ignored) {}
    }

    private void stopRinging() {
        try { if (ringtone != null) ringtone.stop(); } catch (Exception ignored) {}
        try { if (vibrator != null) vibrator.cancel(); } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        stopRinging();
        handler.removeCallbacks(callTimer);
        super.onDestroy();
    }
}
