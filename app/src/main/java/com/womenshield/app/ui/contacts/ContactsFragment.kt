package com.womenshield.app.ui.contacts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.data.model.TrustedContact
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.databinding.DialogAddContactBinding
import com.womenshield.app.databinding.FragmentContactsBinding
import com.womenshield.app.databinding.ItemContactBinding
import com.womenshield.app.utils.SosShareHelper
import kotlinx.coroutines.launch

class ContactsFragment : Fragment() {

    private var _binding: FragmentContactsBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: ShieldRepository
    private lateinit var prefs: ShieldPreferences
    private lateinit var adapter: ContactsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContactsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = ShieldRepository(requireContext())
        prefs = ShieldPreferences(requireContext())

        binding.tvSmsPreview.text = prefs.customSosMessage

        adapter = ContactsAdapter(
            onPingSms = { contact ->
                val st = LiveShieldState.telemetry.value
                val msg = SosShareHelper.buildEmergencyMessage(
                    baseMessage = "[TEST PING] This is a WomenShield safety check.",
                    lat = st.latitude,
                    lng = st.longitude,
                    batteryPercent = st.batteryPercent,
                    speedKmh = st.speedKmh,
                    alertMode = "NORMAL",
                    sessionId = null
                )
                SosShareHelper.openSmsComposer(requireContext(), contact.phone, msg)
            },
            onCall = { contact ->
                SosShareHelper.dialEmergencyNumber(requireContext(), contact.phone)
            },
            onDelete = { contact ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteContact(contact)
                }
            }
        )

        binding.rvContacts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvContacts.adapter = adapter

        binding.fabAddContact.setOnClickListener { showAddContactDialog() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.contactsFlow.collect { list ->
                    adapter.submitList(list)
                }
            }
        }
    }

    private fun showAddContactDialog() {
        val dbind = DialogAddContactBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add Trusted Guardian")
            .setView(dbind.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val name = dbind.etName.text?.toString()?.trim().orEmpty()
                val phone = dbind.etPhone.text?.toString()?.trim().orEmpty()
                val rel = dbind.etRelation.text?.toString()?.trim().orEmpty().ifBlank { "Guardian" }
                if (name.isBlank() || phone.isBlank()) {
                    Toast.makeText(requireContext(), "Name and phone required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.saveContact(
                        TrustedContact(
                            name = name,
                            phone = phone,
                            relationship = rel,
                            isPrimary = dbind.cbPrimary.isChecked
                        )
                    )
                }
            }
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

private class ContactsAdapter(
    private val onPingSms: (TrustedContact) -> Unit,
    private val onCall: (TrustedContact) -> Unit,
    private val onDelete: (TrustedContact) -> Unit
) : ListAdapter<TrustedContact, ContactsAdapter.ContactVH>(Diff) {

    object Diff : DiffUtil.ItemCallback<TrustedContact>() {
        override fun areItemsTheSame(oldItem: TrustedContact, newItem: TrustedContact) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: TrustedContact, newItem: TrustedContact) = oldItem == newItem
    }

    inner class ContactVH(val b: ItemContactBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactVH {
        val binding = ItemContactBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ContactVH(binding)
    }

    override fun onBindViewHolder(holder: ContactVH, position: Int) {
        val c = getItem(position)
        holder.b.tvContactInitial.text = c.name.firstOrNull()?.uppercase() ?: "G"
        holder.b.tvContactName.text = c.name
        holder.b.tvContactPhone.text = "${c.phone} • ${c.relationship}"
        holder.b.tvPrimaryBadge.visibility = if (c.isPrimary) View.VISIBLE else View.GONE
        holder.b.btnPingSms.setOnClickListener { onPingSms(c) }
        holder.b.btnCallContact.setOnClickListener { onCall(c) }
        holder.b.btnDeleteContact.setOnClickListener { onDelete(c) }
    }
}
