package com.womenshield.app.ui.walk

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.core.WalkWithMeState
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.databinding.ActivityWalkWithMeBinding
import com.womenshield.app.databinding.DialogPinVerifyBinding
import com.womenshield.app.service.ShieldForegroundService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class WalkWithMeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWalkWithMeBinding
    private lateinit var prefs: ShieldPreferences
    private var countdownJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWalkWithMeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = ShieldPreferences(this)

        binding.btnWalkBack.setOnClickListener { finish() }

        binding.sliderMinutes.addOnChangeListener { _, value, _ ->
            binding.tvEtaLabel.text = "Estimated Arrival: ${value.toInt()} minutes"
        }

        binding.btnStartWalk.setOnClickListener {
            val dest = binding.etDestination.text?.toString()?.trim().orEmpty().ifBlank { "Destination" }
            val totalSec = binding.sliderMinutes.value.toInt() * 60
            LiveShieldState.update {
                it.copy(
                    walkState = WalkWithMeState(
                        isActive = true,
                        destination = dest,
                        targetEpochMs = System.currentTimeMillis() + totalSec * 1000L,
                        remainingSec = totalSec,
                        totalSec = totalSec
                    )
                )
            }
            ShieldForegroundService.startMonitoring(this)
            startCountdownLoop()
        }

        binding.btnExtendWalk.setOnClickListener {
            LiveShieldState.update { st ->
                val extra = 600
                st.copy(
                    walkState = st.walkState.copy(
                        targetEpochMs = st.walkState.targetEpochMs + extra * 1000L,
                        remainingSec = st.walkState.remainingSec + extra,
                        totalSec = st.walkState.totalSec + extra
                    )
                )
            }
            Toast.makeText(this, "Trip timer extended by +10 min", Toast.LENGTH_SHORT).show()
        }

        binding.btnImSafe.setOnClickListener { showCheckInPinDialog() }

        observeWalkState()
        if (LiveShieldState.telemetry.value.walkState.isActive) {
            startCountdownLoop()
        }
    }

    private fun startCountdownLoop() {
        countdownJob?.cancel()
        countdownJob = lifecycleScope.launch {
            while (isActive) {
                val w = LiveShieldState.telemetry.value.walkState
                if (!w.isActive) break
                val rem = ((w.targetEpochMs - System.currentTimeMillis()) / 1000L).toInt()
                if (rem <= 0) {
                    LiveShieldState.update { it.copy(walkState = WalkWithMeState()) }
                    Toast.makeText(this@WalkWithMeActivity, "Check-in missed! Auto-SOS triggered.", Toast.LENGTH_LONG).show()
                    ShieldForegroundService.triggerSos(this@WalkWithMeActivity, "WALK_TIMEOUT")
                    finish()
                    break
                } else {
                    LiveShieldState.update { it.copy(walkState = w.copy(remainingSec = rem)) }
                }
                delay(1000L)
            }
        }
    }

    private fun showCheckInPinDialog() {
        val db = DialogPinVerifyBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(this)
            .setTitle("Confirm Safe Arrival")
            .setView(db.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("I'm Safe") { _, _ ->
                val pin = db.etVerifyPin.text?.toString()?.trim().orEmpty()
                when {
                    prefs.verifyRealPin(pin) -> {
                        LiveShieldState.update { it.copy(walkState = WalkWithMeState()) }
                        Toast.makeText(this, "Safe arrival confirmed!", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    prefs.verifyDuressPin(pin) -> {
                        LiveShieldState.update { it.copy(walkState = WalkWithMeState()) }
                        ShieldForegroundService.triggerSos(this, "DURESS")
                        ShieldForegroundService.escalateToDuress(this)
                        Toast.makeText(this, "Safe arrival confirmed!", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    else -> Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun observeWalkState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                LiveShieldState.telemetry.collect { st ->
                    val w = st.walkState
                    binding.cardCountdown.visibility = if (w.isActive) View.VISIBLE else View.GONE
                    if (w.isActive) {
                        binding.tvWalkDestActive.text = "Heading to ${w.destination}"
                        val m = w.remainingSec / 60
                        val s = w.remainingSec % 60
                        binding.tvWalkCountdown.text = String.format(Locale.US, "%02d:%02d", m, s)
                    }
                }
            }
        }
    }
}
