package com.womenshield.app.ui.map

import android.graphics.Color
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
import com.womenshield.app.data.model.SafetyPin
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.databinding.DialogAddPinBinding
import com.womenshield.app.databinding.FragmentSafeMapBinding
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

class SafeMapFragment : Fragment() {

    private var _binding: FragmentSafeMapBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ShieldRepository
    private var allPins: List<SafetyPin> = emptyList()
    private var selectedCategory: String = "ALL"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSafeMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = ShieldRepository(requireContext())

        setupMap()
        setupFilters()

        binding.fabAddPin.setOnClickListener { showAddPinDialog() }
        observeData()
    }

    private fun setupMap() {
        val state = LiveShieldState.telemetry.value
        binding.mapView.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.2)
            controller.setCenter(GeoPoint(state.latitude, state.longitude))
        }
    }

    private fun setupFilters() {
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedCategory = when (checkedIds.firstOrNull()) {
                R.id.chipUnsafe -> "UNSAFE"
                R.id.chipSafe -> "SAFE"
                R.id.chipPolice -> "POLICE"
                R.id.chipHospital -> "HOSPITAL"
                else -> "ALL"
            }
            renderMapOverlays()
        }
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    repository.safetyPinsFlow.collect { pins ->
                        allPins = pins
                        renderMapOverlays()
                    }
                }
                launch {
                    LiveShieldState.telemetry.collect {
                        renderMapOverlays()
                    }
                }
            }
        }
    }

    private fun renderMapOverlays() {
        if (_binding == null) return
        val map = binding.mapView
        map.overlays.clear()

        val state = LiveShieldState.telemetry.value
        val filtered = if (selectedCategory == "ALL") {
            allPins
        } else {
            allPins.filter { it.category == selectedCategory }
        }

        // Draw SOS/live route breadcrumbs polyline
        if (state.breadcrumbs.size >= 2) {
            val line = Polyline(map).apply {
                outlinePaint.color = Color.parseColor("#E63956")
                outlinePaint.strokeWidth = 9f
                setPoints(state.breadcrumbs.map { GeoPoint(it.latitude, it.longitude) })
            }
            map.overlays.add(line)
        }

        // Draw community safety pins
        for (pin in filtered) {
            val marker = Marker(map).apply {
                position = GeoPoint(pin.latitude, pin.longitude)
                title = "${pin.title} [${pin.category}]"
                snippet = "${pin.description}\nVerified reports: ${pin.reportsCount}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { m, _ ->
                    m.showInfoWindow()
                    true
                }
            }
            map.overlays.add(marker)
        }

        // Current user position marker
        val userMarker = Marker(map).apply {
            position = GeoPoint(state.latitude, state.longitude)
            title = "You (Live GPS)"
            snippet = "Battery: ${state.batteryPercent}% • ±${state.accuracyMeters.toInt()}m"
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }
        map.overlays.add(userMarker)

        binding.tvMapZoneStatus.text = "Community Radar • ${filtered.size} pins shown"
        binding.tvMapHelperCount.text = if (state.nearbyHelpersNotified > 0) {
            "${state.nearbyHelpersNotified} Shield helpers alerted nearby"
        } else {
            "4 verified Shield helpers within 1 km"
        }
        map.invalidate()
    }

    private fun showAddPinDialog() {
        val dialogBinding = DialogAddPinBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Report Community Safety Pin")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Drop Pin") { _, _ ->
                val title = dialogBinding.etPinTitle.text?.toString()?.trim().orEmpty()
                val desc = dialogBinding.etPinDesc.text?.toString()?.trim().orEmpty()
                val category = when (dialogBinding.rgPinCategory.checkedRadioButtonId) {
                    R.id.rbSafe -> "SAFE"
                    R.id.rbPolice -> "POLICE"
                    R.id.rbHospital -> "HOSPITAL"
                    R.id.rbPharmacy -> "PHARMACY"
                    else -> "UNSAFE"
                }
                if (title.isBlank()) {
                    Toast.makeText(requireContext(), "Please add a short title", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val center = binding.mapView.mapCenter
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.addSafetyPin(
                        SafetyPin(
                            title = title,
                            description = desc.ifBlank { "Community submitted report" },
                            category = category,
                            latitude = center.latitude,
                            longitude = center.longitude
                        )
                    )
                    Toast.makeText(requireContext(), "Safety pin added to live map!", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    override fun onResume() {
        super.onResume()
        _binding?.mapView?.onResume()
    }

    override fun onPause() {
        _binding?.mapView?.onPause()
        super.onPause()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
