package com.womenshield.app.ui.report

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.card.MaterialCardView
import com.womenshield.app.R
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.data.model.IncidentReport
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.databinding.ActivityIncidentReportBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IncidentReportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIncidentReportBinding
    private lateinit var repository: ShieldRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityIncidentReportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repository = ShieldRepository(this)

        binding.btnReportBack.setOnClickListener { finish() }

        val st = LiveShieldState.telemetry.value
        binding.tvReportLocation.text = String.format(
            Locale.US,
            "Auto-tagged GPS: %.4f, %.4f",
            st.latitude,
            st.longitude
        )

        binding.btnSubmitReport.setOnClickListener { submitReport() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.incidentReportsFlow.collect { list ->
                    renderReports(list)
                }
            }
        }
    }

    private fun submitReport() {
        val desc = binding.etIncidentDesc.text?.toString()?.trim().orEmpty()
        if (desc.isBlank()) {
            Toast.makeText(this, "Please describe the incident", Toast.LENGTH_SHORT).show()
            return
        }
        val category = when (binding.rgIncidentCategory.checkedRadioButtonId) {
            R.id.rbLighting -> "POOR_LIGHTING"
            R.id.rbStalking -> "STALKING"
            R.id.rbTransport -> "UNSAFE_TRANSPORT"
            else -> "HARASSMENT"
        }
        val severity = when (binding.cgSeverity.checkedChipId) {
            R.id.chipLow -> "LOW"
            R.id.chipHigh -> "HIGH"
            else -> "MEDIUM"
        }
        val cur = LiveShieldState.telemetry.value
        lifecycleScope.launch {
            repository.submitIncidentReport(
                IncidentReport(
                    category = category,
                    severity = severity,
                    description = desc,
                    isAnonymous = binding.cbAnonymous.isChecked,
                    latitude = cur.latitude,
                    longitude = cur.longitude
                )
            )
            binding.etIncidentDesc.setText("")
            Toast.makeText(
                this@IncidentReportActivity,
                "Report submitted & pinned on Safe Map!",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun renderReports(list: List<IncidentReport>) {
        binding.recentReportsContainer.removeAllViews()
        val dp = resources.displayMetrics.density
        val fmt = SimpleDateFormat("MMM dd, hh:mm a", Locale.US)

        if (list.isEmpty()) {
            binding.recentReportsContainer.addView(TextView(this).apply {
                text = "No incident reports submitted yet."
                setTextColor(Color.parseColor("#7A6E88"))
                textSize = 12f
            })
            return
        }

        for (r in list) {
            val card = MaterialCardView(this).apply {
                radius = 14f * dp
                setCardBackgroundColor(Color.WHITE)
                strokeColor = Color.parseColor("#F1DAE5")
                strokeWidth = (1f * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (10 * dp).toInt() }
            }
            val inner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((14 * dp).toInt(), (12 * dp).toInt(), (14 * dp).toInt(), (12 * dp).toInt())
            }
            inner.addView(TextView(this).apply {
                text = "${r.category.replace('_', ' ')} • ${r.severity}${if (r.isAnonymous) " (Anonymous)" else ""}"
                setTextColor(Color.parseColor("#BE123C"))
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
            })
            inner.addView(TextView(this).apply {
                text = r.description
                setTextColor(Color.parseColor("#3E344A"))
                textSize = 13f
                setPadding(0, (3 * dp).toInt(), 0, (2 * dp).toInt())
            })
            inner.addView(TextView(this).apply {
                text = "${fmt.format(Date(r.timestamp))} • Status: ${r.status}"
                setTextColor(Color.parseColor("#7A6E88"))
                textSize = 11f
            })
            card.addView(inner)
            binding.recentReportsContainer.addView(card)
        }
    }
}
