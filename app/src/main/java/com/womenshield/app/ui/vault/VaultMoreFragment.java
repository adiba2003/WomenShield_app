package com.womenshield.app.ui.vault;

import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.womenshield.app.data.model.EvidenceRecord;
import com.womenshield.app.data.model.SosSessionLog;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.databinding.DialogDualPinSetupBinding;
import com.womenshield.app.databinding.FragmentVaultMoreBinding;
import com.womenshield.app.databinding.ItemEvidenceBinding;
import com.womenshield.app.databinding.ItemSessionLogBinding;
import com.womenshield.app.ui.stealth.CalculatorDisguiseActivity;
import com.womenshield.app.utils.HashUtils;
import com.womenshield.app.utils.SosShareHelper;
import com.womenshield.app.utils.StealthModeHelper;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class VaultMoreFragment extends Fragment {
    private FragmentVaultMoreBinding binding;
    private ShieldPreferences prefs;
    private ShieldRepository repository;
    private MediaPlayer mediaPlayer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVaultMoreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new ShieldPreferences(requireContext());
        repository = new ShieldRepository(requireContext());

        setupToggles();
        setupLists();
        String email = prefs.getUserEmail();
        binding.tvActiveAccountInfo.setText("Account: " + prefs.getUserName()
                + (email.isEmpty() ? "" : " (" + email + ")"));
    }

    private void setupToggles() {
        binding.swShakeSos.setChecked(prefs.isShakeEnabled());
        binding.sliderShakeSensitivity.setValue(prefs.getShakeSensitivity());
        binding.tvShakeSensLabel.setText("Shake sensitivity: " + prefs.getShakeSensitivity() + " / 10");
        binding.swVolumeTrigger.setChecked(prefs.isVolumeTriggerEnabled());
        binding.swAutoAudio.setChecked(prefs.isAutoAudioEnabled());
        binding.swLowBatteryBeacon.setChecked(prefs.isLowBatteryBeaconEnabled());
        binding.swCommunityAlert.setChecked(prefs.isCommunityAlertEnabled());
        binding.swStealthDisguise.setChecked(prefs.isStealthEnabled());

        binding.swShakeSos.setOnCheckedChangeListener((b, checked) -> prefs.setShakeEnabled(checked));
        binding.sliderShakeSensitivity.addOnChangeListener((s, value, fromUser) -> {
            int v = (int) value;
            prefs.setShakeSensitivity(v);
            binding.tvShakeSensLabel.setText("Shake sensitivity: " + v + " / 10");
        });
        binding.swVolumeTrigger.setOnCheckedChangeListener((b, checked) -> prefs.setVolumeTriggerEnabled(checked));
        binding.swAutoAudio.setOnCheckedChangeListener((b, checked) -> prefs.setAutoAudioEnabled(checked));
        binding.swLowBatteryBeacon.setOnCheckedChangeListener((b, checked) -> prefs.setLowBatteryBeaconEnabled(checked));
        binding.swCommunityAlert.setOnCheckedChangeListener((b, checked) -> prefs.setCommunityAlertEnabled(checked));
        binding.swStealthDisguise.setOnCheckedChangeListener((b, checked) -> {
            StealthModeHelper.setStealthEnabled(requireContext(), checked);
            if (checked) {
                Toast.makeText(requireContext(),
                        "App disguised as Calculator! Unlock: " + prefs.getCalculatorUnlockCode() + "=",
                        Toast.LENGTH_LONG).show();
                startActivity(new Intent(requireContext(), CalculatorDisguiseActivity.class));
            } else {
                Toast.makeText(requireContext(), "WomenShield icon restored.", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnSetupDualPin.setOnClickListener(v -> showDualPinDialog());
        binding.btnConfigFakeCall.setOnClickListener(v -> showFakeCallerDialog());
        binding.btnSignOutVault.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Sign Out?")
                    .setMessage(com.womenshield.app.core.LiveShieldState.isEmergencyRunning()
                            ? "Stop active SOS with your PIN before signing out."
                            : "Are you sure you want to sign out of WomenShield?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Sign Out", (d, w) -> {
                        if (com.womenshield.app.core.LiveShieldState.isEmergencyRunning()) {
                            Toast.makeText(requireContext(), "Stop active SOS first!", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        com.womenshield.app.utils.SirenManager.stop();
                        prefs.clearSession();
                        com.womenshield.app.core.LiveShieldState.resetForUserSwitch();
                        Intent i = new Intent(requireContext(), com.womenshield.app.ui.auth.AuthActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        i.putExtra("START_LOGIN", true);
                        startActivity(i);
                    })
                    .show();
        });
    }

    private void showDualPinDialog() {
        DialogDualPinSetupBinding db = DialogDualPinSetupBinding.inflate(getLayoutInflater());
        db.etCalcCode.setText(prefs.getCalculatorUnlockCode());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Dual-PIN & Stealth Code")
                .setView(db.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Update", (d, w) -> {
                    String real = db.etRealPin.getText() != null ? db.etRealPin.getText().toString().trim() : "";
                    String duress = db.etDuressPin.getText() != null ? db.etDuressPin.getText().toString().trim() : "";
                    String code = db.etCalcCode.getText() != null ? db.etCalcCode.getText().toString().trim() : "";
                    if (real.length() >= 4) prefs.setRealPin(real);
                    if (duress.length() >= 4) prefs.setDuressPin(duress);
                    if (code.length() >= 2) prefs.setCalculatorUnlockCode(code);
                    Toast.makeText(requireContext(), "Security codes updated.", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showFakeCallerDialog() {
        LinearLayout wrap = new LinearLayout(requireContext());
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(48, 24, 48, 8);
        EditText etName = new EditText(requireContext());
        etName.setHint("Caller Name");
        etName.setText(prefs.getFakeCallerName());
        EditText etNum = new EditText(requireContext());
        etNum.setHint("Caller Number");
        etNum.setText(prefs.getFakeCallerNumber());
        wrap.addView(etName);
        wrap.addView(etNum);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Fake Call Identity")
                .setView(wrap)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String nm = etName.getText().toString().trim();
                    String num = etNum.getText().toString().trim();
                    prefs.setFakeCallerName(nm.isEmpty() ? "Baba" : nm);
                    prefs.setFakeCallerNumber(num.isEmpty() ? "+880 1711-000999" : num);
                    Toast.makeText(requireContext(), "Fake caller updated!", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void setupLists() {
        EvidenceAdapter evAdapter = new EvidenceAdapter(
                this::playEvidence,
                r -> {
                    String report = "WomenShield Evidence Record\nTitle: " + r.title
                            + "\nSession: " + r.sessionId
                            + "\nCoords: " + r.latitude + ", " + r.longitude
                            + "\nMap: " + SosShareHelper.buildMapsUrl(r.latitude, r.longitude)
                            + "\nSHA-256: " + r.sha256Hash
                            + "\nTimestamp: " + new Date(r.timestamp);
                    SosShareHelper.openShareSheet(requireContext(), report);
                },
                r -> repository.deleteEvidenceAsync(r)
        );
        SessionAdapter ssAdapter = new SessionAdapter();

        binding.rvEvidence.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvEvidence.setAdapter(evAdapter);
        binding.rvSessions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSessions.setAdapter(ssAdapter);

        repository.observeEvidence().observe(getViewLifecycleOwner(), list -> {
            List<EvidenceRecord> safe = list != null ? list : new ArrayList<>();
            binding.tvEvidenceEmpty.setVisibility(safe.isEmpty() ? View.VISIBLE : View.GONE);
            evAdapter.setItems(safe);
        });
        repository.observeSessions().observe(getViewLifecycleOwner(), list ->
                ssAdapter.setItems(list != null ? list : new ArrayList<>()));
    }

    private void playEvidence(EvidenceRecord record) {
        if (record.filePath == null || record.filePath.isEmpty() || !new File(record.filePath).exists()) {
            Toast.makeText(requireContext(),
                    "Verified Beacon Hash: " + HashUtils.shortHash(record.sha256Hash), Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (mediaPlayer != null) mediaPlayer.release();
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(record.filePath);
            mediaPlayer.prepare();
            mediaPlayer.start();
            Toast.makeText(requireContext(), "Playing audio evidence…", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Cannot play audio chunk", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        if (mediaPlayer != null) { mediaPlayer.release(); mediaPlayer = null; }
        binding = null;
        super.onDestroyView();
    }

    interface EvAction { void run(EvidenceRecord r); }

    static class EvidenceAdapter extends RecyclerView.Adapter<EvidenceAdapter.VH> {
        private List<EvidenceRecord> items = new ArrayList<>();
        private final EvAction onPlay, onShare, onDelete;
        private final SimpleDateFormat fmt = new SimpleDateFormat("MMM dd, hh:mm a", Locale.US);

        EvidenceAdapter(EvAction onPlay, EvAction onShare, EvAction onDelete) {
            this.onPlay = onPlay;
            this.onShare = onShare;
            this.onDelete = onDelete;
        }

        void setItems(List<EvidenceRecord> list) { this.items = list; notifyDataSetChanged(); }

        static class VH extends RecyclerView.ViewHolder {
            final ItemEvidenceBinding b;
            VH(ItemEvidenceBinding b) { super(b.getRoot()); this.b = b; }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(ItemEvidenceBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            EvidenceRecord r = items.get(pos);
            h.b.tvEvidenceTitle.setText(r.title);
            h.b.tvEvidenceMeta.setText(fmt.format(new Date(r.timestamp)) + " • "
                    + String.format(Locale.US, "%.4f, %.4f", r.latitude, r.longitude));
            h.b.tvEvidenceHash.setText("SHA-256: " + HashUtils.shortHash(r.sha256Hash));
            h.b.btnPlayEvidence.setOnClickListener(v -> onPlay.run(r));
            h.b.btnShareEvidence.setOnClickListener(v -> onShare.run(r));
            h.b.btnDeleteEvidence.setOnClickListener(v -> onDelete.run(r));
        }

        @Override public int getItemCount() { return items.size(); }
    }

    static class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.VH> {
        private List<SosSessionLog> items = new ArrayList<>();
        void setItems(List<SosSessionLog> list) { this.items = list; notifyDataSetChanged(); }

        static class VH extends RecyclerView.ViewHolder {
            final ItemSessionLogBinding b;
            VH(ItemSessionLogBinding b) { super(b.getRoot()); this.b = b; }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(ItemSessionLogBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            SosSessionLog s = items.get(pos);
            h.b.tvSessionId.setText(s.sessionId);
            h.b.tvSessionBadge.setText(s.alertMode);
            h.b.tvSessionMeta.setText("Trigger: " + s.triggerSource + " • "
                    + s.breadcrumbCount + " breadcrumbs • " + s.smsDispatchedCount + " SMS");
        }

        @Override public int getItemCount() { return items.size(); }
    }
}
