package com.example.vlessclient;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class VlessParser {

    public static VlessConfig parse(String link) throws IllegalArgumentException {
        if (link == null) throw new IllegalArgumentException("Пустая ссылка");
        link = link.trim();
        if (!link.startsWith("vless://")) throw new IllegalArgumentException("Ссылка должна начинаться с vless://");

        URI uri;
        try {
            uri = new URI(link);
        } catch (Exception e) {
            throw new IllegalArgumentException("Некорректный формат ссылки");
        }

        VlessConfig c = new VlessConfig();
        c.uuid = uri.getUserInfo();
        c.host = uri.getHost();
        c.port = uri.getPort();

        if (c.uuid == null || c.uuid.isEmpty()) throw new IllegalArgumentException("Нет UUID");
        if (c.host == null || c.host.isEmpty()) throw new IllegalArgumentException("Нет адреса сервера");
        if (c.port <= 0) throw new IllegalArgumentException("Нет порта");

        if (c.host.startsWith("[") && c.host.endsWith("]")) {
            c.host = c.host.substring(1, c.host.length() - 1);
        }

        String fragment = uri.getFragment();
        c.name = fragment != null ? fragment : c.host;

        Map<String, String> q = parseQuery(uri.getRawQuery());
        c.encryption = q.getOrDefault("encryption", "none");
        c.flow = q.getOrDefault("flow", "");
        c.network = q.getOrDefault("type", "tcp");
        c.security = q.getOrDefault("security", "none");
        c.sni = q.getOrDefault("sni", q.getOrDefault("peer", ""));
        c.fingerprint = q.getOrDefault("fp", "");
        c.alpn = q.getOrDefault("alpn", "");
        c.allowInsecure = "1".equals(q.get("allowInsecure")) || "true".equals(q.get("allowInsecure"));
        c.publicKey = q.getOrDefault("pbk", "");
        c.shortId = q.getOrDefault("sid", "");
        c.path = q.getOrDefault("path", "");
        c.hostHeader = q.getOrDefault("host", "");
        c.serviceName = q.getOrDefault("serviceName", "");

        if ("reality".equals(c.security) && c.publicKey.isEmpty()) {
            throw new IllegalArgumentException("Для Reality нужен параметр pbk");
        }
        return c;
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            if (i <= 0) continue;
            String k = decode(pair.substring(0, i));
            String v = decode(pair.substring(i + 1));
            map.put(k, v);
        }
        return map;
    }

    private static String decode(String s) {
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return s;
        }
    }
}
