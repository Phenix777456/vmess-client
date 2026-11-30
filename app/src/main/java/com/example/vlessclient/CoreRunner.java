package com.example.vlessclient;

import android.net.VpnService;

public interface CoreRunner {
    void start(String configJson, VpnService service) throws Exception;
    void stop();
}
