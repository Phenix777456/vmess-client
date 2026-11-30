package com.example.vlessclient;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.VpnService;
import android.os.Build;

import androidx.core.app.NotificationCompat;

public class MyVpnService extends VpnService {

    public static final String ACTION_START = "com.example.vlessclient.START";
    public static final String ACTION_STOP = "com.example.vlessclient.STOP";
    public static final String EXTRA_LINK = "link";

    private static final String CHANNEL_ID = "vpn_channel";
    private static final int NOTIFICATION_ID = 1;

    private CoreRunner core;
    private Thread worker;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        if (ACTION_STOP.equals(intent.getAction())) {
            stopVpn();
            return START_NOT_STICKY;
        }

        if (ACTION_START.equals(intent.getAction())) {
            String link = intent.getStringExtra(EXTRA_LINK);
            startForegroundCompat();
            startVpn(link);
        }
        return START_STICKY;
    }

    private void startVpn(String link) {
        VpnState.status.postValue(VpnState.Status.CONNECTING);
        worker = new Thread(() -> {
            try {
                VlessConfig cfg = VlessParser.parse(link);
                String json = ConfigBuilder.build(cfg);
                core = new StubCoreRunner();
                core.start(json, this);
                VpnState.message.postValue(cfg.toString());
                VpnState.status.postValue(VpnState.Status.CONNECTED);
            } catch (Exception e) {
                VpnState.message.postValue(e.getMessage());
                VpnState.status.postValue(VpnState.Status.ERROR);
                stopVpn();
            }
        });
        worker.start();
    }

    private void stopVpn() {
        if (core != null) {
            core.stop();
            core = null;
        }
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
        if (VpnState.status.getValue() != VpnState.Status.ERROR) {
            VpnState.status.postValue(VpnState.Status.DISCONNECTED);
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void startForegroundCompat() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "VPN", NotificationManager.IMPORTANCE_LOW));
        }

        Intent stopIntent = new Intent(this, MyVpnService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE);

        Notification n = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("VLESS Client")
                .setContentText("Подключено")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .addAction(0, "Отключить", stopPi)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, n);
        }
    }

    @Override
    public void onRevoke() {
        stopVpn();
    }

    @Override
    public void onDestroy() {
        if (core != null) core.stop();
        super.onDestroy();
    }
}
