package com.example.vmessclient;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

public class ConnectFragment extends Fragment {

    private View btnPower;
    private ImageView ivPower;
    private TextView tvStatus, tvDetails;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_connect, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        btnPower = view.findViewById(R.id.btnPower);
        ivPower = view.findViewById(R.id.ivPower);
        tvStatus = view.findViewById(R.id.tvStatus);
        tvDetails = view.findViewById(R.id.tvDetails);

        btnPower.setOnClickListener(v -> ((MainActivity) requireActivity()).onPowerClick());

        MyVpnService.status.observe(getViewLifecycleOwner(), this::render);
        MyVpnService.message.observe(getViewLifecycleOwner(), m -> renderDetails());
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
        if (s == MyVpnService.Status.ERROR && m != null && !m.isEmpty()) {
            tvDetails.setText(m);
        } else if (s == MyVpnService.Status.CONNECTED || s == MyVpnService.Status.CONNECTING) {
            tvDetails.setText(LinkStore.nameOf(requireContext()));
        } else if (!LinkStore.has(requireContext())) {
            tvDetails.setText("Сначала добавьте ссылку");
        } else {
            tvDetails.setText("Нажмите, чтобы подключиться");
        }
    }
}
