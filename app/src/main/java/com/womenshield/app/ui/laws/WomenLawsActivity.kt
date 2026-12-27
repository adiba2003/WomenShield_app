package com.womenshield.app.ui.laws

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.womenshield.app.databinding.ActivityWomenLawsBinding
import com.womenshield.app.utils.SosShareHelper

class WomenLawsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWomenLawsBinding

    private data class LawItem(val title: String, val year: String, val summary: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWomenLawsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLawsBack.setOnClickListener { finish() }
        binding.btnCallLegalAid.setOnClickListener {
            SosShareHelper.dialEmergencyNumber(this, "16430")
        }

        val laws = listOf(
            LawItem(
                "1. Dowry Prohibition Act",
                "1980",
                "Makes giving or taking dowry (money, property, or gifts demanded during marriage) a punishable offense to protect women from dowry-related harassment and violence."
            ),
            LawItem(
                "2. Prevention of Women and Children Repression Act",
                "2000",
                "A special law designed to punish crimes like sexual harassment, assault, abduction, acid violence, and trafficking of women and children, with strict penalties and speedy tribunals."
            ),
            LawItem(
                "3. Maternity Benefit Act",
                "1939",
                "Provides working women with paid maternity leave and protects their employment, wages, and job security during the period of maternity."
            ),
            LawItem(
                "4. Child Marriage Restraint Act",
                "2017",
                "Prohibits marriage of boys under 21 and girls under 18, protecting education, health, and bodily autonomy with fines and imprisonment for offenders."
            ),
            LawItem(
                "5. Domestic Violence (Prevention & Protection) Act",
                "2010",
                "Safeguards women from physical, psychological, sexual, or economic abuse inside the family with protection orders, safe shelter, and maintenance rights."
            ),
            LawItem(
                "6. Digital & Cyber Harassment Protection",
                "2023",
                "Protects women against online blackmail, non-consensual image sharing, impersonation, and cyberstalking. Preserve screenshots and call 999 or Cyber Police Helpline."
            )
        )

        for (law in laws) {
            val card = MaterialCardView(this).apply {
                radius = 18f * resources.displayMetrics.density
                cardElevation = 2f * resources.displayMetrics.density
                setCardBackgroundColor(Color.WHITE)
                strokeColor = Color.parseColor("#E6D9F2")
                strokeWidth = (1f * resources.displayMetrics.density).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (12 * resources.displayMetrics.density).toInt() }
            }

            val inner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val p = (16 * resources.displayMetrics.density).toInt()
                setPadding(p, p, p, p)
            }

            val tvTitle = TextView(this).apply {
                text = "${law.title} (${law.year})"
                setTextColor(Color.parseColor("#4A1D6E"))
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
            }

            val tvBody = TextView(this).apply {
                text = law.summary
                setTextColor(Color.parseColor("#4A4458"))
                textSize = 13f
                setLineSpacing(6f, 1.0f)
                setPadding(0, (6 * resources.displayMetrics.density).toInt(), 0, 0)
            }

            inner.addView(tvTitle)
            inner.addView(tvBody)
            card.addView(inner)
            binding.lawsContainer.addView(card)
        }
    }
}
