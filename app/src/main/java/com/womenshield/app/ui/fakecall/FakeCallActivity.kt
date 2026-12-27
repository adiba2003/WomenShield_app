package com.womenshield.app.ui.fakecall

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.databinding.ActivityFakeCallBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class FakeCallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFakeCallBinding
    private lateinit var prefs: ShieldPreferences
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var callTimerJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFakeCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = ShieldPreferences(this)
        binding.tvCallerName.text = prefs.fakeCallerName
        binding.tvCallerNumber.text = prefs.fakeCallerNumber
        binding.tvCallerAvatar.text = prefs.fakeCallerName.firstOrNull()?.uppercase() ?: "B"

        startRinging()

        binding.btnDeclineCall.setOnClickListener {
            stopRinging()
            finish()
        }

        binding.btnAcceptCall.setOnClickListener {
            stopRinging()
            binding.rowIncoming.visibility = View.GONE
            binding.rowActiveCall.visibility = View.VISIBLE
            binding.tvCallStatus.text = "On call"
            startActiveCallTimer()
        }

        binding.btnEndActiveCall.setOnClickListener {
            callTimerJob?.cancel()
            finish()
        }
    }

    private fun startRinging() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(this, uri)
            ringtone?.play()
        } catch (_: Exception) {
        }

        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 700, 600, 700)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopRinging() {
        try {
            ringtone?.stop()
        } catch (_: Exception) {
        }
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun startActiveCallTimer() {
        callTimerJob = lifecycleScope.launch {
            var secs = 0
            while (isActive) {
                val m = secs / 60
                val s = secs % 60
                binding.tvActiveCallTimer.text = String.format(Locale.US, "%02d:%02d", m, s)
                delay(1000L)
                secs++
            }
        }
    }

    override fun onDestroy() {
        stopRinging()
        callTimerJob?.cancel()
        super.onDestroy()
    }
}
