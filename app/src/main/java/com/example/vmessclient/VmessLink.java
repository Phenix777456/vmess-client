package com.example.vmessclient;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public class VmessLink {
    public String name, address, id, security, network, host, path, tls, sni, fp, alpn;
    public int port;

    public static VmessLink parse(String link) {
        if (link == null || !link.trim().startsWith("vmess://")) {
            throw new IllegalArgumentException("Ссылка должна начинаться с vmess://");
        }
        String b64 = link.trim().substring(8).replaceAll("\\s", "");
        JSONObject j;
        try {
            j = new JSONObject(new String(Base64.decode(b64, Base64.DEFAULT | Base64.URL_SAFE), StandardCharsets.UTF_8));
        } catch (Exception e) {
            try {
                j = new JSONObject(new String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8));
            } catch (Exception e2) {
                throw new IllegalArgumentException("Не удалось декодировать ссылку");
            }
        }
        VmessLink v = new VmessLink();
        v.address = j.optString("add");
        v.id = j.optString("id");
        try {
            v.port = Integer.parseInt(j.optString("port").trim());
        } catch (NumberFormatException e) {
            v.port = 0;
        }
        if (v.address.isEmpty() || v.id.isEmpty() || v.port <= 0) {
            throw new IllegalArgumentException("В ссылке нет адреса, порта или id");
        }
        v.name = j.optString("ps", v.address);
        v.security = j.optString("scy", "auto");
        if (v.security.isEmpty()) v.security = "auto";
        v.network = j.optString("net", "tcp");
        if (v.network.isEmpty()) v.network = "tcp";
        v.host = j.optString("host");
        v.path = j.optString("path");
        v.tls = j.optString("tls");
        v.sni = j.optString("sni");
        v.fp = j.optString("fp");
        v.alpn = j.optString("alpn");
        return v;
    }

    public String toXrayConfig() throws JSONException {
        JSONObject settings = new JSONObject()
                .put("address", address)
                .put("port", port)
                .put("id", id)
                .put("security", security)
                .put("level", 8);

        JSONObject stream = new JSONObject().put("network", network);
        switch (network) {
            case "ws":
                stream.put("wsSettings", new JSONObject().put("path", path.isEmpty() ? "/" : path).put("host", host));
                break;
            case "grpc":
                stream.put("grpcSettings", new JSONObject().put("serviceName", path).put("authority", host));
                break;
            case "httpupgrade":
                stream.put("httpupgradeSettings", new JSONObject().put("path", path.isEmpty() ? "/" : path).put("host", host));
                break;
        }

        if ("tls".equals(tls)) {
            JSONObject t = new JSONObject().put("serverName", !sni.isEmpty() ? sni : !host.isEmpty() ? host : address);
            if (!fp.isEmpty()) t.put("fingerprint", fp);
            if (!alpn.isEmpty()) {
                JSONArray a = new JSONArray();
                for (String s : alpn.split(",")) a.put(s.trim());
                t.put("alpn", a);
            }
            stream.put("security", "tls").put("tlsSettings", t);
        }

        JSONObject sniffing = new JSONObject().put("enabled", true)
                .put("destOverride", new JSONArray().put("http").put("tls").put("quic"));

        return new JSONObject()
                .put("log", new JSONObject().put("loglevel", "warning"))
                .put("inbounds", new JSONArray().put(new JSONObject()
                        .put("tag", "tun")
                        .put("protocol", "tun")
                        .put("settings", new JSONObject().put("name", "xray0").put("MTU", MyVpnService.MTU).put("userLevel", 8))
                        .put("sniffing", sniffing)))
                .put("outbounds", new JSONArray()
                        .put(new JSONObject().put("tag", "proxy").put("protocol", "vmess")
                                .put("settings", settings).put("streamSettings", stream))
                        .put(new JSONObject().put("tag", "direct").put("protocol", "freedom")))
                .put("dns", new JSONObject().put("servers", new JSONArray().put(MyVpnService.DNS)))
                .toString(2);
    }

    @Override
    public String toString() {
        return name + " | " + address + ":" + port + " | " + network + (tls.isEmpty() ? "" : "/" + tls);
    }
}
