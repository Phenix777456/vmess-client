package com.example.vmessclient;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_CONNECT = "connect";
    private static final String TAG_LINK = "link";

    private View navConnect, navLink;
    private ImageView navConnectIcon, navLinkIcon;
    private TextView navConnectText, navLinkText;

    private final ActivityResultLauncher<Intent> vpnPermission =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() == RESULT_OK) startVpn();
                else Toast.makeText(this, "Разрешение VPN не выдано", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        navConnect = findViewById(R.id.navConnect);
        navLink = findViewById(R.id.navLink);
        navConnectIcon = findViewById(R.id.navConnectIcon);
        navLinkIcon = findViewById(R.id.navLinkIcon);
        navConnectText = findViewById(R.id.navConnectText);
        navLinkText = findViewById(R.id.navLinkText);

        navConnect.setOnClickListener(v -> showConnect());
        navLink.setOnClickListener(v -> showLink());

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        if (savedInstanceState == null) {
            if (ProfileStore.has(this)) showConnect();
            else showLink();
        } else {
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.container);
            updateNav(current instanceof LinkFragment);
        }
    }

    public void showConnect() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, new ConnectFragment(), TAG_CONNECT)
                .commit();
        updateNav(false);
    }

    public void showLink() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.container, new LinkFragment(), TAG_LINK)
                .commit();
        updateNav(true);
    }

    private void updateNav(boolean linkSelected) {
        int active = ContextCompat.getColor(this, R.color.accent);
        int idle = ContextCompat.getColor(this, R.color.text_secondary);
        navConnectIcon.setColorFilter(linkSelected ? idle : active);
        navConnectText.setTextColor(linkSelected ? idle : active);
        navLinkIcon.setColorFilter(linkSelected ? active : idle);
        navLinkText.setTextColor(linkSelected ? active : idle);
    }

    public void onPowerClick() {
        MyVpnService.Status s = MyVpnService.status.getValue();
        if (s == MyVpnService.Status.CONNECTED || s == MyVpnService.Status.CONNECTING) {
            startService(new Intent(this, MyVpnService.class).setAction(MyVpnService.ACTION_STOP));
            return;
        }
        if (!ProfileStore.has(this)) {
            Toast.makeText(this, "Сначала добавьте профиль", Toast.LENGTH_SHORT).show();
            showLink();
            return;
        }
        Profile profile = ProfileStore.selected(this);
        try {
            VmessLink.parse(profile.link);
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, "Ошибка ссылки: " + e.getMessage(), Toast.LENGTH_LONG).show();
            showLink();
            return;
        }
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) vpnPermission.launch(prepare);
        else startVpn();
    }

    private void startVpn() {
        ContextCompat.startForegroundService(this, new Intent(this, MyVpnService.class)
                .setAction(MyVpnService.ACTION_START)
                .putExtra(MyVpnService.EXTRA_LINK, ProfileStore.selected(this).link));
    }
}
