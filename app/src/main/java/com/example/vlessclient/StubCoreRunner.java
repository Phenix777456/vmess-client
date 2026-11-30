package com.example.vlessclient;

import android.net.VpnService;
import android.util.Log;

public class StubCoreRunner implements CoreRunner {

    private static final String TAG = "StubCore";

    @Override
    public void start(String configJson, VpnService service) {
        Log.i(TAG, "Запуск ядра с конфигом:\n" + configJson);
    }

    @Override
    public void stop() {
        Log.i(TAG, "Остановка ядра");
    }
}
