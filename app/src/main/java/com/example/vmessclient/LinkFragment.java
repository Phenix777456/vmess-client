package com.example.vmessclient;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class LinkFragment extends Fragment {

    private TextView tvName, tvMasked, tvError;
    private Button btnChange;
    private View editBox;
    private EditText etKey;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_link, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvName = view.findViewById(R.id.tvName);
        tvMasked = view.findViewById(R.id.tvMasked);
        tvError = view.findViewById(R.id.tvError);
        btnChange = view.findViewById(R.id.btnChange);
        editBox = view.findViewById(R.id.editBox);
        etKey = view.findViewById(R.id.etKey);
        Button btnSave = view.findViewById(R.id.btnSave);
        Button btnCancel = view.findViewById(R.id.btnCancel);

        renderCurrent();
        setEditing(!LinkStore.has(requireContext()));

        btnChange.setOnClickListener(v -> {
            etKey.setText("");
            setEditing(true);
        });
        btnCancel.setOnClickListener(v -> {
            setEditing(false);
        });
        btnSave.setOnClickListener(v -> save());
    }

    private void save() {
        String link = etKey.getText().toString().trim();
        try {
            VmessLink.parse(link);
        } catch (IllegalArgumentException e) {
            tvError.setText("Ошибка ссылки: " + e.getMessage());
            tvError.setVisibility(View.VISIBLE);
            return;
        }
        LinkStore.save(requireContext(), link);
        etKey.setText("");
        renderCurrent();
        setEditing(false);
        ((MainActivity) requireActivity()).showConnect();
    }

    private void setEditing(boolean editing) {
        editBox.setVisibility(editing ? View.VISIBLE : View.GONE);
        tvError.setVisibility(View.GONE);
        btnChange.setVisibility(editing ? View.GONE : View.VISIBLE);
        Button cancel = requireView().findViewById(R.id.btnCancel);
        cancel.setVisibility(LinkStore.has(requireContext()) ? View.VISIBLE : View.GONE);
    }

    private void renderCurrent() {
        if (LinkStore.has(requireContext())) {
            tvName.setText(LinkStore.nameOf(requireContext()));
            tvMasked.setText("vmess://••••••••••••");
        } else {
            tvName.setText("Ссылка не добавлена");
            tvMasked.setText("Нажмите «Изменить ссылку»");
        }
    }
}
