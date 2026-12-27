package com.womenshield.app.ui.sms;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.databinding.ActivitySmsAlertBinding;
import com.womenshield.app.service.ShieldForegroundService;
import com.womenshield.app.ui.helplines.HelplinesActivity;
import com.womenshield.app.utils.SosShareHelper;

public class SmsAlertActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySmsAlertBinding binding = ActivitySmsAlertBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnSmsBack.setOnClickListener(v -> finish());
        binding.btnStartSmsAlerts.setOnClickListener(v -> {
            ShieldForegroundService.triggerSos(this, "SMS_ALERT_PAGE");
            Toast.makeText(this, "Live SMS alerts started!", Toast.LENGTH_SHORT).show();
        });
        binding.btnStopSmsAlerts.setOnClickListener(v -> {
            ShieldForegroundService.stopSos(this);
            Toast.makeText(this, "SMS alerts stopped.", Toast.LENGTH_SHORT).show();
        });
        binding.btnOpenHelplines.setOnClickListener(v ->
                startActivity(new Intent(this, HelplinesActivity.class)));

        LiveShieldState.observe().observe(this, st -> {
            binding.tvSmsLiveStatus.setText(st.mode == LiveShieldState.ShieldMode.SOS_ACTIVE
                    ? "Status: ACTIVE • " + st.smsDispatchedCount + " SMS sent • Live GPS streaming"
                    : "Status: Standby • Ready to dispatch offline SMS");
            binding.tvSmsCoordsPreview.setText("Live Link: "
                    + SosShareHelper.buildMapsUrl(st.latitude, st.longitude)
                    + "\nBattery: " + st.batteryPercent + "% • Accuracy: ±" + (int) st.accuracyMeters + "m");
        });
    }
}
