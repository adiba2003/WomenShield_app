package com.womenshield.app.ui.vault

import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.womenshield.app.data.model.EvidenceRecord
import com.womenshield.app.data.model.SosSessionLog
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.databinding.DialogDualPinSetupBinding
import com.womenshield.app.databinding.FragmentVaultMoreBinding
import com.womenshield.app.databinding.ItemEvidenceBinding
import com.womenshield.app.databinding.ItemSessionLogBinding
import com.womenshield.app.ui.stealth.CalculatorDisguiseActivity
import com.womenshield.app.utils.HashUtils
import com.womenshield.app.utils.SosShareHelper
import com.womenshield.app.utils.StealthModeHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VaultMoreFragment : Fragment() {

    private var _binding: FragmentVaultMoreBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: ShieldPreferences
    private lateinit var repository: ShieldRepository
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVaultMoreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = ShieldPreferences(requireContext())
        repository = ShieldRepository(requireContext())

        setupToggles()
        setupLists()
    }

    private fun setupToggles() {
        binding.swShakeSos.isChecked = prefs.isShakeEnabled
        binding.sliderShakeSensitivity.value = prefs.shakeSensitivity.toFloat()
        binding.tvShakeSensLabel.text = "Shake sensitivity: ${prefs.shakeSensitivity} / 10"
        binding.swVolumeTrigger.isChecked = prefs.isVolumeTriggerEnabled
        binding.swAutoAudio.isChecked = prefs.isAutoAudioEnabled
        binding.swLowBatteryBeacon.isChecked = prefs.isLowBatteryBeaconEnabled
        binding.swCommunityAlert.isChecked = prefs.isCommunityAlertEnabled
        binding.swStealthDisguise.isChecked = prefs.isStealthEnabled

        binding.swShakeSos.setOnCheckedChangeListener { _, checked -> prefs.isShakeEnabled = checked }
        binding.sliderShakeSensitivity.addOnChangeListener { _, value, _ ->
            val v = value.toInt()
            prefs.shakeSensitivity = v
            binding.tvShakeSensLabel.text = "Shake sensitivity: $v / 10"
        }
        binding.swVolumeTrigger.setOnCheckedChangeListener { _, checked -> prefs.isVolumeTriggerEnabled = checked }
        binding.swAutoAudio.setOnCheckedChangeListener { _, checked -> prefs.isAutoAudioEnabled = checked }
        binding.swLowBatteryBeacon.setOnCheckedChangeListener { _, checked -> prefs.isLowBatteryBeaconEnabled = checked }
        binding.swCommunityAlert.setOnCheckedChangeListener { _, checked -> prefs.isCommunityAlertEnabled = checked }
        binding.swStealthDisguise.setOnCheckedChangeListener { _, checked ->
            StealthModeHelper.setStealthEnabled(requireContext(), checked)
            if (checked) {
                Toast.makeText(
                    requireContext(),
                    "App disguised as Calculator! Secret code: ${prefs.calculatorUnlockCode}=",
                    Toast.LENGTH_LONG
                ).show()
                startActivity(Intent(requireContext(), CalculatorDisguiseActivity::class.java))
            } else {
                Toast.makeText(requireContext(), "WomenShield icon restored.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnSetupDualPin.setOnClickListener { showDualPinDialog() }
        binding.btnConfigFakeCall.setOnClickListener { showFakeCallerDialog() }
    }

    private fun showDualPinDialog() {
        val db = DialogDualPinSetupBinding.inflate(layoutInflater)
        db.etCalcCode.setText(prefs.calculatorUnlockCode)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Dual-PIN & Stealth Code")
            .setView(db.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Update") { _, _ ->
                val real = db.etRealPin.text?.toString()?.trim().orEmpty()
                val duress = db.etDuressPin.text?.toString()?.trim().orEmpty()
                val code = db.etCalcCode.text?.toString()?.trim().orEmpty()
                if (real.length >= 4) prefs.setRealPin(real)
                if (duress.length >= 4) prefs.setDuressPin(duress)
                if (code.length >= 2) prefs.calculatorUnlockCode = code
                Toast.makeText(requireContext(), "Security codes updated safely.", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showFakeCallerDialog() {
        val wrap = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etName = EditText(requireContext()).apply {
            hint = "Caller Name"
            setText(prefs.fakeCallerName)
        }
        val etNumber = EditText(requireContext()).apply {
            hint = "Caller Number"
            setText(prefs.fakeCallerNumber)
        }
        wrap.addView(etName)
        wrap.addView(etNumber)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Fake Call Identity")
            .setView(wrap)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                prefs.fakeCallerName = etName.text.toString().ifBlank { "Baba" }
                prefs.fakeCallerNumber = etNumber.text.toString().ifBlank { "+880 1711-000999" }
                Toast.makeText(requireContext(), "Fake caller updated!", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun setupLists() {
        val evidenceAdapter = EvidenceAdapter(
            onPlay = { record -> playEvidence(record) },
            onShare = { record ->
                val report = "WomenShield Evidence Record\nTitle: ${record.title}\nSession: ${record.sessionId}\n" +
                    "Coords: ${record.latitude}, ${record.longitude}\nMap: ${SosShareHelper.buildMapsUrl(record.latitude, record.longitude)}\n" +
                    "SHA-256 Hash: ${record.sha256Hash}\nTimestamp: ${Date(record.timestamp)}"
                SosShareHelper.openShareSheet(requireContext(), report)
            },
            onDelete = { record ->
                viewLifecycleOwner.lifecycleScope.launch { repository.deleteEvidence(record) }
            }
        )
        val sessionAdapter = SessionAdapter()

        binding.rvEvidence.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEvidence.adapter = evidenceAdapter
        binding.rvSessions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSessions.adapter = sessionAdapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    repository.evidenceFlow.collect { list ->
                        binding.tvEvidenceEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                        evidenceAdapter.submitList(list)
                    }
                }
                launch {
                    repository.sessionsFlow.collect { list ->
                        sessionAdapter.submitList(list)
                    }
                }
            }
        }
    }

    private fun playEvidence(record: EvidenceRecord) {
        if (record.filePath.isBlank() || !File(record.filePath).exists()) {
            Toast.makeText(requireContext(), "Verified Beacon Hash: ${HashUtils.shortHash(record.sha256Hash)}", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(record.filePath)
                prepare()
                start()
            }
            Toast.makeText(requireContext(), "Playing audio evidence…", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "Cannot play audio chunk", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        mediaPlayer?.release()
        mediaPlayer = null
        _binding = null
        super.onDestroyView()
    }
}

private class EvidenceAdapter(
    private val onPlay: (EvidenceRecord) -> Unit,
    private val onShare: (EvidenceRecord) -> Unit,
    private val onDelete: (EvidenceRecord) -> Unit
) : ListAdapter<EvidenceRecord, EvidenceAdapter.EvidenceVH>(Diff) {

    object Diff : DiffUtil.ItemCallback<EvidenceRecord>() {
        override fun areItemsTheSame(oldItem: EvidenceRecord, newItem: EvidenceRecord) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: EvidenceRecord, newItem: EvidenceRecord) = oldItem == newItem
    }

    inner class EvidenceVH(val b: ItemEvidenceBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EvidenceVH {
        return EvidenceVH(ItemEvidenceBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: EvidenceVH, position: Int) {
        val r = getItem(position)
        val t = SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(r.timestamp))
        holder.b.tvEvidenceTitle.text = r.title
        holder.b.tvEvidenceMeta.text = "$t • ${"%.4f".format(Locale.US, r.latitude)}, ${"%.4f".format(Locale.US, r.longitude)}"
        holder.b.tvEvidenceHash.text = "SHA-256: ${HashUtils.shortHash(r.sha256Hash)}"
        holder.b.btnPlayEvidence.setOnClickListener { onPlay(r) }
        holder.b.btnShareEvidence.setOnClickListener { onShare(r) }
        holder.b.btnDeleteEvidence.setOnClickListener { onDelete(r) }
    }
}

private class SessionAdapter : ListAdapter<SosSessionLog, SessionAdapter.SessionVH>(Diff) {
    object Diff : DiffUtil.ItemCallback<SosSessionLog>() {
        override fun areItemsTheSame(oldItem: SosSessionLog, newItem: SosSessionLog) = oldItem.sessionId == newItem.sessionId
        override fun areContentsTheSame(oldItem: SosSessionLog, newItem: SosSessionLog) = oldItem == newItem
    }

    inner class SessionVH(val b: ItemSessionLogBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionVH {
        return SessionVH(ItemSessionLogBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: SessionVH, position: Int) {
        val s = getItem(position)
        holder.b.tvSessionId.text = s.sessionId
        holder.b.tvSessionBadge.text = s.alertMode
        holder.b.tvSessionMeta.text = "Trigger: ${s.triggerSource} • ${s.breadcrumbCount} breadcrumbs • ${s.smsDispatchedCount} SMS"
    }
}
