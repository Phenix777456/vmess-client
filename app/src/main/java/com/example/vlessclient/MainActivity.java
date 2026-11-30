package com.example.vlessclient;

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

    private static final String PREFS = "vpn_prefs";
    private static final String KEY_LINK = "link";

    private EditText etKey;
    private Button btnConnect;
    private TextView tvStatus;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<Intent> vpnPermission =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() == RESULT_OK) startService();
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
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        etKey.setText(prefs.getString(KEY_LINK, ""));

        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        btnConnect.setOnClickListener(v -> onButtonClick());

        VpnState.status.observe(this, this::renderStatus);
        VpnState.message.observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) tvStatus.append("\n" + msg);
        });
    }

    private void onButtonClick() {
        VpnState.Status s = VpnState.status.getValue();
        if (s == VpnState.Status.CONNECTED || s == VpnState.Status.CONNECTING) {
            startService(new Intent(this, MyVpnService.class).setAction(MyVpnService.ACTION_STOP));
            return;
        }

        String link = etKey.getText().toString().trim();
        try {
            VlessParser.parse(link);
        } catch (IllegalArgumentException e) {
            tvStatus.setText("Ошибка ключа: " + e.getMessage());
            return;
        }
        prefs.edit().putString(KEY_LINK, link).apply();

        Intent prepare = VpnService.prepare(this);
        if (prepare != null) vpnPermission.launch(prepare);
        else startService();
    }

    private void startService() {
        Intent i = new Intent(this, MyVpnService.class)
                .setAction(MyVpnService.ACTION_START)
                .putExtra(MyVpnService.EXTRA_LINK, etKey.getText().toString().trim());
        ContextCompat.startForegroundService(this, i);
    }

    private void renderStatus(VpnState.Status s) {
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
                tvStatus.setText("Ошибка");
                btnConnect.setText("Подключить");
                break;
            default:
                tvStatus.setText("Отключено");
                btnConnect.setText("Подключить");
        }
    }
}
