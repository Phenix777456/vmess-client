package com.example.vmessclient;

import android.content.Context;

public final class LinkStore {

    private static final String PREFS = "vpn_prefs";
    private static final String KEY = "link";

    private LinkStore() {
    }

    public static String get(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "");
    }

    public static void save(Context c, String link) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, link).apply();
    }

    public static boolean has(Context c) {
        return !get(c).isEmpty();
    }

    public static String nameOf(Context c) {
        try {
            String n = VmessLink.parse(get(c)).name;
            return n == null || n.isEmpty() ? "Сервер" : n;
        } catch (Exception e) {
            return "Сервер";
        }
    }
}
