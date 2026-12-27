package com.womenshield.app.ui.defense

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.womenshield.app.databinding.ActivitySelfDefenseBinding

class SelfDefenseActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySelfDefenseBinding

    private data class Move(val title: String, val tag: String, val steps: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySelfDefenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnDefenseBack.setOnClickListener { finish() }
        binding.btnWatchDefenseVideos.setOnClickListener {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=women+self+defense+basic+techniques")
            )
            startActivity(intent)
        }

        val moves = listOf(
            Move(
                "1. Wrist Grab Release",
                "ESCAPE",
                "Rotate your wrist sharply toward the attacker's THUMB (the weakest point of the grip) while pulling your elbow back toward your body. Create distance and shout loudly."
            ),
            Move(
                "2. Palm Heel Strike to Chin / Nose",
                "DEFEND",
                "Keep fingers bent back, strike upward with the hard base of your palm toward the chin or nose. This gives you critical seconds to break free and run toward a lit crowd."
            ),
            Move(
                "3. Bear Hug Escape (From Behind)",
                "ESCAPE",
                "Drop your weight low immediately, widen your stance, drive your hips sideways, strike backward with your elbow, or stomp firmly on the attacker's instep to force release."
            ),
            Move(
                "4. Strong Knee Strike",
                "COUNTER",
                "When grabbed closely from the front, stabilize yourself on the attacker's shoulders and drive your knee straight upward into their lower torso, then push off and flee."
            ),
            Move(
                "5. Hair Grab Counter",
                "DEFEND",
                "Clamp BOTH hands firmly over the attacker's hand against your head so it stops pulling. Pivot quickly toward them to reduce leverage, strike, and disengage."
            ),
            Move(
                "6. Situational Awareness & Voice",
                "PREVENT",
                "Trust your instincts, avoid unlit shortcuts (check Safe Map!), keep keys/phone ready, and yell firm short commands like 'BACK OFF!' or trigger WomenShield Loud Siren."
            )
        )

        val dp = resources.displayMetrics.density
        for (m in moves) {
            val card = MaterialCardView(this).apply {
                radius = 18f * dp
                cardElevation = 2f * dp
                setCardBackgroundColor(Color.WHITE)
                strokeColor = Color.parseColor("#F5D5E2")
                strokeWidth = (1f * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (12 * dp).toInt() }
            }
            val inner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt())
            }
            val tvTag = TextView(this).apply {
                text = m.tag
                setTextColor(Color.parseColor("#E6396E"))
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
            }
            val tvTitle = TextView(this).apply {
                text = m.title
                setTextColor(Color.parseColor("#2E1942"))
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, (2 * dp).toInt(), 0, (4 * dp).toInt())
            }
            val tvSteps = TextView(this).apply {
                text = m.steps
                setTextColor(Color.parseColor("#4F4359"))
                textSize = 13f
                setLineSpacing(5f, 1.0f)
            }
            inner.addView(tvTag)
            inner.addView(tvTitle)
            inner.addView(tvSteps)
            card.addView(inner)
            binding.defenseContainer.addView(card)
        }
    }
}
