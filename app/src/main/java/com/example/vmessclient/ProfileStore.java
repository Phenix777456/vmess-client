package com.example.vmessclient;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ProfileStore {

    public static final int MAX_NAME = 30;

    private static final String PREFS = "vpn_prefs";
    private static final String KEY_PROFILES = "profiles";
    private static final String KEY_SELECTED = "selected_id";
    private static final String KEY_LEGACY = "link";

    private ProfileStore() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Profile> all(Context c) {
        SharedPreferences p = prefs(c);
        List<Profile> list = new ArrayList<>();
        if (!p.contains(KEY_PROFILES)) {
            String legacy = p.getString(KEY_LEGACY, "");
            if (!legacy.isEmpty()) {
                Profile first = new Profile(UUID.randomUUID().toString(), "Профиль 1", legacy);
                list.add(first);
                write(c, list);
                p.edit().putString(KEY_SELECTED, first.id).remove(KEY_LEGACY).apply();
            }
            return list;
        }
        try {
            JSONArray arr = new JSONArray(p.getString(KEY_PROFILES, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new Profile(o.getString("id"), o.getString("name"), o.getString("link")));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static void write(Context c, List<Profile> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Profile pr : list) {
                JSONObject o = new JSONObject();
                o.put("id", pr.id);
                o.put("name", pr.name);
                o.put("link", pr.link);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs(c).edit().putString(KEY_PROFILES, arr.toString()).apply();
    }

    public static boolean has(Context c) {
        return !all(c).isEmpty();
    }

    public static Profile get(Context c, String id) {
        for (Profile p : all(c)) if (p.id.equals(id)) return p;
        return null;
    }

    public static Profile selected(Context c) {
        List<Profile> list = all(c);
        if (list.isEmpty()) return null;
        String id = prefs(c).getString(KEY_SELECTED, "");
        for (Profile p : list) if (p.id.equals(id)) return p;
        select(c, list.get(0).id);
        return list.get(0);
    }

    public static void select(Context c, String id) {
        prefs(c).edit().putString(KEY_SELECTED, id).apply();
    }

    private static String signature(String link) {
        VmessLink v = VmessLink.parse(link);
        return (v.address + ":" + v.port + ":" + v.id).toLowerCase();
    }

    public static String validate(Context c, String name, String link, String excludeId) {
        String n = name.trim();
        if (n.isEmpty()) return "Введите название профиля";
        if (n.length() > MAX_NAME) return "Название длиннее " + MAX_NAME + " символов";
        String sig = null;
        if (link != null) {
            String l = link.trim();
            if (l.isEmpty()) return "Вставьте ссылку";
            try {
                sig = signature(l);
            } catch (Exception e) {
                return "Ошибка ссылки: " + e.getMessage();
            }
        }
        for (Profile p : all(c)) {
            if (p.id.equals(excludeId)) continue;
            if (p.name.equalsIgnoreCase(n)) return "Профиль с таким названием уже есть";
            if (sig != null) {
                try {
                    if (p.link.equals(link.trim()) || signature(p.link).equals(sig)) {
                        return "Эта ссылка уже добавлена в профиль «" + p.name + "»";
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    public static Profile add(Context c, String name, String link) {
        List<Profile> list = all(c);
        Profile p = new Profile(UUID.randomUUID().toString(), name.trim(), link.trim());
        list.add(p);
        write(c, list);
        select(c, p.id);
        return p;
    }

    public static void update(Context c, String id, String name, String link) {
        List<Profile> list = all(c);
        for (int i = 0; i < list.size(); i++) {
            Profile p = list.get(i);
            if (p.id.equals(id)) {
                String l = link == null || link.trim().isEmpty() ? p.link : link.trim();
                list.set(i, new Profile(id, name.trim(), l));
            }
        }
        write(c, list);
    }

    public static void remove(Context c, String id) {
        List<Profile> list = all(c);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id.equals(id)) list.remove(i);
        }
        write(c, list);
        if (id.equals(prefs(c).getString(KEY_SELECTED, ""))) {
            if (list.isEmpty()) prefs(c).edit().remove(KEY_SELECTED).apply();
            else select(c, list.get(0).id);
        }
    }
}
