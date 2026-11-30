package com.example.vlessclient;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class ConfigBuilder {

    public static String build(VlessConfig c) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("log", new JSONObject().put("level", "info"));
        root.put("dns", buildDns());
        root.put("inbounds", new JSONArray().put(buildTun()));
        root.put("outbounds", new JSONArray()
                .put(buildVless(c))
                .put(new JSONObject().put("type", "direct").put("tag", "direct")));
        root.put("route", new JSONObject()
                .put("auto_detect_interface", true)
                .put("final", "proxy"));
        return root.toString(2);
    }

    private static JSONObject buildDns() throws JSONException {
        return new JSONObject()
                .put("servers", new JSONArray()
                        .put(new JSONObject().put("tag", "remote").put("address", "tls://1.1.1.1").put("detour", "proxy")));
    }

    private static JSONObject buildTun() throws JSONException {
        return new JSONObject()
                .put("type", "tun")
                .put("tag", "tun-in")
                .put("address", new JSONArray().put("172.19.0.1/30"))
                .put("mtu", 9000)
                .put("auto_route", true)
                .put("stack", "mixed");
    }

    private static JSONObject buildVless(VlessConfig c) throws JSONException {
        JSONObject o = new JSONObject()
                .put("type", "vless")
                .put("tag", "proxy")
                .put("server", c.host)
                .put("server_port", c.port)
                .put("uuid", c.uuid);

        if (!c.flow.isEmpty()) o.put("flow", c.flow);

        JSONObject tls = buildTls(c);
        if (tls != null) o.put("tls", tls);

        JSONObject transport = buildTransport(c);
        if (transport != null) o.put("transport", transport);

        return o;
    }

    private static JSONObject buildTls(VlessConfig c) throws JSONException {
        if (!"tls".equals(c.security) && !"reality".equals(c.security)) return null;

        JSONObject tls = new JSONObject().put("enabled", true);
        tls.put("server_name", c.sni.isEmpty() ? c.host : c.sni);
        if (c.allowInsecure) tls.put("insecure", true);

        if (!c.alpn.isEmpty()) {
            JSONArray arr = new JSONArray();
            for (String a : c.alpn.split(",")) arr.put(a.trim());
            tls.put("alpn", arr);
        }

        String fp = c.fingerprint.isEmpty() ? "chrome" : c.fingerprint;
        tls.put("utls", new JSONObject().put("enabled", true).put("fingerprint", fp));

        if ("reality".equals(c.security)) {
            tls.put("reality", new JSONObject()
                    .put("enabled", true)
                    .put("public_key", c.publicKey)
                    .put("short_id", c.shortId));
        }
        return tls;
    }

    private static JSONObject buildTransport(VlessConfig c) throws JSONException {
        switch (c.network) {
            case "ws": {
                JSONObject t = new JSONObject().put("type", "ws").put("path", c.path.isEmpty() ? "/" : c.path);
                if (!c.hostHeader.isEmpty()) t.put("headers", new JSONObject().put("Host", c.hostHeader));
                return t;
            }
            case "grpc":
                return new JSONObject().put("type", "grpc").put("service_name", c.serviceName);
            case "httpupgrade": {
                JSONObject t = new JSONObject().put("type", "httpupgrade").put("path", c.path.isEmpty() ? "/" : c.path);
                if (!c.hostHeader.isEmpty()) t.put("host", c.hostHeader);
                return t;
            }
            default:
                return null;
        }
    }
}
