package com.example.vmessclient;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.util.List;

public class LinkFragment extends Fragment {

    private LinearLayout listBox;
    private TextView tvEmpty, tvError, tvEditTitle;
    private Button btnAdd;
    private View editBox;
    private EditText etName, etKey;
    private String editingId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_link, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        listBox = view.findViewById(R.id.listBox);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvError = view.findViewById(R.id.tvError);
        tvEditTitle = view.findViewById(R.id.tvEditTitle);
        btnAdd = view.findViewById(R.id.btnAdd);
        editBox = view.findViewById(R.id.editBox);
        etName = view.findViewById(R.id.etName);
        etKey = view.findViewById(R.id.etKey);

        btnAdd.setOnClickListener(v -> openEditor(null));
        view.findViewById(R.id.btnCancel).setOnClickListener(v -> closeEditor());
        view.findViewById(R.id.btnSave).setOnClickListener(v -> save());

        renderList();
        if (!ProfileStore.has(requireContext())) openEditor(null);
    }

    private boolean isActive() {
        MyVpnService.Status s = MyVpnService.status.getValue();
        return s == MyVpnService.Status.CONNECTED || s == MyVpnService.Status.CONNECTING;
    }

    private void renderList() {
        listBox.removeAllViews();
        List<Profile> list = ProfileStore.all(requireContext());
        Profile selected = ProfileStore.selected(requireContext());
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Profile p : list) {
            View row = inflater.inflate(R.layout.item_profile, listBox, false);
            boolean isSel = selected != null && selected.id.equals(p.id);
            row.setBackgroundResource(isSel ? R.drawable.bg_card_selected : R.drawable.bg_card);
            ((TextView) row.findViewById(R.id.tvProfileName)).setText(p.name);
            ImageView mark = row.findViewById(R.id.ivSelected);
            mark.setImageResource(isSel ? R.drawable.ic_check_on : R.drawable.ic_check_off);
            int color = requireContext().getColor(isSel ? R.color.accent : R.color.text_secondary);
            mark.setColorFilter(color);
            ((ImageView) row.findViewById(R.id.btnEdit)).setColorFilter(requireContext().getColor(R.color.accent_light));
            ((ImageView) row.findViewById(R.id.btnDelete)).setColorFilter(requireContext().getColor(R.color.error));

            row.setOnClickListener(v -> {
                if (isActive()) {
                    Toast.makeText(requireContext(), "Сначала отключитесь", Toast.LENGTH_SHORT).show();
                    return;
                }
                ProfileStore.select(requireContext(), p.id);
                renderList();
            });
            row.findViewById(R.id.btnEdit).setOnClickListener(v -> openEditor(p));
            row.findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete(p, isSel));
            listBox.addView(row);
        }
    }

    private void confirmDelete(Profile p, boolean isSel) {
        if (isSel && isActive()) {
            Toast.makeText(requireContext(), "Сначала отключитесь", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Удалить профиль?")
                .setMessage(p.name)
                .setPositiveButton("Удалить", (d, w) -> {
                    ProfileStore.remove(requireContext(), p.id);
                    renderList();
                    if (!ProfileStore.has(requireContext())) openEditor(null);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void openEditor(@Nullable Profile p) {
        editingId = p == null ? null : p.id;
        tvEditTitle.setText(p == null ? "Новый профиль" : "Изменить профиль");
        etName.setText(p == null ? "" : p.name);
        etKey.setText("");
        etKey.setHint(p == null ? "vmess://..." : "Новая ссылка (пусто — оставить прежнюю)");
        tvError.setVisibility(View.GONE);
        editBox.setVisibility(View.VISIBLE);
        btnAdd.setVisibility(View.GONE);
        etName.requestFocus();
    }

    private void closeEditor() {
        editingId = null;
        editBox.setVisibility(View.GONE);
        btnAdd.setVisibility(View.VISIBLE);
        tvError.setVisibility(View.GONE);
    }

    private void save() {
        String name = etName.getText().toString();
        String link = etKey.getText().toString();
        boolean editing = editingId != null;
        boolean keepLink = editing && link.trim().isEmpty();
        String error = ProfileStore.validate(requireContext(), name, keepLink ? null : link, editingId);
        if (error != null) {
            tvError.setText(error);
            tvError.setVisibility(View.VISIBLE);
            return;
        }
        if (editing) {
            ProfileStore.update(requireContext(), editingId, name, link);
            closeEditor();
            renderList();
        } else {
            ProfileStore.add(requireContext(), name, link);
            closeEditor();
            renderList();
            ((MainActivity) requireActivity()).showConnect();
        }
    }
}
