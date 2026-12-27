package com.womenshield.app.ui.home

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.womenshield.app.R
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.core.ShieldMode
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.databinding.FragmentHomeBinding
import com.womenshield.app.service.ShieldForegroundService
import com.womenshield.app.ui.defense.SelfDefenseActivity
import com.womenshield.app.ui.fakecall.FakeCallActivity
import com.womenshield.app.ui.helplines.HelplinesActivity
import com.womenshield.app.ui.laws.WomenLawsActivity
import com.womenshield.app.ui.main.MainActivity
import com.womenshield.app.ui.nearby.NearbyHelpActivity
import com.womenshield.app.ui.report.IncidentReportActivity
import com.womenshield.app.ui.sms.SmsAlertActivity
import com.womenshield.app.ui.sos.SosActiveActivity
import com.womenshield.app.ui.stealth.CalculatorDisguiseActivity
import com.womenshield.app.ui.tracker.GuardianLiveTrackerActivity
import com.womenshield.app.ui.walk.WalkWithMeActivity
import com.womenshield.app.utils.GeoUtils
import com.womenshield.app.utils.SirenManager
import com.womenshield.app.utils.SosShareHelper
import com.womenshield.app.utils.StealthModeHelper
import kotlinx.coroutines.launch
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: ShieldPreferences
    private lateinit var repository: ShieldRepository
    private var pulseAnim: ObjectAnimator? = null
    private var guardianCount = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = ShieldPreferences(requireContext())
        repository = ShieldRepository(requireContext())

        startPulseAnimation()
        bindActions()
        observeState()
    }

    private fun startPulseAnimation() {
        pulseAnim = ObjectAnimator.ofPropertyValuesHolder(
            binding.sosPulseOuter,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.96f, 1.07f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.96f, 1.16f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.55f, 0.12f)
        ).apply {
            duration = 1400L
            repeatMode = ObjectAnimator.REVERSE
            repeatCount = ObjectAnimator.INFINITE
            start()
        }
    }

    private fun bindActions() {
        binding.btnSosTrigger.setOnClickListener {
            if (LiveShieldState.telemetry.value.mode == ShieldMode.SOS_ACTIVE) {
                startActivity(Intent(requireContext(), SosActiveActivity::class.java))
            } else {
                ShieldForegroundService.triggerSos(requireContext(), "PANIC_BUTTON")
            }
        }
        binding.btnSosTrigger.setOnLongClickListener {
            ShieldForegroundService.triggerSos(requireContext(), "HOLD_PANIC")
            true
        }

        // Core PDF buttons
        binding.cardContactsTile.setOnClickListener {
            (activity as? MainActivity)?.openTab(R.id.nav_contacts)
        }
        binding.cardSmsAlertTile.setOnClickListener {
            startActivity(Intent(requireContext(), SmsAlertActivity::class.java))
        }
        binding.cardWomenLawsTile.setOnClickListener {
            startActivity(Intent(requireContext(), WomenLawsActivity::class.java))
        }
        binding.cardSelfDefenseTile.setOnClickListener {
            startActivity(Intent(requireContext(), SelfDefenseActivity::class.java))
        }
        binding.cardHelplinesTile.setOnClickListener {
            startActivity(Intent(requireContext(), HelplinesActivity::class.java))
        }
        binding.cardNearbyTile.setOnClickListener {
            startActivity(Intent(requireContext(), NearbyHelpActivity::class.java))
        }

        // Advanced & Stealth Tools
        val sirenClick = View.OnClickListener {
            val active = SirenManager.toggle(requireContext())
            Toast.makeText(
                requireContext(),
                if (active) "LOUD SIREN ON! Tap again to stop." else "Siren stopped.",
                Toast.LENGTH_SHORT
            ).show()
        }
        binding.cardSirenTile.setOnClickListener(sirenClick)
        binding.btnQuickSirenTop.setOnClickListener(sirenClick)

        binding.cardReportTile.setOnClickListener {
            startActivity(Intent(requireContext(), IncidentReportActivity::class.java))
        }
        binding.cardWalkWithMe.setOnClickListener {
            startActivity(Intent(requireContext(), WalkWithMeActivity::class.java))
        }
        binding.cardWalkBanner.setOnClickListener {
            startActivity(Intent(requireContext(), WalkWithMeActivity::class.java))
        }
        binding.cardFakeCall.setOnClickListener {
            startActivity(Intent(requireContext(), FakeCallActivity::class.java))
        }
        binding.cardStealthMode.setOnClickListener { confirmStealthMode() }
        binding.cardGuardianView.setOnClickListener {
            startActivity(Intent(requireContext(), GuardianLiveTrackerActivity::class.java))
        }

        binding.btnCall999.setOnClickListener {
            SosShareHelper.dialEmergencyNumber(requireContext(), "999")
        }
        binding.btnShareLiveLink.setOnClickListener {
            val st = LiveShieldState.telemetry.value
            val msg = SosShareHelper.buildEmergencyMessage(
                baseMessage = "Sharing my live safety location via WomenShield.",
                lat = st.latitude,
                lng = st.longitude,
                batteryPercent = st.batteryPercent,
                speedKmh = st.speedKmh,
                alertMode = if (st.mode == ShieldMode.SOS_ACTIVE) "NORMAL" else "SHARE",
                sessionId = st.sessionId
            )
            SosShareHelper.openShareSheet(requireContext(), msg)
        }
    }

    private fun confirmStealthMode() {
        val code = prefs.calculatorUnlockCode
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Enable Calculator Stealth?")
            .setMessage("Your app icon hides as 'Calculator'. Type $code then press '=' inside the calculator to unlock WomenShield.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Hide Now") { _, _ ->
                StealthModeHelper.setStealthEnabled(requireContext(), true)
                Toast.makeText(requireContext(), "Stealth Mode active! Unlock with $code=", Toast.LENGTH_LONG).show()
                startActivity(Intent(requireContext(), CalculatorDisguiseActivity::class.java))
            }
            .show()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    LiveShieldState.telemetry.collect { st ->
                        val isVisibleSos = st.mode == ShieldMode.SOS_ACTIVE
                        binding.tvStatusPill.text = if (isVisibleSos) {
                            getString(R.string.status_sos_active)
                        } else {
                            getString(R.string.status_standby)
                        }
                        binding.tvSyncSubtitle.text = "Hello, ${prefs.userName}"
                        binding.tvAreaSafetyMeta.text =
                            "GPS ±${st.accuracyMeters.toInt()}m • Battery ${st.batteryPercent}% • $guardianCount Guardians"

                        val walk = st.walkState
                        if (walk.isActive) {
                            binding.cardWalkBanner.visibility = View.VISIBLE
                            binding.tvWalkBannerTitle.text = "Walk With Me • ${walk.destination}"
                            binding.tvWalkBannerTime.text = String.format(
                                Locale.US,
                                "%02d:%02d remaining",
                                walk.remainingSec / 60,
                                walk.remainingSec % 60
                            )
                        } else {
                            binding.cardWalkBanner.visibility = View.GONE
                        }
                    }
                }
                launch {
                    repository.contactsFlow.collect { list ->
                        guardianCount = list.size
                        val st = LiveShieldState.telemetry.value
                        binding.tvAreaSafetyMeta.text =
                            "GPS ±${st.accuracyMeters.toInt()}m • Battery ${st.batteryPercent}% • $guardianCount Guardians"
                    }
                }
                launch {
                    repository.safetyPinsFlow.collect { pins ->
                        val safe = pins.count { it.category != "UNSAFE" }
                        val unsafe = pins.count { it.category == "UNSAFE" }
                        val score = GeoUtils.computeSafetyScore(safe, unsafe)
                        binding.tvAreaSafetyScore.text = "Area Safety Score: $score/100"
                    }
                }
                launch {
                    SirenManager.isPlaying.collect { playing ->
                        binding.tvSirenTileTitle.text = if (playing) "STOP SIREN" else "LOUD SIREN"
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        pulseAnim?.cancel()
        _binding = null
        super.onDestroyView()
    }
}
