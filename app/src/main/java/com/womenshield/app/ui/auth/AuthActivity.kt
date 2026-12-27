package com.womenshield.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.databinding.ActivityAuthBinding
import com.womenshield.app.ui.main.MainActivity
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private lateinit var repository: ShieldRepository
    private lateinit var prefs: ShieldPreferences
    private var isRegisterMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = ShieldRepository(this)
        prefs = ShieldPreferences(this)

        binding.tvToggleMode.setOnClickListener {
            isRegisterMode = !isRegisterMode
            updateModeUi()
        }

        binding.btnAuthSubmit.setOnClickListener { handleSubmit() }

        binding.btnContinueGuest.setOnClickListener {
            prefs.userName = "Guest User"
            openDashboard()
        }

        updateModeUi()
    }

    private fun updateModeUi() {
        if (isRegisterMode) {
            binding.tvAuthTitle.text = "Sign up"
            binding.tvAuthSubtitle.text = "Create your protected W-Shield profile"
            binding.tilUsername.visibility = View.VISIBLE
            binding.tilPhone.visibility = View.VISIBLE
            binding.tilConfirmPass.visibility = View.VISIBLE
            binding.btnAuthSubmit.text = "REGISTER"
            binding.tvToggleMode.text = "Already registered? Tap to Login"
        } else {
            binding.tvAuthTitle.text = "Welcome back"
            binding.tvAuthSubtitle.text = "Login to continue real-time protection"
            binding.tilUsername.visibility = View.GONE
            binding.tilPhone.visibility = View.GONE
            binding.tilConfirmPass.visibility = View.GONE
            binding.btnAuthSubmit.text = "LOGIN"
            binding.tvToggleMode.text = "New user? Create an account"
        }
    }

    private fun handleSubmit() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val pass = binding.etPassword.text?.toString().orEmpty()

        if (email.isBlank() || pass.length < 4) {
            Toast.makeText(this, "Enter valid email and password (min 4 chars)", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            if (isRegisterMode) {
                val username = binding.etUsername.text?.toString()?.trim().orEmpty().ifBlank { email.substringBefore("@") }
                val phone = binding.etPhone.text?.toString()?.trim().orEmpty()
                val confirm = binding.etConfirmPass.text?.toString().orEmpty()
                if (pass != confirm) {
                    Toast.makeText(this@AuthActivity, "Passwords do not match", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val res = repository.registerUser(username, email, phone, pass)
                res.onSuccess { user ->
                    prefs.userName = user.username
                    prefs.userEmail = user.email
                    prefs.isLoggedIn = true
                    Toast.makeText(this@AuthActivity, "Welcome, ${user.username}!", Toast.LENGTH_SHORT).show()
                    openDashboard()
                }.onFailure { err ->
                    Toast.makeText(this@AuthActivity, err.message ?: "Registration failed", Toast.LENGTH_SHORT).show()
                }
            } else {
                val user = repository.loginUser(email, pass)
                if (user != null) {
                    prefs.userName = user.username
                    prefs.userEmail = user.email
                    prefs.isLoggedIn = true
                    Toast.makeText(this@AuthActivity, "Logged in as ${user.username}", Toast.LENGTH_SHORT).show()
                    openDashboard()
                } else {
                    Toast.makeText(this@AuthActivity, "Invalid credentials", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openDashboard() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
