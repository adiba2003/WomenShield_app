package com.womenshield.app.ui.main;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.womenshield.app.R;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.databinding.ActivityMainBinding;
import com.womenshield.app.service.ShieldForegroundService;
import com.womenshield.app.ui.contacts.ContactsFragment;
import com.womenshield.app.ui.home.HomeFragment;
import com.womenshield.app.ui.map.SafeMapFragment;
import com.womenshield.app.ui.sos.SosActiveActivity;
import com.womenshield.app.ui.vault.VaultMoreFragment;
import com.womenshield.app.utils.VolumePatternDetector;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private ShieldPreferences prefs;
    private VolumePatternDetector volumeDetector;

    private final ActivityResultLauncher<String[]> permissionsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (prefs.isShakeEnabled()) {
                    try { ShieldForegroundService.startMonitoring(this); } catch (Exception ignored) {}
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = new ShieldPreferences(this);
        if (!prefs.isLoggedIn()) {
            Intent login = new Intent(this, com.womenshield.app.ui.auth.AuthActivity.class);
            login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            login.putExtra("START_LOGIN", true);
            startActivity(login);
            finish();
            return;
        }
        volumeDetector = new VolumePatternDetector(() -> {
            if (prefs.isVolumeTriggerEnabled() && !LiveShieldState.isEmergencyRunning()) {
                Toast.makeText(this, "Silent Volume Pattern Triggered!", Toast.LENGTH_SHORT).show();
                ShieldForegroundService.triggerSos(this, "VOLUME_3X");
            }
        });

        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                openFragment(new HomeFragment());
            } else if (id == R.id.nav_map) {
                openFragment(new SafeMapFragment());
            } else if (id == R.id.nav_contacts) {
                openFragment(new ContactsFragment());
            } else if (id == R.id.nav_vault) {
                openFragment(new VaultMoreFragment());
            } else {
                return false;
            }
            return true;
        });

        if (savedInstanceState == null) {
            openFragment(new HomeFragment());
        }

        binding.bannerSosActive.setOnClickListener(v ->
                startActivity(new Intent(this, SosActiveActivity.class)));

        LiveShieldState.observe().observe(this, state -> {
            binding.bannerSosActive.setVisibility(
                    state.mode == LiveShieldState.ShieldMode.SOS_ACTIVE ? View.VISIBLE : View.GONE);
        });

        requestEssentialPermissions();
    }

    public void openTab(int itemId) {
        binding.bottomNav.setSelectedItemId(itemId);
    }

    private void openFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN &&
                (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP
                        || event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            volumeDetector.onVolumeKeyPressed();
        }
        return super.dispatchKeyEvent(event);
    }

    private void requestEssentialPermissions() {
        List<String> needed = new ArrayList<>();
        needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
        needed.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        needed.add(Manifest.permission.RECORD_AUDIO);
        needed.add(Manifest.permission.SEND_SMS);
        needed.add(Manifest.permission.CALL_PHONE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        List<String> missing = new ArrayList<>();
        for (String p : needed) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                missing.add(p);
            }
        }
        if (!missing.isEmpty()) {
            permissionsLauncher.launch(missing.toArray(new String[0]));
        } else if (prefs.isShakeEnabled()) {
            try { ShieldForegroundService.startMonitoring(this); } catch (Exception ignored) {}
        }
    }
}
