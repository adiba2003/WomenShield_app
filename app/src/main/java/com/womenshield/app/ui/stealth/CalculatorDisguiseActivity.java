package com.womenshield.app.ui.stealth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.databinding.ActivityCalculatorDisguiseBinding;
import com.womenshield.app.service.ShieldForegroundService;
import com.womenshield.app.ui.main.MainActivity;

import java.text.DecimalFormat;

public class CalculatorDisguiseActivity extends AppCompatActivity {
    private ActivityCalculatorDisguiseBinding binding;
    private ShieldPreferences prefs;
    private StringBuilder currentInput = new StringBuilder("0");
    private Double firstOperand = null;
    private String pendingOp = null;
    private boolean clearOnNextDigit = false;
    private final DecimalFormat fmt = new DecimalFormat("#.######");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCalculatorDisguiseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        prefs = new ShieldPreferences(this);

        View[] digits = {
                binding.btn0, binding.btn1, binding.btn2, binding.btn3, binding.btn4,
                binding.btn5, binding.btn6, binding.btn7, binding.btn8, binding.btn9
        };
        for (int i = 0; i < digits.length; i++) {
            final String d = String.valueOf(i);
            digits[i].setOnClickListener(v -> appendDigit(d));
        }

        binding.btnDot.setOnClickListener(v -> appendDot());
        binding.btnC.setOnClickListener(v -> clearAll());
        binding.btnBack.setOnClickListener(v -> backspace());
        binding.btnPercent.setOnClickListener(v -> applyPercent());
        binding.btnAdd.setOnClickListener(v -> selectOp("+"));
        binding.btnSub.setOnClickListener(v -> selectOp("-"));
        binding.btnMul.setOnClickListener(v -> selectOp("×"));
        binding.btnDiv.setOnClickListener(v -> selectOp("÷"));
        binding.btnEq.setOnClickListener(v -> onEqualsPressed());
        binding.btnEq.setOnLongClickListener(v -> {
            ShieldForegroundService.triggerSos(this, "STEALTH_CALC");
            return true;
        });
    }

    private void appendDigit(String d) {
        if (clearOnNextDigit || "0".contentEquals(currentInput)) {
            currentInput = new StringBuilder(d);
            clearOnNextDigit = false;
        } else {
            currentInput.append(d);
        }
        binding.tvCalcResult.setText(currentInput.toString());
    }

    private void appendDot() {
        if (clearOnNextDigit) {
            currentInput = new StringBuilder("0.");
            clearOnNextDigit = false;
        } else if (currentInput.indexOf(".") == -1) {
            currentInput.append(".");
        }
        binding.tvCalcResult.setText(currentInput.toString());
    }

    private void clearAll() {
        currentInput = new StringBuilder("0");
        firstOperand = null;
        pendingOp = null;
        clearOnNextDigit = false;
        binding.tvCalcExpression.setText("");
        binding.tvCalcResult.setText("0");
    }

    private void backspace() {
        if (currentInput.length() > 1) currentInput.deleteCharAt(currentInput.length() - 1);
        else currentInput = new StringBuilder("0");
        binding.tvCalcResult.setText(currentInput.toString());
    }

    private void applyPercent() {
        try {
            double v = Double.parseDouble(currentInput.toString());
            currentInput = new StringBuilder(fmt.format(v / 100.0));
            binding.tvCalcResult.setText(currentInput.toString());
        } catch (Exception ignored) {}
    }

    private void selectOp(String op) {
        try { firstOperand = Double.parseDouble(currentInput.toString()); } catch (Exception e) { firstOperand = 0.0; }
        pendingOp = op;
        clearOnNextDigit = true;
        binding.tvCalcExpression.setText(fmt.format(firstOperand) + " " + op);
    }

    private void onEqualsPressed() {
        String typed = currentInput.toString();
        if (pendingOp == null && typed.equals(prefs.getCalculatorUnlockCode())) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        if (firstOperand != null && pendingOp != null) {
            try {
                double a = firstOperand;
                double b = Double.parseDouble(typed);
                double res = b;
                if ("+".equals(pendingOp)) res = a + b;
                else if ("-".equals(pendingOp)) res = a - b;
                else if ("×".equals(pendingOp)) res = a * b;
                else if ("÷".equals(pendingOp)) res = (b != 0.0) ? a / b : Double.NaN;

                binding.tvCalcExpression.setText(fmt.format(a) + " " + pendingOp + " " + fmt.format(b) + " =");
                if (Double.isNaN(res)) {
                    binding.tvCalcResult.setText("Error");
                    Toast.makeText(this, "Cannot divide by zero", Toast.LENGTH_SHORT).show();
                } else {
                    currentInput = new StringBuilder(fmt.format(res));
                    binding.tvCalcResult.setText(currentInput.toString());
                }
            } catch (Exception ignored) {}
            firstOperand = null;
            pendingOp = null;
            clearOnNextDigit = true;
        }
    }
}
