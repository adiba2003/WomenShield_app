package com.womenshield.app.ui.map;

import android.graphics.Color;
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
import com.womenshield.app.data.model.GeoBreadcrumb;
import com.womenshield.app.data.model.SafetyPin;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.databinding.DialogAddPinBinding;
import com.womenshield.app.databinding.FragmentSafeMapBinding;

import org.osmdroid.api.IGeoPoint;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;

public class SafeMapFragment extends Fragment {
    private FragmentSafeMapBinding binding;
    private ShieldRepository repository;
    private List<SafetyPin> allPins = new ArrayList<>();
    private String selectedCategory = "ALL";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSafeMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ShieldRepository(requireContext());

        LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();
        binding.mapView.setTileSource(TileSourceFactory.MAPNIK);
        binding.mapView.setMultiTouchControls(true);
        binding.mapView.getController().setZoom(15.2);
        binding.mapView.getController().setCenter(new GeoPoint(st.latitude, st.longitude));

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int first = checkedIds.isEmpty() ? R.id.chipAll : checkedIds.get(0);
            if (first == R.id.chipUnsafe) selectedCategory = "UNSAFE";
            else if (first == R.id.chipSafe) selectedCategory = "SAFE";
            else if (first == R.id.chipPolice) selectedCategory = "POLICE";
            else if (first == R.id.chipHospital) selectedCategory = "HOSPITAL";
            else selectedCategory = "ALL";
            renderMapOverlays();
        });

        binding.fabAddPin.setOnClickListener(v -> showAddPinDialog());

        repository.observeSafetyPins().observe(getViewLifecycleOwner(), pins -> {
            allPins = pins != null ? pins : new ArrayList<>();
            renderMapOverlays();
        });
        LiveShieldState.observe().observe(getViewLifecycleOwner(), telemetry -> renderMapOverlays());
    }

    private void renderMapOverlays() {
        if (binding == null) return;
        binding.mapView.getOverlays().clear();
        LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();

        List<SafetyPin> filtered = new ArrayList<>();
        for (SafetyPin p : allPins) {
            if ("ALL".equals(selectedCategory) || selectedCategory.equals(p.category)) {
                filtered.add(p);
            }
        }

        if (st.breadcrumbs.size() >= 2) {
            Polyline line = new Polyline(binding.mapView);
            line.getOutlinePaint().setColor(Color.parseColor("#E63956"));
            line.getOutlinePaint().setStrokeWidth(9f);
            List<GeoPoint> pts = new ArrayList<>();
            for (GeoBreadcrumb c : st.breadcrumbs) {
                pts.add(new GeoPoint(c.latitude, c.longitude));
            }
            line.setPoints(pts);
            binding.mapView.getOverlays().add(line);
        }

        for (SafetyPin pin : filtered) {
            Marker m = new Marker(binding.mapView);
            m.setPosition(new GeoPoint(pin.latitude, pin.longitude));
            m.setTitle(pin.title + " [" + pin.category + "]");
            m.setSnippet(pin.description + "\nReports: " + pin.reportsCount);
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            m.setOnMarkerClickListener((marker, mapView) -> {
                marker.showInfoWindow();
                return true;
            });
            binding.mapView.getOverlays().add(m);
        }

        Marker userMarker = new Marker(binding.mapView);
        userMarker.setPosition(new GeoPoint(st.latitude, st.longitude));
        userMarker.setTitle("You (Live GPS)");
        userMarker.setSnippet("Battery: " + st.batteryPercent + "% • ±" + (int) st.accuracyMeters + "m");
        userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        binding.mapView.getOverlays().add(userMarker);

        binding.tvMapZoneStatus.setText("Community Radar • " + filtered.size() + " pins shown");
        binding.tvMapHelperCount.setText(st.nearbyHelpersNotified > 0
                ? st.nearbyHelpersNotified + " Shield helpers alerted nearby"
                : "Real-time community radar active • GPS ±" + (int) st.accuracyMeters + "m");
        binding.mapView.invalidate();
    }

    private void showAddPinDialog() {
        DialogAddPinBinding db = DialogAddPinBinding.inflate(getLayoutInflater());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Report Community Safety Pin")
                .setView(db.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Drop Pin", (d, w) -> {
                    String title = db.etPinTitle.getText() != null ? db.etPinTitle.getText().toString().trim() : "";
                    String desc = db.etPinDesc.getText() != null ? db.etPinDesc.getText().toString().trim() : "";
                    if (title.isEmpty()) {
                        Toast.makeText(requireContext(), "Please add a short title", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int checked = db.rgPinCategory.getCheckedRadioButtonId();
                    String cat = "UNSAFE";
                    if (checked == R.id.rbSafe) cat = "SAFE";
                    else if (checked == R.id.rbPolice) cat = "POLICE";
                    else if (checked == R.id.rbHospital) cat = "HOSPITAL";
                    else if (checked == R.id.rbPharmacy) cat = "PHARMACY";

                    IGeoPoint center = binding.mapView.getMapCenter();
                    repository.addSafetyPinAsync(new SafetyPin(
                            title,
                            desc.isEmpty() ? "Community submitted report" : desc,
                            cat, center.getLatitude(), center.getLongitude(),
                            "999", 1, System.currentTimeMillis()));
                    Toast.makeText(requireContext(), "Safety pin added!", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override public void onResume() { super.onResume(); if (binding != null) binding.mapView.onResume(); }
    @Override public void onPause() { if (binding != null) binding.mapView.onPause(); super.onPause(); }
    @Override public void onDestroyView() { binding = null; super.onDestroyView(); }
}
