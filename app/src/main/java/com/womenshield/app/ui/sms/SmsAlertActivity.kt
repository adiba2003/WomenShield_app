package com.womenshield.app.ui.sms

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.core.ShieldMode
import com.womenshield.app.databinding.ActivitySmsAlertBinding
import com.womenshield.app.service.ShieldForegroundService
import com.womenshield.app.ui.helplines.HelplinesActivity
import com.womenshield.app.utils.SosShareHelper
import kotlinx.coroutines.launch

/**
 * Dedicated Send SOS / Start-Stop SMS Alerts & Helplines screen (matching PDF p.37).
 */
class SmsAlertActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySmsAlertBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySmsAlertBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSmsBack.setOnClickListener { finish() }

        binding.btnStartSmsAlerts.setOnClickListener {
            ShieldForegroundService.triggerSos(this, "SMS_ALERT_PAGE")
            Toast.makeText(this, "Live SMS alerts started!", Toast.LENGTH_SHORT).show()
        }

        binding.btnStopSmsAlerts.setOnClickListener {
            ShieldForegroundService.stopSos(this)
            Toast.makeText(this, "SMS alerts stopped.", Toast.LENGTH_SHORT).show()
        }

        binding.btnOpenHelplines.setOnClickListener {
            startActivity(Intent(this, HelplinesActivity::class.java))
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                LiveShieldState.telemetry.collect { st ->
                    binding.tvSmsLiveStatus.text = if (st.mode == ShieldMode.SOS_ACTIVE) {
                        "Status: ACTIVE • ${st.smsDispatchedCount} SMS sent • Live GPS streaming"
                    } else {
                        "Status: Standby • Ready to dispatch offline SMS"
                    }
                    binding.tvSmsCoordsPreview.text =
                        "Live Link: ${SosShareHelper.buildMapsUrl(st.latitude, st.longitude)}\nBattery: ${st.batteryPercent}% • Accuracy: ±${st.accuracyMeters.toInt()}m"
                }
            }
        }
    }
}
