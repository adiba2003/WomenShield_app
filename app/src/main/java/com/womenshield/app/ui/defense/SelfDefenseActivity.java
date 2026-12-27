package com.womenshield.app.ui.defense;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.womenshield.app.databinding.ActivitySelfDefenseBinding;

public class SelfDefenseActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySelfDefenseBinding binding = ActivitySelfDefenseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnDefenseBack.setOnClickListener(v -> finish());
        binding.btnWatchDefenseVideos.setOnClickListener(v -> startActivity(new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=women+self+defense+basic+techniques"))));

        String[][] moves = {
                {"ESCAPE", "1. Wrist Grab Release", "Rotate your wrist sharply toward the attacker's THUMB (weakest point of the grip) while pulling your elbow back. Create distance and shout loudly."},
                {"DEFEND", "2. Palm Heel Strike to Chin / Nose", "Keep fingers bent back, strike upward with the hard base of your palm toward the chin or nose. Run immediately toward a lit crowded area."},
                {"ESCAPE", "3. Bear Hug Escape (From Behind)", "Drop your weight low, widen your stance, drive your hips sideways, strike backward with your elbow, or stomp on the attacker's instep."},
                {"COUNTER", "4. Strong Knee Strike", "When grabbed closely from the front, stabilize on the attacker's shoulders and drive your knee straight upward, then push off and flee."},
                {"DEFEND", "5. Hair Grab Counter", "Clamp both hands over the attacker's hand against your head so it stops pulling. Pivot quickly toward them to break leverage and escape."},
                {"PREVENT", "6. Situational Awareness & Voice", "Trust your instincts, avoid unlit shortcuts (check Safe Map!), yell firm commands like 'BACK OFF!' or trigger WomenShield Loud Siren."}
        };

        float dp = getResources().getDisplayMetrics().density;
        for (String[] m : moves) {
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(18f * dp);
            card.setCardElevation(2f * dp);
            card.setCardBackgroundColor(Color.WHITE);
            card.setStrokeColor(Color.parseColor("#F5D5E2"));
            card.setStrokeWidth((int) dp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (12 * dp);
            card.setLayoutParams(lp);

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            int p = (int) (16 * dp);
            inner.setPadding(p, p, p, p);

            TextView tvTag = new TextView(this);
            tvTag.setText(m[0]);
            tvTag.setTextColor(Color.parseColor("#E6396E"));
            tvTag.setTextSize(10f);
            tvTag.setTypeface(null, Typeface.BOLD);

            TextView tvTitle = new TextView(this);
            tvTitle.setText(m[1]);
            tvTitle.setTextColor(Color.parseColor("#2E1942"));
            tvTitle.setTextSize(15f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setPadding(0, (int) (2 * dp), 0, (int) (4 * dp));

            TextView tvSteps = new TextView(this);
            tvSteps.setText(m[2]);
            tvSteps.setTextColor(Color.parseColor("#4F4359"));
            tvSteps.setTextSize(13f);
            tvSteps.setLineSpacing(5f, 1f);

            inner.addView(tvTag);
            inner.addView(tvTitle);
            inner.addView(tvSteps);
            card.addView(inner);
            binding.defenseContainer.addView(card);
        }
    }
}
