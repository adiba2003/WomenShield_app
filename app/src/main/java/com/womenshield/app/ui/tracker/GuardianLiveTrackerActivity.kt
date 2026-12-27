package com.womenshield.app.ui.tracker

import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.womenshield.app.R
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.core.ShieldMode
import com.womenshield.app.databinding.ActivityGuardianTrackerBinding
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

/**
 * Live demo of what a trusted guardian sees in real time — including hidden DURESS_SILENT escalations!
 */
class GuardianLiveTrackerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGuardianTrackerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGuardianTrackerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnTrackerBack.setOnClickListener { finish() }

        binding.trackerMap.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            val st = LiveShieldState.telemetry.value
            controller.setCenter(GeoPoint(st.latitude, st.longitude))
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                LiveShieldState.telemetry.collect { st ->
                    val map = binding.trackerMap
                    map.overlays.clear()

                    if (st.breadcrumbs.size >= 2) {
                        val poly = Polyline(map).apply {
                            outlinePaint.color = Color.parseColor("#E63956")
                            outlinePaint.strokeWidth = 10f
                            setPoints(st.breadcrumbs.map { GeoPoint(it.latitude, it.longitude) })
                        }
                        map.overlays.add(poly)
                    }

                    val point = GeoPoint(st.latitude, st.longitude)
                    val marker = Marker(map).apply {
                        position = point
                        title = "Protected User"
                        snippet = "Battery ${st.batteryPercent}% • ${"%.1f".format(Locale.US, st.speedKmh)} km/h"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(marker)
                    map.controller.animateTo(point)
                    map.invalidate()

                    binding.tvTrackerMode.text = when (st.mode) {
                        ShieldMode.DURESS_SILENT -> "MODE: CRITICAL DURESS (FAKE CANCELLED ON USER PHONE!)"
                        ShieldMode.SOS_ACTIVE -> "MODE: ACTIVE SOS BROADCAST"
                        ShieldMode.STANDBY -> "MODE: STANDBY MONITOR"
                    }
                    binding.tvTrackerMode.setTextColor(
                        ContextCompat.getColor(
                            this@GuardianLiveTrackerActivity,
                            when (st.mode) {
                                ShieldMode.DURESS_SILENT -> R.color.ws_danger_red
                                ShieldMode.SOS_ACTIVE -> R.color.ws_coral
                                ShieldMode.STANDBY -> R.color.ws_safe_teal
                            }
                        )
                    )
                    binding.tvTrackerCoords.text = String.format(
                        Locale.US,
                        "Coords: %.6f, %.6f (±%.0fm)",
                        st.latitude,
                        st.longitude,
                        st.accuracyMeters
                    )
                    binding.tvTrackerTelemetry.text = String.format(
                        Locale.US,
                        "Speed: %.1f km/h • Battery: %d%% • Breadcrumbs: %d • Audio: %d",
                        st.speedKmh,
                        st.batteryPercent,
                        st.breadcrumbs.size,
                        st.audioChunksRecorded
                    )
                    binding.tvTrackerDuressNotice.text = when (st.mode) {
                        ShieldMode.DURESS_SILENT -> "⚠ DO NOT call user back loudly — covert emergency!"
                        ShieldMode.SOS_ACTIVE -> "Streaming live route & 20s SHA-256 audio evidence"
                        ShieldMode.STANDBY -> "No active alert. Ready for instant real-time stream."
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        binding.trackerMap.onResume()
    }

    override fun onPause() {
        binding.trackerMap.onPause()
        super.onPause()
    }
}
