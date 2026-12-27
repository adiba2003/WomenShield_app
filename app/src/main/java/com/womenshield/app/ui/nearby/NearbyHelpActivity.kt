package com.womenshield.app.ui.nearby

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.womenshield.app.R
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.data.model.SafetyPin
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.databinding.ActivityNearbyHelpBinding
import com.womenshield.app.utils.GeoUtils
import com.womenshield.app.utils.SosShareHelper
import kotlinx.coroutines.launch

/**
 * Nearby Police Stations, Hospitals & 24/7 Pharmacies sorted using Haversine formula (PDF p.9 & p.37).
 */
class NearbyHelpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNearbyHelpBinding
    private lateinit var repository: ShieldRepository
    private var cachedPins: List<SafetyPin> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNearbyHelpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repository = ShieldRepository(this)

        binding.btnNearbyBack.setOnClickListener { finish() }
        binding.btnNearbyPolice.setOnClickListener { renderCategory("POLICE", "Nearby Police Stations") }
        binding.btnNearbyHospitals.setOnClickListener { renderCategory("HOSPITAL", "Nearby Hospitals") }
        binding.btnNearbyPharmacies.setOnClickListener { renderCategory("PHARMACY", "Nearby 24/7 Pharmacies") }

        lifecycleScope.launch {
            cachedPins = repository.getAllSafetyPins()
            renderCategory("POLICE", "Nearby Police Stations")
        }
    }

    private fun renderCategory(category: String, heading: String) {
        binding.nearbyListContainer.removeAllViews()
        val st = LiveShieldState.telemetry.value
        val sorted = cachedPins
            .filter { it.category == category }
            .map { it to GeoUtils.distanceKm(st.latitude, st.longitude, it.latitude, it.longitude) }
            .sortedBy { it.second }

        binding.tvNearbyHeader.text = "$heading (${sorted.size}) • Sorted by Haversine distance"
        val dp = resources.displayMetrics.density

        for ((pin, distKm) in sorted) {
            val card = MaterialCardView(this).apply {
                radius = 16f * dp
                cardElevation = 2f * dp
                setCardBackgroundColor(Color.WHITE)
                strokeColor = Color.parseColor("#CFE8EE")
                strokeWidth = (1f * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (10 * dp).toInt() }
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((14 * dp).toInt(), (14 * dp).toInt(), (14 * dp).toInt(), (14 * dp).toInt())
            }

            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvTitle = TextView(this).apply {
                text = pin.title
                setTextColor(Color.parseColor("#0D4F5C"))
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
            }
            val tvDist = TextView(this).apply {
                text = "${GeoUtils.formatDistance(distKm)} • Call: ${pin.phone}"
                setTextColor(Color.parseColor("#0D7E8C"))
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
            }
            val tvDesc = TextView(this).apply {
                text = pin.description
                setTextColor(Color.parseColor("#546E7A"))
                textSize = 12f
            }

            val btnNav = ImageButton(this).apply {
                setImageResource(R.drawable.ic_location)
                setColorFilter(Color.parseColor("#0D7E8C"))
                background = null
                setOnClickListener {
                    val uri = Uri.parse("geo:${pin.latitude},${pin.longitude}?q=${pin.latitude},${pin.longitude}(${Uri.encode(pin.title)})")
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
            }
            val btnCall = ImageButton(this).apply {
                setImageResource(R.drawable.ic_phone_call)
                setColorFilter(Color.parseColor("#15803D"))
                background = null
                setOnClickListener {
                    SosShareHelper.dialEmergencyNumber(this@NearbyHelpActivity, pin.phone)
                }
            }

            col.addView(tvTitle)
            col.addView(tvDist)
            col.addView(tvDesc)
            row.addView(col)
            row.addView(btnNav)
            row.addView(btnCall)
            card.addView(row)
            binding.nearbyListContainer.addView(card)
        }
    }
}
