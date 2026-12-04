package com.example.vmessclient;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private EditText etKey;
    private Button btnConnect;
    private TextView tvStatus;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<Intent> vpnPermission =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() == RESULT_OK) startVpn();
                else tvStatus.setText("Разрешение VPN не выдано");
            });

    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etKey = findViewById(R.id.etKey);
        btnConnect = findViewById(R.id.btnConnect);
        tvStatus = findViewById(R.id.tvStatus);
        prefs = getSharedPreferences("vpn_prefs", MODE_PRIVATE);
        etKey.setText(prefs.getString("link", ""));

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        btnConnect.setOnClickListener(v -> onButtonClick());
        MyVpnService.status.observe(this, this::render);
        MyVpnService.message.observe(this, m -> {
            if (m != null && !m.isEmpty()) tvStatus.append("\n" + m);
        });
    }

    private void onButtonClick() {
        MyVpnService.Status s = MyVpnService.status.getValue();
        if (s == MyVpnService.Status.CONNECTED || s == MyVpnService.Status.CONNECTING) {
            startService(new Intent(this, MyVpnService.class).setAction(MyVpnService.ACTION_STOP));
            return;
        }
        String link = etKey.getText().toString().trim();
        try {
            VmessLink.parse(link);
        } catch (IllegalArgumentException e) {
            tvStatus.setText("Ошибка ключа: " + e.getMessage());
            return;
        }
        prefs.edit().putString("link", link).apply();
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) vpnPermission.launch(prepare);
        else startVpn();
    }

    private void startVpn() {
        ContextCompat.startForegroundService(this, new Intent(this, MyVpnService.class)
                .setAction(MyVpnService.ACTION_START)
                .putExtra(MyVpnService.EXTRA_LINK, etKey.getText().toString().trim()));
    }

    private void render(MyVpnService.Status s) {
        switch (s) {
            case CONNECTING:
                tvStatus.setText("Подключение...");
                btnConnect.setText("Отмена");
                break;
            case CONNECTED:
                tvStatus.setText("Подключено");
                btnConnect.setText("Отключить");
                break;
            case ERROR:
                tvStatus.setText("Ошибка подключения");
                btnConnect.setText("Подключить");
                break;
            default:
                tvStatus.setText("Отключено");
                btnConnect.setText("Подключить");
        }
    }
}
