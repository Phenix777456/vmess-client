package com.example.vlessclient;

import androidx.lifecycle.MutableLiveData;

public class VpnState {
    public enum Status { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

    public static final MutableLiveData<Status> status = new MutableLiveData<>(Status.DISCONNECTED);
    public static final MutableLiveData<String> message = new MutableLiveData<>("");
}
