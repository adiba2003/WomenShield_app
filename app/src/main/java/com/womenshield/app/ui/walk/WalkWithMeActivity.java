package com.womenshield.app.ui.walk;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.databinding.ActivityWalkWithMeBinding;
import com.womenshield.app.databinding.DialogPinVerifyBinding;
import com.womenshield.app.service.ShieldForegroundService;

import java.util.Locale;

public class WalkWithMeActivity extends AppCompatActivity {
    private ActivityWalkWithMeBinding binding;
    private ShieldPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            LiveShieldState.WalkWithMeState w = LiveShieldState.getSnapshot().walkState;
            if (!w.isActive) return;
            int rem = (int) ((w.targetEpochMs - System.currentTimeMillis()) / 1000L);
            if (rem <= 0) {
                LiveShieldState.update(s -> s.walkState = new LiveShieldState.WalkWithMeState());
                Toast.makeText(WalkWithMeActivity.this, "Check-in missed! Auto-SOS triggered.", Toast.LENGTH_LONG).show();
                ShieldForegroundService.triggerSos(WalkWithMeActivity.this, "WALK_TIMEOUT");
                finish();
                return;
            }
            LiveShieldState.update(s -> s.walkState.remainingSec = rem);
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalkWithMeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        prefs = new ShieldPreferences(this);

        binding.btnWalkBack.setOnClickListener(v -> finish());
        binding.sliderMinutes.addOnChangeListener((s, val, u) ->
                binding.tvEtaLabel.setText("Estimated Arrival: " + (int) val + " minutes"));

        binding.btnStartWalk.setOnClickListener(v -> {
            String raw = binding.etDestination.getText() != null ? binding.etDestination.getText().toString().trim() : "";
            String dest = raw.isEmpty() ? "Destination" : raw;
            int total = (int) binding.sliderMinutes.getValue() * 60;
            LiveShieldState.update(s -> s.walkState = new LiveShieldState.WalkWithMeState(
                    true, dest, System.currentTimeMillis() + total * 1000L, total, total));
            ShieldForegroundService.startMonitoring(this);
            handler.removeCallbacks(ticker);
            handler.post(ticker);
        });

        binding.btnExtendWalk.setOnClickListener(v -> {
            LiveShieldState.update(s -> {
                s.walkState.targetEpochMs += 600_000L;
                s.walkState.remainingSec += 600;
                s.walkState.totalSec += 600;
            });
            Toast.makeText(this, "Extended by +10 min", Toast.LENGTH_SHORT).show();
        });

        binding.btnImSafe.setOnClickListener(v -> showCheckInPinDialog());

        LiveShieldState.observe().observe(this, st -> {
            LiveShieldState.WalkWithMeState w = st.walkState;
            binding.cardCountdown.setVisibility(w.isActive ? View.VISIBLE : View.GONE);
            if (w.isActive) {
                binding.tvWalkDestActive.setText("Heading to " + w.destination);
                binding.tvWalkCountdown.setText(String.format(Locale.US, "%02d:%02d",
                        w.remainingSec / 60, w.remainingSec % 60));
            }
        });

        if (LiveShieldState.getSnapshot().walkState.isActive) {
            handler.post(ticker);
        }
    }

    private void showCheckInPinDialog() {
        DialogPinVerifyBinding db = DialogPinVerifyBinding.inflate(getLayoutInflater());
        new MaterialAlertDialogBuilder(this)
                .setTitle("Confirm Safe Arrival")
                .setView(db.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("I'm Safe", (d, w) -> {
                    String pin = db.etVerifyPin.getText() != null ? db.etVerifyPin.getText().toString().trim() : "";
                    if (prefs.verifyRealPin(pin)) {
                        LiveShieldState.update(s -> s.walkState = new LiveShieldState.WalkWithMeState());
                        Toast.makeText(this, "Safe arrival confirmed!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else if (prefs.verifyDuressPin(pin)) {
                        LiveShieldState.update(s -> s.walkState = new LiveShieldState.WalkWithMeState());
                        ShieldForegroundService.triggerSos(this, "DURESS");
                        ShieldForegroundService.escalateToDuress(this);
                        Toast.makeText(this, "Safe arrival confirmed!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    @Override protected void onDestroy() { handler.removeCallbacks(ticker); super.onDestroy(); }
}
