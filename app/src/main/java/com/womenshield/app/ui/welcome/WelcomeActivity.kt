package com.womenshield.app.ui.welcome

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.databinding.ActivityWelcomeBinding
import com.womenshield.app.ui.auth.AuthActivity
import com.womenshield.app.ui.main.MainActivity

class WelcomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWelcomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = ShieldPreferences(this)

        // Subtle breathing animation on the hero shield
        ObjectAnimator.ofPropertyValuesHolder(
            binding.ivWelcomeHero,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.96f, 1.04f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.96f, 1.04f)
        ).apply {
            duration = 1900L
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            start()
        }

        binding.btnGetStarted.setOnClickListener {
            // Go to dashboard directly if already signed in, else open Sign Up / Login
            if (prefs.isLoggedIn) {
                startActivity(Intent(this, MainActivity::class.java))
            } else {
                startActivity(Intent(this, AuthActivity::class.java))
            }
            finish()
        }

        binding.btnQuickSkip.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}
