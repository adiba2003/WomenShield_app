package com.womenshield.app.ui.sos

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.databinding.ActivitySosActiveBinding
import com.womenshield.app.databinding.DialogPinVerifyBinding
import com.womenshield.app.service.ShieldForegroundService
import com.womenshield.app.ui.tracker.GuardianLiveTrackerActivity
import com.womenshield.app.utils.SosShareHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class SosActiveActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySosActiveBinding
    private lateinit var prefs: ShieldPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySosActiveBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = ShieldPreferences(this)

        binding.btnSosCall999.setOnClickListener {
            SosShareHelper.dialEmergencyNumber(this, "999")
        }

        binding.btnSosOpenTracker.setOnClickListener {
            startActivity(Intent(this, GuardianLiveTrackerActivity::class.java))
        }

        binding.btnSosShare.setOnClickListener {
            val st = LiveShieldState.telemetry.value
            val msg = SosShareHelper.buildEmergencyMessage(
                baseMessage = prefs.customSosMessage,
                lat = st.latitude,
                lng = st.longitude,
                batteryPercent = st.batteryPercent,
                speedKmh = st.speedKmh,
                alertMode = "NORMAL",
                sessionId = st.sessionId
            )
            SosShareHelper.openShareSheet(this, msg)
        }

        binding.btnStopWithPin.setOnClickListener {
            showDualPinStopDialog()
        }

        startTimerTicker()
        observeTelemetry()
    }

    private fun startTimerTicker() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    val start = LiveShieldState.telemetry.value.startedAtMs
                    val elapsedSec = if (start > 0L) ((System.currentTimeMillis() - start) / 1000L).toInt() else 0
                    val mins = elapsedSec / 60
                    val secs = elapsedSec % 60
                    binding.tvSosTimer.text = String.format(Locale.US, "%02d:%02d", mins, secs)
                    delay(1000L)
                }
            }
        }
    }

    private fun observeTelemetry() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                LiveShieldState.telemetry.collect { st ->
                    binding.tvLiveCoords.text = String.format(
                        Locale.US,
                        "GPS: %.6f, %.6f (±%.0fm)",
                        st.latitude,
                        st.longitude,
                        st.accuracyMeters
                    )
                    binding.tvLiveSpeedBat.text = String.format(
                        Locale.US,
                        "Speed: %.1f km/h • Battery: %d%%",
                        st.speedKmh,
                        st.batteryPercent
                    )
                    binding.tvLiveEvidenceStats.text =
                        "Breadcrumbs: ${st.breadcrumbs.size} • Audio chunks: ${st.audioChunksRecorded} • SMS sent: ${st.smsDispatchedCount}"
                    binding.tvLiveHelpers.text =
                        "Nearby Shield helpers alerted: ${st.nearbyHelpersNotified}"
                }
            }
        }
    }

    private fun showDualPinStopDialog() {
        val db = DialogPinVerifyBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(this)
            .setTitle("Stop Emergency Broadcast")
            .setView(db.root)
            .setNegativeButton("Keep Active", null)
            .setPositiveButton("Confirm") { _, _ ->
                val pin = db.etVerifyPin.text?.toString()?.trim().orEmpty()
                when {
                    prefs.verifyRealPin(pin) -> {
                        ShieldForegroundService.stopSos(this)
                        Toast.makeText(this, "SOS Safely Cancelled", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    prefs.verifyDuressPin(pin) -> {
                        // FAKE CANCEL: Looks completely cancelled to an attacker watching the screen,
                        // while silently escalating to DURESS_SILENT & continuing live GPS/audio!
                        ShieldForegroundService.escalateToDuress(this)
                        Toast.makeText(this, "SOS Safely Cancelled", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    else -> {
                        Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }
}
