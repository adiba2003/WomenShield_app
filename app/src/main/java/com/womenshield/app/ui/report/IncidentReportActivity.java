package com.womenshield.app.ui.report;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.womenshield.app.R;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.model.IncidentReport;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.databinding.ActivityIncidentReportBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class IncidentReportActivity extends AppCompatActivity {
    private ActivityIncidentReportBinding binding;
    private ShieldRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityIncidentReportBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        repository = new ShieldRepository(this);

        binding.btnReportBack.setOnClickListener(v -> finish());
        LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();
        binding.tvReportLocation.setText(String.format(Locale.US,
                "Auto-tagged GPS: %.4f, %.4f", st.latitude, st.longitude));

        binding.btnSubmitReport.setOnClickListener(v -> submitReport());
        repository.observeIncidentReports().observe(this, list ->
                renderReports(list != null ? list : new ArrayList<>()));
    }

    private void submitReport() {
        String desc = binding.etIncidentDesc.getText() != null ? binding.etIncidentDesc.getText().toString().trim() : "";
        if (desc.isEmpty()) {
            Toast.makeText(this, "Please describe the incident", Toast.LENGTH_SHORT).show();
            return;
        }
        int catId = binding.rgIncidentCategory.getCheckedRadioButtonId();
        String category = "HARASSMENT";
        if (catId == R.id.rbLighting) category = "POOR_LIGHTING";
        else if (catId == R.id.rbStalking) category = "STALKING";
        else if (catId == R.id.rbTransport) category = "UNSAFE_TRANSPORT";

        int sevId = binding.cgSeverity.getCheckedChipId();
        String severity = "MEDIUM";
        if (sevId == R.id.chipLow) severity = "LOW";
        else if (sevId == R.id.chipHigh) severity = "HIGH";

        LiveShieldState.LiveTelemetry cur = LiveShieldState.getSnapshot();
        repository.submitIncidentReportAsync(new IncidentReport(
                repository.currentUserId(),
                category, severity, desc, binding.cbAnonymous.isChecked(),
                cur.latitude, cur.longitude, "", "SUBMITTED", System.currentTimeMillis()));
        binding.etIncidentDesc.setText("");
        Toast.makeText(this, "Report submitted & pinned on Safe Map!", Toast.LENGTH_LONG).show();
    }

    private void renderReports(List<IncidentReport> list) {
        binding.recentReportsContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        SimpleDateFormat fmt = new SimpleDateFormat("MMM dd, hh:mm a", Locale.US);

        if (list.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No incident reports submitted yet.");
            tv.setTextColor(Color.parseColor("#7A6E88"));
            tv.setTextSize(12f);
            binding.recentReportsContainer.addView(tv);
            return;
        }

        for (IncidentReport r : list) {
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(14f * dp);
            card.setCardBackgroundColor(Color.WHITE);
            card.setStrokeColor(Color.parseColor("#F1DAE5"));
            card.setStrokeWidth((int) dp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (10 * dp);
            card.setLayoutParams(lp);

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding((int) (14 * dp), (int) (12 * dp), (int) (14 * dp), (int) (12 * dp));

            TextView tv1 = new TextView(this);
            tv1.setText(r.category.replace('_', ' ') + " • " + r.severity
                    + (r.isAnonymous ? " (Anonymous)" : ""));
            tv1.setTextColor(Color.parseColor("#BE123C"));
            tv1.setTextSize(13f);
            tv1.setTypeface(null, Typeface.BOLD);

            TextView tv2 = new TextView(this);
            tv2.setText(r.description);
            tv2.setTextColor(Color.parseColor("#3E344A"));
            tv2.setTextSize(13f);

            TextView tv3 = new TextView(this);
            tv3.setText(fmt.format(new Date(r.timestamp)) + " • Status: " + r.status);
            tv3.setTextColor(Color.parseColor("#7A6E88"));
            tv3.setTextSize(11f);

            inner.addView(tv1);
            inner.addView(tv2);
            inner.addView(tv3);
            card.addView(inner);
            binding.recentReportsContainer.addView(card);
        }
    }
}
