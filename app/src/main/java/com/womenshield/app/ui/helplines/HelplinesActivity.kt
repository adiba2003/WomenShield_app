package com.womenshield.app.ui.helplines

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.womenshield.app.R
import com.womenshield.app.databinding.ActivityHelplinesBinding
import com.womenshield.app.utils.SosShareHelper

class HelplinesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHelplinesBinding

    private data class Helpline(val title: String, val number: String, val subtitle: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHelplinesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnHelplinesBack.setOnClickListener { finish() }

        // Exact 5 national helplines from PDF p.36 + Legal Aid bonus!
        val lines = listOf(
            Helpline("Women In Distress", "109", "24/7 National Helpline for Violence Against Women"),
            Helpline("Domestic Abuse", "10921", "One-Stop Crisis Center & Family Support"),
            Helpline("Police", "999", "National Emergency Service • Rapid Police Response"),
            Helpline("Student / Child Helpline", "1098", "Child & Student Protection Support Desk"),
            Helpline("Ambulance", "199", "Emergency Medical & Hospital Dispatch (or 999)"),
            Helpline("National Legal Aid", "16430", "Free Government Legal Advice & Representation")
        )

        val dp = resources.displayMetrics.density
        for (item in lines) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.bg_helpline_pill)
                setPadding((18 * dp).toInt(), (18 * dp).toInt(), (18 * dp).toInt(), (18 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (14 * dp).toInt() }
                isClickable = true
                isFocusable = true
                setOnClickListener { SosShareHelper.dialEmergencyNumber(this@HelplinesActivity, item.number) }
            }

            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvTitle = TextView(this).apply {
                text = item.title
                setTextColor(Color.parseColor("#115E42"))
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
            }
            val tvSub = TextView(this).apply {
                text = item.subtitle
                setTextColor(Color.parseColor("#3E7B64"))
                textSize = 12f
            }
            val tvNum = TextView(this).apply {
                text = item.number
                setTextColor(Color.parseColor("#0D7E8C"))
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 0, (10 * dp).toInt(), 0)
            }
            val ivCall = ImageView(this).apply {
                setImageResource(R.drawable.ic_phone_call)
                setColorFilter(Color.parseColor("#0F766E"))
                layoutParams = LinearLayout.LayoutParams((24 * dp).toInt(), (24 * dp).toInt())
            }

            textCol.addView(tvTitle)
            textCol.addView(tvSub)
            row.addView(textCol)
            row.addView(tvNum)
            row.addView(ivCall)
            binding.helplinesContainer.addView(row)
        }
    }
}
