package com.womenshield.app.ui.home;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.womenshield.app.R;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.model.SafetyPin;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.databinding.FragmentHomeBinding;
import com.womenshield.app.service.ShieldForegroundService;
import com.womenshield.app.ui.defense.SelfDefenseActivity;
import com.womenshield.app.ui.fakecall.FakeCallActivity;
import com.womenshield.app.ui.helplines.HelplinesActivity;
import com.womenshield.app.ui.laws.WomenLawsActivity;
import com.womenshield.app.ui.main.MainActivity;
import com.womenshield.app.ui.nearby.NearbyHelpActivity;
import com.womenshield.app.ui.report.IncidentReportActivity;
import com.womenshield.app.ui.sms.SmsAlertActivity;
import com.womenshield.app.ui.sos.SosActiveActivity;
import com.womenshield.app.ui.stealth.CalculatorDisguiseActivity;
import com.womenshield.app.ui.tracker.GuardianLiveTrackerActivity;
import com.womenshield.app.ui.walk.WalkWithMeActivity;
import com.womenshield.app.utils.GeoUtils;
import com.womenshield.app.utils.SirenManager;
import com.womenshield.app.utils.SosShareHelper;
import com.womenshield.app.utils.StealthModeHelper;

import java.util.Locale;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private ShieldPreferences prefs;
    private ShieldRepository repository;
    private ObjectAnimator pulseAnim;
    private int guardianCount = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new ShieldPreferences(requireContext());
        repository = new ShieldRepository(requireContext());

        startPulseAnimation();
        bindActions();
        observeState();
    }

    private void startPulseAnimation() {
        pulseAnim = ObjectAnimator.ofPropertyValuesHolder(
                binding.sosPulseOuter,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.96f, 1.07f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.96f, 1.16f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.55f, 0.12f)
        );
        pulseAnim.setDuration(1400L);
        pulseAnim.setRepeatMode(ObjectAnimator.REVERSE);
        pulseAnim.setRepeatCount(ObjectAnimator.INFINITE);
        pulseAnim.start();
    }

    private void bindActions() {
        binding.btnSosTrigger.setOnClickListener(v -> {
            if (LiveShieldState.getSnapshot().mode == LiveShieldState.ShieldMode.SOS_ACTIVE) {
                startActivity(new Intent(requireContext(), SosActiveActivity.class));
            } else {
                ShieldForegroundService.triggerSos(requireContext(), "PANIC_BUTTON");
            }
        });
        binding.btnSosTrigger.setOnLongClickListener(v -> {
            ShieldForegroundService.triggerSos(requireContext(), "HOLD_PANIC");
            return true;
        });

        binding.cardContactsTile.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTab(R.id.nav_contacts);
            }
        });
        binding.cardSmsAlertTile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SmsAlertActivity.class)));
        binding.cardWomenLawsTile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), WomenLawsActivity.class)));
        binding.cardSelfDefenseTile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SelfDefenseActivity.class)));
        binding.cardHelplinesTile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), HelplinesActivity.class)));
        binding.cardNearbyTile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NearbyHelpActivity.class)));

        View.OnClickListener sirenClick = v -> {
            boolean active = SirenManager.toggle(requireContext());
            Toast.makeText(requireContext(),
                    active ? "LOUD SIREN ON! Tap again to stop." : "Siren stopped.",
                    Toast.LENGTH_SHORT).show();
        };
        binding.cardSirenTile.setOnClickListener(sirenClick);
        binding.btnQuickSirenTop.setOnClickListener(sirenClick);

        binding.btnSignOutTop.setOnClickListener(v -> confirmSignOut());

        binding.cardReportTile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), IncidentReportActivity.class)));
        binding.cardWalkWithMe.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), WalkWithMeActivity.class)));
        binding.cardWalkBanner.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), WalkWithMeActivity.class)));
        binding.cardFakeCall.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FakeCallActivity.class)));
        binding.cardStealthMode.setOnClickListener(v -> confirmStealthMode());
        binding.cardGuardianView.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), GuardianLiveTrackerActivity.class)));

        binding.btnCall999.setOnClickListener(v ->
                SosShareHelper.dialEmergencyNumber(requireContext(), "999"));
        binding.btnShareLiveLink.setOnClickListener(v -> {
            LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();
            String msg = SosShareHelper.buildEmergencyMessage(
                    "Sharing my live safety location via WomenShield.",
                    st.latitude, st.longitude, st.batteryPercent, st.speedKmh,
                    st.mode == LiveShieldState.ShieldMode.SOS_ACTIVE ? "NORMAL" : "SHARE",
                    st.sessionId);
            SosShareHelper.openShareSheet(requireContext(), msg);
        });
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sign Out?")
                .setMessage(LiveShieldState.isEmergencyRunning()
                        ? "An emergency SOS is currently active. Stop SOS with your PIN before signing out."
                        : "Are you sure you want to sign out of WomenShield?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Sign Out", (d, w) -> {
                    if (LiveShieldState.isEmergencyRunning()) {
                        Toast.makeText(requireContext(), "Stop active SOS first!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    SirenManager.stop();
                    prefs.setLoggedIn(false);
                    prefs.setUserEmail("");
                    prefs.setUserName("WomenShield User");
                    Intent intent = new Intent(requireContext(), com.womenshield.app.ui.auth.AuthActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    intent.putExtra("START_LOGIN", true);
                    startActivity(intent);
                })
                .show();
    }

    private void confirmStealthMode() {
        String code = prefs.getCalculatorUnlockCode();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Enable Calculator Stealth?")
                .setMessage("Your app icon hides as 'Calculator'. Type " + code + " then press '=' to unlock WomenShield.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Hide Now", (d, w) -> {
                    StealthModeHelper.setStealthEnabled(requireContext(), true);
                    Toast.makeText(requireContext(), "Stealth Mode active! Unlock with " + code + "=", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(requireContext(), CalculatorDisguiseActivity.class));
                })
                .show();
    }

    private void observeState() {
        LiveShieldState.observe().observe(getViewLifecycleOwner(), st -> {
            boolean isSos = st.mode == LiveShieldState.ShieldMode.SOS_ACTIVE;
            binding.tvStatusPill.setText(getString(isSos ? R.string.status_sos_active : R.string.status_standby));
            binding.tvSyncSubtitle.setText("Hello, " + prefs.getUserName());
            binding.tvAreaSafetyMeta.setText("GPS ±" + (int) st.accuracyMeters
                    + "m • Battery " + st.batteryPercent + "% • " + guardianCount + " Guardians");

            LiveShieldState.WalkWithMeState w = st.walkState;
            if (w.isActive) {
                binding.cardWalkBanner.setVisibility(View.VISIBLE);
                binding.tvWalkBannerTitle.setText("Walk With Me • " + w.destination);
                binding.tvWalkBannerTime.setText(String.format(Locale.US, "%02d:%02d remaining",
                        w.remainingSec / 60, w.remainingSec % 60));
            } else {
                binding.cardWalkBanner.setVisibility(View.GONE);
            }
        });

        repository.observeContacts().observe(getViewLifecycleOwner(), list -> {
            guardianCount = list != null ? list.size() : 0;
            LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();
            binding.tvAreaSafetyMeta.setText("GPS ±" + (int) st.accuracyMeters
                    + "m • Battery " + st.batteryPercent + "% • " + guardianCount + " Guardians");
        });

        repository.observeSafetyPins().observe(getViewLifecycleOwner(), pins -> {
            int safe = 0, unsafe = 0;
            if (pins != null) {
                for (SafetyPin p : pins) {
                    if ("UNSAFE".equals(p.category)) unsafe++; else safe++;
                }
            }
            binding.tvAreaSafetyScore.setText("Area Safety Score: "
                    + GeoUtils.computeSafetyScore(safe, unsafe) + "/100");
        });

        SirenManager.observePlaying().observe(getViewLifecycleOwner(),
                playing -> binding.tvSirenTileTitle.setText(Boolean.TRUE.equals(playing) ? "STOP SIREN" : "LOUD SIREN"));
    }

    @Override
    public void onDestroyView() {
        if (pulseAnim != null) pulseAnim.cancel();
        binding = null;
        super.onDestroyView();
    }
}
