package com.example.vmessclient;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.lifecycle.MutableLiveData;

import go.Seq;
import libv2ray.CoreCallbackHandler;
import libv2ray.CoreController;
import libv2ray.Libv2ray;

public class MyVpnService extends VpnService {

    public enum Status { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

    public static final MutableLiveData<Status> status = new MutableLiveData<>(Status.DISCONNECTED);
    public static final MutableLiveData<String> message = new MutableLiveData<>("");

    public static final String ACTION_START = "com.example.vmessclient.START";
    public static final String ACTION_STOP = "com.example.vmessclient.STOP";
    public static final String EXTRA_LINK = "link";
    public static final int MTU = 1500;
    public static final String DNS = "1.1.1.1";

    private static final String TAG = "VmessVpn";
    private static final String CHANNEL_ID = "vpn_channel";

    private ParcelFileDescriptor tun;
    private CoreController core;

    private final CoreCallbackHandler callback = new CoreCallbackHandler() {
        @Override
        public long onEmitStatus(long code, String msg) {
            Log.i(TAG, "core: " + msg);
            return 0;
        }

        @Override
        public long shutdown() {
            return 0;
        }

        @Override
        public long startup() {
            return 0;
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_START.equals(intent.getAction())) {
            startForegroundCompat();
            String link = intent.getStringExtra(EXTRA_LINK);
            new Thread(() -> start(link)).start();
            return START_NOT_STICKY;
        }
        stop();
        return START_NOT_STICKY;
    }

    private synchronized void start(String link) {
        status.postValue(Status.CONNECTING);
        try {
            VmessLink v = VmessLink.parse(link);
            String config = v.toXrayConfig();
            Log.i(TAG, config);

            tun = new Builder()
                    .setSession(v.name)
                    .setMtu(MTU)
                    .addAddress("10.10.14.1", 30)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer(DNS)
                    .addDisallowedApplication(getPackageName())
                    .establish();
            if (tun == null) throw new IllegalStateException("Нет разрешения VPN");

            Seq.setContext(getApplicationContext());
            Libv2ray.initCoreEnv(getFilesDir().getAbsolutePath(), "");
            core = Libv2ray.newCoreController(callback);
            core.startLoop(config, tun.getFd());
            if (!core.getIsRunning()) throw new IllegalStateException("Ядро не запустилось");

            message.postValue(v.toString());
            status.postValue(Status.CONNECTED);
        } catch (Exception e) {
            Log.e(TAG, "start failed", e);
            message.postValue("Ошибка: " + e.getMessage());
            release();
            status.postValue(Status.ERROR);
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        }
    }

    private synchronized void release() {
        try {
            if (core != null && core.getIsRunning()) core.stopLoop();
        } catch (Exception e) {
            Log.e(TAG, "stopLoop", e);
        }
        core = null;
        try {
            if (tun != null) tun.close();
        } catch (Exception ignored) {
        }
        tun = null;
    }

    private void stop() {
        release();
        status.postValue(Status.DISCONNECTED);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void startForegroundCompat() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "VPN", NotificationManager.IMPORTANCE_LOW));
        }
        PendingIntent stopPi = PendingIntent.getService(this, 0,
                new Intent(this, MyVpnService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Plague server")
                .setContentText("VPN активен")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .addAction(0, "Отключить", stopPi)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    @Override
    public void onRevoke() {
        stop();
    }

    @Override
    public void onDestroy() {
        release();
        super.onDestroy();
    }
}
