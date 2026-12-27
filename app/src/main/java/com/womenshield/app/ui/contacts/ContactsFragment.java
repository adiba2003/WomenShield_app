package com.womenshield.app.ui.contacts;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.model.TrustedContact;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.databinding.DialogAddContactBinding;
import com.womenshield.app.databinding.FragmentContactsBinding;
import com.womenshield.app.databinding.ItemContactBinding;
import com.womenshield.app.utils.SosShareHelper;

import java.util.ArrayList;
import java.util.List;

public class ContactsFragment extends Fragment {
    private FragmentContactsBinding binding;
    private ShieldRepository repository;
    private ContactsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentContactsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ShieldRepository(requireContext());
        binding.tvSmsPreview.setText(new ShieldPreferences(requireContext()).getCustomSosMessage());

        adapter = new ContactsAdapter(
                c -> {
                    LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();
                    String msg = SosShareHelper.buildEmergencyMessage(
                            "[TEST PING] WomenShield safety check.",
                            st.latitude, st.longitude, st.batteryPercent, st.speedKmh, "NORMAL", null);
                    SosShareHelper.openSmsComposer(requireContext(), c.phone, msg);
                },
                c -> SosShareHelper.dialEmergencyNumber(requireContext(), c.phone),
                c -> repository.deleteContactAsync(c)
        );

        binding.rvContacts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvContacts.setAdapter(adapter);
        binding.fabAddContact.setOnClickListener(v -> showAddContactDialog());

        repository.observeContacts().observe(getViewLifecycleOwner(), list ->
                adapter.setItems(list != null ? list : new ArrayList<>()));
    }

    private void showAddContactDialog() {
        DialogAddContactBinding db = DialogAddContactBinding.inflate(getLayoutInflater());
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Trusted Guardian")
                .setView(db.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String name = db.etName.getText() != null ? db.etName.getText().toString().trim() : "";
                    String phone = db.etPhone.getText() != null ? db.etPhone.getText().toString().trim() : "";
                    String rel = db.etRelation.getText() != null ? db.etRelation.getText().toString().trim() : "";
                    if (name.isEmpty() || phone.isEmpty()) {
                        Toast.makeText(requireContext(), "Name and phone required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    repository.saveContactAsync(new TrustedContact(
                            repository.currentUserId(),
                            name, phone, rel.isEmpty() ? "Guardian" : rel,
                            db.cbPrimary.isChecked(), true, true));
                })
                .show();
    }

    @Override public void onDestroyView() { binding = null; super.onDestroyView(); }

    interface ContactAction { void run(TrustedContact c); }

    static class ContactsAdapter extends RecyclerView.Adapter<ContactsAdapter.VH> {
        private List<TrustedContact> items = new ArrayList<>();
        private final ContactAction onPing, onCall, onDelete;

        ContactsAdapter(ContactAction onPing, ContactAction onCall, ContactAction onDelete) {
            this.onPing = onPing;
            this.onCall = onCall;
            this.onDelete = onDelete;
        }

        void setItems(List<TrustedContact> list) {
            this.items = list;
            notifyDataSetChanged();
        }

        static class VH extends RecyclerView.ViewHolder {
            final ItemContactBinding b;
            VH(ItemContactBinding b) { super(b.getRoot()); this.b = b; }
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(ItemContactBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            TrustedContact c = items.get(position);
            h.b.tvContactInitial.setText(!c.name.isEmpty() ? c.name.substring(0, 1).toUpperCase() : "G");
            h.b.tvContactName.setText(c.name);
            h.b.tvContactPhone.setText(c.phone + " • " + c.relationship);
            h.b.tvPrimaryBadge.setVisibility(c.isPrimary ? View.VISIBLE : View.GONE);
            h.b.btnPingSms.setOnClickListener(v -> onPing.run(c));
            h.b.btnCallContact.setOnClickListener(v -> onCall.run(c));
            h.b.btnDeleteContact.setOnClickListener(v -> onDelete.run(c));
        }

        @Override public int getItemCount() { return items.size(); }
    }
}
