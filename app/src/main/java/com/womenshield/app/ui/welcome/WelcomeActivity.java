package com.womenshield.app.ui.welcome;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.databinding.ActivityWelcomeBinding;
import com.womenshield.app.ui.auth.AuthActivity;
import com.womenshield.app.ui.main.MainActivity;

public class WelcomeActivity extends AppCompatActivity {
    private ActivityWelcomeBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWelcomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ShieldPreferences prefs = new ShieldPreferences(this);

        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(
                binding.ivWelcomeHero,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.96f, 1.04f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.96f, 1.04f)
        );
        anim.setDuration(1900L);
        anim.setRepeatCount(ObjectAnimator.INFINITE);
        anim.setRepeatMode(ObjectAnimator.REVERSE);
        anim.start();

        binding.btnGetStarted.setOnClickListener(v -> {
            if (prefs.isLoggedIn()) {
                startActivity(new Intent(this, MainActivity.class));
            } else {
                startActivity(new Intent(this, AuthActivity.class));
            }
            finish();
        });

        binding.btnQuickSkip.setText("Already have an account? Login →");
        binding.btnQuickSkip.setOnClickListener(v -> {
            startActivity(new Intent(this, AuthActivity.class).putExtra("START_LOGIN", true));
            finish();
        });
    }
}
