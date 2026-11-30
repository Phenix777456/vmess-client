package com.example.vlessclient;

public class VlessConfig {
    public String name = "";
    public String uuid;
    public String host;
    public int port;
    public String flow = "";
    public String encryption = "none";
    public String network = "tcp";
    public String security = "none";
    public String sni = "";
    public String fingerprint = "";
    public String alpn = "";
    public boolean allowInsecure = false;
    public String publicKey = "";
    public String shortId = "";
    public String path = "";
    public String hostHeader = "";
    public String serviceName = "";

    @Override
    public String toString() {
        return name + " | " + host + ":" + port + " | " + network + "/" + security;
    }
}
