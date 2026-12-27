package com.womenshield.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.womenshield.app.data.db.ShieldDatabase;
import com.womenshield.app.data.model.UserAccount;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.databinding.ActivityAuthBinding;
import com.womenshield.app.ui.main.MainActivity;

public class AuthActivity extends AppCompatActivity {
    private ActivityAuthBinding binding;
    private ShieldRepository repository;
    private ShieldPreferences prefs;
    private boolean isRegisterMode = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new ShieldRepository(this);
        prefs = new ShieldPreferences(this);

        isRegisterMode = !getIntent().getBooleanExtra("START_LOGIN", false);
        binding.tvToggleMode.setOnClickListener(v -> {
            isRegisterMode = !isRegisterMode;
            updateModeUi();
        });
        binding.btnAuthSubmit.setOnClickListener(v -> handleSubmit());
        binding.btnContinueGuest.setVisibility(View.GONE);

        updateModeUi();
    }

    private void updateModeUi() {
        if (isRegisterMode) {
            binding.tvAuthTitle.setText("Sign up");
            binding.tvAuthSubtitle.setText("Create your protected W-Shield profile");
            binding.tilUsername.setVisibility(View.VISIBLE);
            binding.tilPhone.setVisibility(View.VISIBLE);
            binding.tilConfirmPass.setVisibility(View.VISIBLE);
            binding.btnAuthSubmit.setText("REGISTER");
            binding.tvToggleMode.setText("Already registered? Tap to Login");
        } else {
            binding.tvAuthTitle.setText("Welcome back");
            binding.tvAuthSubtitle.setText("Login to continue real-time protection");
            binding.tilUsername.setVisibility(View.GONE);
            binding.tilPhone.setVisibility(View.GONE);
            binding.tilConfirmPass.setVisibility(View.GONE);
            binding.btnAuthSubmit.setText("LOGIN");
            binding.tvToggleMode.setText("New user? Create an account");
        }
    }

    private void handleSubmit() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String pass = binding.etPassword.getText() != null ? binding.etPassword.getText().toString() : "";

        if (email.isEmpty() || pass.length() < 4) {
            Toast.makeText(this, "Enter valid email and password (min 4 chars)", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isRegisterMode) {
            String rawUser = binding.etUsername.getText() != null ? binding.etUsername.getText().toString().trim() : "";
            String username = rawUser.isEmpty() ? email.split("@")[0] : rawUser;
            String phone = binding.etPhone.getText() != null ? binding.etPhone.getText().toString().trim() : "";
            String confirm = binding.etConfirmPass.getText() != null ? binding.etConfirmPass.getText().toString() : "";
            if (!pass.equals(confirm)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }
            ShieldDatabase.DB_EXECUTOR.execute(() -> {
                UserAccount user = repository.registerUserSync(username, email, phone, pass);
                runOnUiThread(() -> {
                    if (user != null) {
                        com.womenshield.app.core.LiveShieldState.resetForUserSwitch();
                        prefs.setCurrentUserId(user.id);
                        prefs.setUserName(user.username);
                        prefs.setUserEmail(user.email);
                        prefs.setLoggedIn(true);
                        Toast.makeText(this, "Welcome, " + user.username + "!", Toast.LENGTH_SHORT).show();
                        openDashboard();
                    } else {
                        Toast.makeText(this, "Email already registered", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        } else {
            ShieldDatabase.DB_EXECUTOR.execute(() -> {
                UserAccount user = repository.loginUserSync(email, pass);
                runOnUiThread(() -> {
                    if (user != null) {
                        com.womenshield.app.core.LiveShieldState.resetForUserSwitch();
                        prefs.setCurrentUserId(user.id);
                        prefs.setUserName(user.username);
                        prefs.setUserEmail(user.email);
                        prefs.setLoggedIn(true);
                        Toast.makeText(this, "Logged in as " + user.username, Toast.LENGTH_SHORT).show();
                        openDashboard();
                    } else {
                        Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }
    }

    private void openDashboard() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
