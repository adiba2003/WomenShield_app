package com.womenshield.app.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.womenshield.app.R
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.core.ShieldMode
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.databinding.ActivityMainBinding
import com.womenshield.app.service.ShieldForegroundService
import com.womenshield.app.ui.contacts.ContactsFragment
import com.womenshield.app.ui.home.HomeFragment
import com.womenshield.app.ui.map.SafeMapFragment
import com.womenshield.app.ui.sos.SosActiveActivity
import com.womenshield.app.ui.vault.VaultMoreFragment
import com.womenshield.app.utils.VolumePatternDetector
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: ShieldPreferences
    private lateinit var volumeDetector: VolumePatternDetector

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (prefs.isShakeEnabled) {
            try {
                ShieldForegroundService.startMonitoring(this)
            } catch (_: Exception) {
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = ShieldPreferences(this)
        volumeDetector = VolumePatternDetector {
            if (prefs.isVolumeTriggerEnabled && !LiveShieldState.isEmergencyRunning()) {
                Toast.makeText(this, "Silent Volume Pattern Triggered!", Toast.LENGTH_SHORT).show()
                ShieldForegroundService.triggerSos(this, "VOLUME_3X")
            }
        }

        setupBottomNav()
        if (savedInstanceState == null) {
            openFragment(HomeFragment())
        }

        binding.bannerSosActive.setOnClickListener {
            startActivity(Intent(this, SosActiveActivity::class.java))
        }

        observeLiveBanner()
        requestEssentialPermissions()
    }

    private fun setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> openFragment(HomeFragment())
                R.id.nav_map -> openFragment(SafeMapFragment())
                R.id.nav_contacts -> openFragment(ContactsFragment())
                R.id.nav_vault -> openFragment(VaultMoreFragment())
                else -> return@setOnItemSelectedListener false
            }
            true
        }
    }

    fun openTab(itemId: Int) {
        binding.bottomNav.selectedItemId = itemId
    }

    private fun openFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun observeLiveBanner() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                LiveShieldState.telemetry.collect { state ->
                    // Show banner ONLY during visible SOS (hide during DURESS_SILENT fake-cancel!)
                    binding.bannerSosActive.visibility =
                        if (state.mode == ShieldMode.SOS_ACTIVE) View.VISIBLE else View.GONE
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN &&
            (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            volumeDetector.onVolumeKeyPressed()
        }
        return super.dispatchKeyEvent(event)
    }

    private fun requestEssentialPermissions() {
        val needed = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.SEND_SMS,
            Manifest.permission.CALL_PHONE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionsLauncher.launch(missing.toTypedArray())
        } else if (prefs.isShakeEnabled) {
            try {
                ShieldForegroundService.startMonitoring(this)
            } catch (_: Exception) {
            }
        }
    }
}
