package com.womenshield.app.ui.sos;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.databinding.ActivitySosActiveBinding;
import com.womenshield.app.databinding.DialogPinVerifyBinding;
import com.womenshield.app.service.ShieldForegroundService;
import com.womenshield.app.ui.tracker.GuardianLiveTrackerActivity;
import com.womenshield.app.utils.SosShareHelper;

import java.util.Locale;

public class SosActiveActivity extends AppCompatActivity {
    private ActivitySosActiveBinding binding;
    private ShieldPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            long start = LiveShieldState.getSnapshot().startedAtMs;
            int elapsed = start > 0L ? (int) ((System.currentTimeMillis() - start) / 1000L) : 0;
            binding.tvSosTimer.setText(String.format(Locale.US, "%02d:%02d", elapsed / 60, elapsed % 60));
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySosActiveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        prefs = new ShieldPreferences(this);

        binding.btnSosCall999.setOnClickListener(v -> SosShareHelper.dialEmergencyNumber(this, "999"));
        binding.btnSosOpenTracker.setOnClickListener(v ->
                startActivity(new Intent(this, GuardianLiveTrackerActivity.class)));
        binding.btnSosShare.setOnClickListener(v -> {
            LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();
            String msg = SosShareHelper.buildEmergencyMessage(prefs.getCustomSosMessage(),
                    st.latitude, st.longitude, st.batteryPercent, st.speedKmh, "NORMAL", st.sessionId);
            SosShareHelper.openShareSheet(this, msg);
        });
        binding.btnStopWithPin.setOnClickListener(v -> showDualPinStopDialog());

        LiveShieldState.observe().observe(this, st -> {
            binding.tvLiveCoords.setText(String.format(Locale.US,
                    "GPS: %.6f, %.6f (±%.0fm)", st.latitude, st.longitude, st.accuracyMeters));
            binding.tvLiveSpeedBat.setText(String.format(Locale.US,
                    "Speed: %.1f km/h • Battery: %d%%", st.speedKmh, st.batteryPercent));
            binding.tvLiveEvidenceStats.setText("Breadcrumbs: " + st.breadcrumbs.size()
                    + " • Audio chunks: " + st.audioChunksRecorded
                    + " • SMS sent: " + st.smsDispatchedCount);
            binding.tvLiveHelpers.setText(st.nearbyHelpersNotified > 0
                    ? "Nearby Shield helpers alerted: " + st.nearbyHelpersNotified
                    : "Real-time GPS & audio evidence active");
        });
    }

    private void showDualPinStopDialog() {
        DialogPinVerifyBinding db = DialogPinVerifyBinding.inflate(getLayoutInflater());
        new MaterialAlertDialogBuilder(this)
                .setTitle("Stop Emergency Broadcast")
                .setView(db.getRoot())
                .setNegativeButton("Keep Active", null)
                .setPositiveButton("Confirm", (d, w) -> {
                    String pin = db.etVerifyPin.getText() != null ? db.etVerifyPin.getText().toString().trim() : "";
                    if (prefs.verifyRealPin(pin)) {
                        ShieldForegroundService.stopSos(this);
                        Toast.makeText(this, "SOS Safely Cancelled", Toast.LENGTH_SHORT).show();
                        finish();
                    } else if (prefs.verifyDuressPin(pin)) {
                        ShieldForegroundService.escalateToDuress(this);
                        Toast.makeText(this, "SOS Safely Cancelled", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    @Override protected void onResume() { super.onResume(); handler.post(timerRunnable); }
    @Override protected void onPause() { handler.removeCallbacks(timerRunnable); super.onPause(); }
}
