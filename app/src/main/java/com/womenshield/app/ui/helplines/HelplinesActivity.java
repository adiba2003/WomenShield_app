package com.womenshield.app.ui.helplines;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.womenshield.app.R;
import com.womenshield.app.databinding.ActivityHelplinesBinding;
import com.womenshield.app.utils.SosShareHelper;

public class HelplinesActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityHelplinesBinding binding = ActivityHelplinesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnHelplinesBack.setOnClickListener(v -> finish());

        String[][] lines = {
                {"Women In Distress", "109", "24/7 National Helpline for Violence Against Women"},
                {"Domestic Abuse", "10921", "One-Stop Crisis Center & Family Support"},
                {"Police", "999", "National Emergency Service • Rapid Police Response"},
                {"Student / Child Helpline", "1098", "Child & Student Protection Support Desk"},
                {"Ambulance", "199", "Emergency Medical & Hospital Dispatch (or 999)"},
                {"National Legal Aid", "16430", "Free Government Legal Advice & Representation"}
        };

        float dp = getResources().getDisplayMetrics().density;
        for (String[] item : lines) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_helpline_pill);
            int p = (int) (18 * dp);
            row.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (14 * dp);
            row.setLayoutParams(lp);
            row.setClickable(true);
            row.setFocusable(true);
            final String num = item[1];
            row.setOnClickListener(v -> SosShareHelper.dialEmergencyNumber(this, num));

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(item[0]);
            tvTitle.setTextColor(Color.parseColor("#115E42"));
            tvTitle.setTextSize(17f);
            tvTitle.setTypeface(null, Typeface.BOLD);

            TextView tvSub = new TextView(this);
            tvSub.setText(item[2]);
            tvSub.setTextColor(Color.parseColor("#3E7B64"));
            tvSub.setTextSize(12f);

            TextView tvNum = new TextView(this);
            tvNum.setText(item[1]);
            tvNum.setTextColor(Color.parseColor("#0D7E8C"));
            tvNum.setTextSize(18f);
            tvNum.setTypeface(null, Typeface.BOLD);
            tvNum.setPadding(0, 0, (int) (10 * dp), 0);

            ImageView iv = new ImageView(this);
            iv.setImageResource(R.drawable.ic_phone_call);
            iv.setColorFilter(Color.parseColor("#0F766E"));
            iv.setLayoutParams(new LinearLayout.LayoutParams((int) (24 * dp), (int) (24 * dp)));

            col.addView(tvTitle);
            col.addView(tvSub);
            row.addView(col);
            row.addView(tvNum);
            row.addView(iv);
            binding.helplinesContainer.addView(row);
        }
    }
}
