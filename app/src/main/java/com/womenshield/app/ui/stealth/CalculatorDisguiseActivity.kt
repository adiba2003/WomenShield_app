package com.womenshield.app.ui.stealth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.databinding.ActivityCalculatorDisguiseBinding
import com.womenshield.app.service.ShieldForegroundService
import com.womenshield.app.ui.main.MainActivity
import java.text.DecimalFormat

/**
 * Fully functional Calculator camouflage screen.
 * - Entering secret unlock code (default 911) and pressing '=' unlocks WomenShield.
 * - Long-pressing '=' silently triggers SOS without revealing anything on screen.
 */
class CalculatorDisguiseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalculatorDisguiseBinding
    private lateinit var prefs: ShieldPreferences

    private var currentInput = StringBuilder("0")
    private var firstOperand: Double? = null
    private var pendingOp: String? = null
    private var clearOnNextDigit = false
    private val fmt = DecimalFormat("#.######")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalculatorDisguiseBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = ShieldPreferences(this)

        val digitButtons = mapOf(
            binding.btn0 to "0", binding.btn1 to "1", binding.btn2 to "2",
            binding.btn3 to "3", binding.btn4 to "4", binding.btn5 to "5",
            binding.btn6 to "6", binding.btn7 to "7", binding.btn8 to "8",
            binding.btn9 to "9"
        )
        digitButtons.forEach { (btn, d) -> btn.setOnClickListener { appendDigit(d) } }

        binding.btnDot.setOnClickListener { appendDot() }
        binding.btnC.setOnClickListener { clearAll() }
        binding.btnBack.setOnClickListener { backspace() }
        binding.btnPercent.setOnClickListener { applyPercent() }

        binding.btnAdd.setOnClickListener { selectOp("+") }
        binding.btnSub.setOnClickListener { selectOp("-") }
        binding.btnMul.setOnClickListener { selectOp("×") }
        binding.btnDiv.setOnClickListener { selectOp("÷") }

        binding.btnEq.setOnClickListener { onEqualsPressed() }
        binding.btnEq.setOnLongClickListener {
            // Silent panic trigger disguised as normal haptic tap
            ShieldForegroundService.triggerSos(this, "STEALTH_CALC")
            true
        }
    }

    private fun appendDigit(d: String) {
        if (clearOnNextDigit || currentInput.toString() == "0") {
            currentInput = StringBuilder(d)
            clearOnNextDigit = false
        } else {
            currentInput.append(d)
        }
        binding.tvCalcResult.text = currentInput.toString()
    }

    private fun appendDot() {
        if (clearOnNextDigit) {
            currentInput = StringBuilder("0.")
            clearOnNextDigit = false
        } else if (!currentInput.contains(".")) {
            currentInput.append(".")
        }
        binding.tvCalcResult.text = currentInput.toString()
    }

    private fun clearAll() {
        currentInput = StringBuilder("0")
        firstOperand = null
        pendingOp = null
        clearOnNextDigit = false
        binding.tvCalcExpression.text = ""
        binding.tvCalcResult.text = "0"
    }

    private fun backspace() {
        if (currentInput.length > 1) {
            currentInput.deleteCharAt(currentInput.length - 1)
        } else {
            currentInput = StringBuilder("0")
        }
        binding.tvCalcResult.text = currentInput.toString()
    }

    private fun applyPercent() {
        val v = currentInput.toString().toDoubleOrNull() ?: return
        currentInput = StringBuilder(fmt.format(v / 100.0))
        binding.tvCalcResult.text = currentInput.toString()
    }

    private fun selectOp(op: String) {
        firstOperand = currentInput.toString().toDoubleOrNull()
        pendingOp = op
        clearOnNextDigit = true
        binding.tvCalcExpression.text = "${fmt.format(firstOperand ?: 0.0)} $op"
    }

    private fun onEqualsPressed() {
        val typed = currentInput.toString()
        // Secret unlock check
        if (pendingOp == null && typed == prefs.calculatorUnlockCode) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        val a = firstOperand
        val b = typed.toDoubleOrNull()
        val op = pendingOp
        if (a != null && b != null && op != null) {
            val res = when (op) {
                "+" -> a + b
                "-" -> a - b
                "×" -> a * b
                "÷" -> if (b != 0.0) a / b else Double.NaN
                else -> b
            }
            binding.tvCalcExpression.text = "${fmt.format(a)} $op ${fmt.format(b)} ="
            if (res.isNaN()) {
                binding.tvCalcResult.text = "Error"
                Toast.makeText(this, "Cannot divide by zero", Toast.LENGTH_SHORT).show()
            } else {
                currentInput = StringBuilder(fmt.format(res))
                binding.tvCalcResult.text = currentInput.toString()
            }
            firstOperand = null
            pendingOp = null
            clearOnNextDigit = true
        }
    }
}
