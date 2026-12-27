package com.womenshield.app.ui.laws;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.womenshield.app.databinding.ActivityWomenLawsBinding;
import com.womenshield.app.utils.SosShareHelper;

public class WomenLawsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityWomenLawsBinding binding = ActivityWomenLawsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnLawsBack.setOnClickListener(v -> finish());
        binding.btnCallLegalAid.setOnClickListener(v -> SosShareHelper.dialEmergencyNumber(this, "16430"));

        String[][] laws = {
                {"1. Dowry Prohibition Act (1980)", "Makes giving or taking dowry (money, property, or gifts demanded during marriage) a punishable offense to protect women from dowry-related harassment and violence."},
                {"2. Prevention of Women and Children Repression Act (2000)", "A special law designed to punish crimes like sexual harassment, assault, abduction, acid violence, and trafficking of women and children, with strict penalties and speedy tribunals."},
                {"3. Maternity Benefit Act (1939)", "Provides working women with paid maternity leave and protects their employment, wages, and job security during the period of maternity."},
                {"4. Child Marriage Restraint Act (2017)", "Prohibits marriage of boys under 21 and girls under 18, protecting education, health, and bodily autonomy with fines and imprisonment for offenders."},
                {"5. Domestic Violence Act (2010)", "Safeguards women from physical, psychological, sexual, or economic abuse inside the family with protection orders, safe shelter, and maintenance rights."},
                {"6. Digital & Cyber Harassment Protection (2023)", "Protects women against online blackmail, non-consensual image sharing, impersonation, and cyberstalking. Preserve screenshots and call 999."}
        };

        float dp = getResources().getDisplayMetrics().density;
        for (String[] law : laws) {
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(18f * dp);
            card.setCardElevation(2f * dp);
            card.setCardBackgroundColor(Color.WHITE);
            card.setStrokeColor(Color.parseColor("#E6D9F2"));
            card.setStrokeWidth((int) dp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (12 * dp);
            card.setLayoutParams(lp);

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            int p = (int) (16 * dp);
            inner.setPadding(p, p, p, p);

            TextView tvTitle = new TextView(this);
            tvTitle.setText(law[0]);
            tvTitle.setTextColor(Color.parseColor("#4A1D6E"));
            tvTitle.setTextSize(15f);
            tvTitle.setTypeface(null, Typeface.BOLD);

            TextView tvBody = new TextView(this);
            tvBody.setText(law[1]);
            tvBody.setTextColor(Color.parseColor("#4A4458"));
            tvBody.setTextSize(13f);
            tvBody.setLineSpacing(6f, 1f);
            tvBody.setPadding(0, (int) (6 * dp), 0, 0);

            inner.addView(tvTitle);
            inner.addView(tvBody);
            card.addView(inner);
            binding.lawsContainer.addView(card);
        }
    }
}
