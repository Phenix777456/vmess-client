package com.example.vmessclient;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.List;

public class ConnectFragment extends Fragment {

    private View btnPower, serverCard;
    private ImageView ivPower;
    private TextView tvStatus, tvDetails, tvServer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_connect, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        btnPower = view.findViewById(R.id.btnPower);
        serverCard = view.findViewById(R.id.serverCard);
        ivPower = view.findViewById(R.id.ivPower);
        tvStatus = view.findViewById(R.id.tvStatus);
        tvDetails = view.findViewById(R.id.tvDetails);
        tvServer = view.findViewById(R.id.tvServer);

        btnPower.setOnClickListener(v -> ((MainActivity) requireActivity()).onPowerClick());
        serverCard.setOnClickListener(v -> onServerClick());

        MyVpnService.status.observe(getViewLifecycleOwner(), this::render);
        MyVpnService.message.observe(getViewLifecycleOwner(), m -> renderDetails());
    }

    @Override
    public void onResume() {
        super.onResume();
        renderServer();
        renderDetails();
    }

    private boolean isActive() {
        MyVpnService.Status s = MyVpnService.status.getValue();
        return s == MyVpnService.Status.CONNECTED || s == MyVpnService.Status.CONNECTING;
    }

    private void onServerClick() {
        List<Profile> list = ProfileStore.all(requireContext());
        if (list.isEmpty()) {
            Toast.makeText(requireContext(), "Сначала добавьте профиль", Toast.LENGTH_SHORT).show();
            ((MainActivity) requireActivity()).showLink();
            return;
        }
        if (isActive()) {
            Toast.makeText(requireContext(), "Сначала отключитесь", Toast.LENGTH_SHORT).show();
            return;
        }
        Profile current = ProfileStore.selected(requireContext());
        String[] names = new String[list.size()];
        int checked = 0;
        for (int i = 0; i < list.size(); i++) {
            names[i] = list.get(i).name;
            if (current != null && list.get(i).id.equals(current.id)) checked = i;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Выберите сервер")
                .setSingleChoiceItems(names, checked, (d, which) -> {
                    ProfileStore.select(requireContext(), list.get(which).id);
                    renderServer();
                    renderDetails();
                    d.dismiss();
                })
                .setNeutralButton("Управление", (d, w) -> ((MainActivity) requireActivity()).showLink())
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private void renderServer() {
        Profile p = ProfileStore.selected(requireContext());
        tvServer.setText(p == null ? "Профиль не выбран" : p.name);
    }

    private void render(MyVpnService.Status s) {
        int white = ContextCompat.getColor(requireContext(), R.color.text_primary);
        int accent = ContextCompat.getColor(requireContext(), R.color.accent);
        switch (s) {
            case CONNECTING:
                tvStatus.setText("Подключение...");
                btnPower.setBackgroundResource(R.drawable.bg_power_idle);
                ivPower.setColorFilter(accent);
                break;
            case CONNECTED:
                tvStatus.setText("Подключено");
                btnPower.setBackgroundResource(R.drawable.bg_power_active);
                ivPower.setColorFilter(white);
                break;
            case ERROR:
                tvStatus.setText("Ошибка подключения");
                btnPower.setBackgroundResource(R.drawable.bg_power_idle);
                ivPower.setColorFilter(ContextCompat.getColor(requireContext(), R.color.error));
                break;
            default:
                tvStatus.setText("Отключено");
                btnPower.setBackgroundResource(R.drawable.bg_power_idle);
                ivPower.setColorFilter(accent);
        }
        renderDetails();
    }

    private void renderDetails() {
        MyVpnService.Status s = MyVpnService.status.getValue();
        String m = MyVpnService.message.getValue();
        Profile p = ProfileStore.selected(requireContext());
        if (s == MyVpnService.Status.ERROR && m != null && !m.isEmpty()) {
            tvDetails.setText(m);
        } else if (s == MyVpnService.Status.CONNECTED || s == MyVpnService.Status.CONNECTING) {
            tvDetails.setText(p == null ? "" : p.name);
        } else if (p == null) {
            tvDetails.setText("Сначала добавьте профиль");
        } else {
            tvDetails.setText("Нажмите, чтобы подключиться");
        }
    }
}
