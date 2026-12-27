package com.womenshield.app.ui.tracker;

import android.graphics.Color;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.womenshield.app.R;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.model.GeoBreadcrumb;
import com.womenshield.app.databinding.ActivityGuardianTrackerBinding;

import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GuardianLiveTrackerActivity extends AppCompatActivity {
    private ActivityGuardianTrackerBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGuardianTrackerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnTrackerBack.setOnClickListener(v -> finish());
        binding.trackerMap.setTileSource(TileSourceFactory.MAPNIK);
        binding.trackerMap.setMultiTouchControls(true);
        binding.trackerMap.getController().setZoom(16.0);
        LiveShieldState.LiveTelemetry initial = LiveShieldState.getSnapshot();
        binding.trackerMap.getController().setCenter(new GeoPoint(initial.latitude, initial.longitude));

        LiveShieldState.observe().observe(this, st -> {
            binding.trackerMap.getOverlays().clear();
            if (st.breadcrumbs.size() >= 2) {
                Polyline poly = new Polyline(binding.trackerMap);
                poly.getOutlinePaint().setColor(Color.parseColor("#E63956"));
                poly.getOutlinePaint().setStrokeWidth(10f);
                List<GeoPoint> pts = new ArrayList<>();
                for (GeoBreadcrumb b : st.breadcrumbs) pts.add(new GeoPoint(b.latitude, b.longitude));
                poly.setPoints(pts);
                binding.trackerMap.getOverlays().add(poly);
            }

            GeoPoint pt = new GeoPoint(st.latitude, st.longitude);
            Marker marker = new Marker(binding.trackerMap);
            marker.setPosition(pt);
            marker.setTitle("Protected User");
            marker.setSnippet("Battery " + st.batteryPercent + "% • "
                    + String.format(Locale.US, "%.1f", st.speedKmh) + " km/h");
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            binding.trackerMap.getOverlays().add(marker);
            binding.trackerMap.getController().animateTo(pt);
            binding.trackerMap.invalidate();

            if (st.mode == LiveShieldState.ShieldMode.DURESS_SILENT) {
                binding.tvTrackerMode.setText("MODE: CRITICAL DURESS (FAKE CANCELLED ON USER PHONE!)");
                binding.tvTrackerMode.setTextColor(ContextCompat.getColor(this, R.color.ws_danger_red));
                binding.tvTrackerDuressNotice.setText("⚠ DO NOT call user back loudly — covert emergency!");
            } else if (st.mode == LiveShieldState.ShieldMode.SOS_ACTIVE) {
                binding.tvTrackerMode.setText("MODE: ACTIVE SOS BROADCAST");
                binding.tvTrackerMode.setTextColor(ContextCompat.getColor(this, R.color.ws_coral));
                binding.tvTrackerDuressNotice.setText("Streaming live route & 20s SHA-256 audio evidence");
            } else {
                binding.tvTrackerMode.setText("MODE: STANDBY MONITOR");
                binding.tvTrackerMode.setTextColor(ContextCompat.getColor(this, R.color.ws_safe_teal));
                binding.tvTrackerDuressNotice.setText("No active alert. Ready for instant real-time stream.");
            }

            binding.tvTrackerCoords.setText(String.format(Locale.US,
                    "Coords: %.6f, %.6f (±%.0fm)", st.latitude, st.longitude, st.accuracyMeters));
            binding.tvTrackerTelemetry.setText(String.format(Locale.US,
                    "Speed: %.1f km/h • Battery: %d%% • Breadcrumbs: %d • Audio: %d",
                    st.speedKmh, st.batteryPercent, st.breadcrumbs.size(), st.audioChunksRecorded));
        });
    }

    @Override protected void onResume() { super.onResume(); binding.trackerMap.onResume(); }
    @Override protected void onPause() { binding.trackerMap.onPause(); super.onPause(); }
}
