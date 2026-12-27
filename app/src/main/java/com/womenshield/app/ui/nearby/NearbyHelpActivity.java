package com.womenshield.app.ui.nearby;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.womenshield.app.R;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.db.ShieldDatabase;
import com.womenshield.app.data.model.SafetyPin;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.databinding.ActivityNearbyHelpBinding;
import com.womenshield.app.utils.GeoUtils;
import com.womenshield.app.utils.SosShareHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class NearbyHelpActivity extends AppCompatActivity {
    private ActivityNearbyHelpBinding binding;
    private List<SafetyPin> cachedPins = new ArrayList<>();

    private static class PinDist {
        final SafetyPin pin;
        final double km;
        PinDist(SafetyPin pin, double km) { this.pin = pin; this.km = km; }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNearbyHelpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ShieldRepository repository = new ShieldRepository(this);
        binding.btnNearbyBack.setOnClickListener(v -> finish());
        binding.btnNearbyPolice.setOnClickListener(v -> renderCategory("POLICE", "Nearby Police Stations"));
        binding.btnNearbyHospitals.setOnClickListener(v -> renderCategory("HOSPITAL", "Nearby Hospitals"));
        binding.btnNearbyPharmacies.setOnClickListener(v -> renderCategory("PHARMACY", "Nearby 24/7 Pharmacies"));

        ShieldDatabase.DB_EXECUTOR.execute(() -> {
            cachedPins = repository.getAllSafetyPinsSync();
            runOnUiThread(() -> renderCategory("POLICE", "Nearby Police Stations"));
        });
    }

    private void renderCategory(String category, String heading) {
        binding.nearbyListContainer.removeAllViews();
        LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();
        List<PinDist> sorted = new ArrayList<>();
        for (SafetyPin p : cachedPins) {
            if (category.equals(p.category)) {
                sorted.add(new PinDist(p, GeoUtils.distanceKm(st.latitude, st.longitude, p.latitude, p.longitude)));
            }
        }
        sorted.sort(Comparator.comparingDouble(a -> a.km));
        binding.tvNearbyHeader.setText(heading + " (" + sorted.size() + ") • Sorted by Haversine distance");

        float dp = getResources().getDisplayMetrics().density;
        for (PinDist pd : sorted) {
            SafetyPin pin = pd.pin;
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(16f * dp);
            card.setCardElevation(2f * dp);
            card.setCardBackgroundColor(Color.WHITE);
            card.setStrokeColor(Color.parseColor("#CFE8EE"));
            card.setStrokeWidth((int) dp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (10 * dp);
            card.setLayoutParams(lp);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int pad = (int) (14 * dp);
            row.setPadding(pad, pad, pad, pad);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(pin.title);
            tvTitle.setTextColor(Color.parseColor("#0D4F5C"));
            tvTitle.setTextSize(15f);
            tvTitle.setTypeface(null, Typeface.BOLD);

            TextView tvDist = new TextView(this);
            tvDist.setText(GeoUtils.formatDistance(pd.km) + " • Call: " + pin.phone);
            tvDist.setTextColor(Color.parseColor("#0D7E8C"));
            tvDist.setTextSize(12f);
            tvDist.setTypeface(null, Typeface.BOLD);

            TextView tvDesc = new TextView(this);
            tvDesc.setText(pin.description);
            tvDesc.setTextColor(Color.parseColor("#546E7A"));
            tvDesc.setTextSize(12f);

            ImageButton btnNav = new ImageButton(this);
            btnNav.setImageResource(R.drawable.ic_location);
            btnNav.setColorFilter(Color.parseColor("#0D7E8C"));
            btnNav.setBackground(null);
            btnNav.setOnClickListener(v -> {
                Uri uri = Uri.parse("geo:" + pin.latitude + "," + pin.longitude
                        + "?q=" + pin.latitude + "," + pin.longitude + "(" + Uri.encode(pin.title) + ")");
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            });

            ImageButton btnCall = new ImageButton(this);
            btnCall.setImageResource(R.drawable.ic_phone_call);
            btnCall.setColorFilter(Color.parseColor("#15803D"));
            btnCall.setBackground(null);
            btnCall.setOnClickListener(v -> SosShareHelper.dialEmergencyNumber(this, pin.phone));

            col.addView(tvTitle);
            col.addView(tvDist);
            col.addView(tvDesc);
            row.addView(col);
            row.addView(btnNav);
            row.addView(btnCall);
            card.addView(row);
            binding.nearbyListContainer.addView(card);
        }
    }
}
