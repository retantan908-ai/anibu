package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;

/** Personal library (status, favourites, notes), watch log and cloud backup, all kept on the account. */
final class Lib {
    static final String[] ST = {"watching", "done", "hold", "drop"};
    static final String[] ST_NAME = {"Sedang Ditonton", "Selesai", "Ditunda", "Ditinggalkan"};

    static JSONObject items = new JSONObject();
    static JSONArray log = new JSONArray();
    static long secs;
    static final ArrayList<String> chars = new ArrayList<>();
    static boolean loaded;
    private static long lastPush;

    private Lib() {}

    interface Done { void on(String err); }

    static String stName(String st) {
        for (int i = 0; i < ST.length; i++) if (ST[i].equals(st)) return ST_NAME[i];
        return "";
    }

    static JSONObject item(String slug) { return items.optJSONObject(slug); }

    static void load(final Done d) {
        if (!Session.loggedIn() || !Net.hasBase()) { if (d != null) d.on("Masuk dulu."); return; }
        Net.get("/me/lib", (res, err) -> {
            if (res != null) {
                items = res.optJSONObject("items") == null ? new JSONObject() : res.optJSONObject("items");
                log = res.optJSONArray("log") == null ? new JSONArray() : res.optJSONArray("log");
                secs = res.optLong("secs");
                chars.clear();
                JSONArray c = res.optJSONArray("chars");
                for (int i = 0; c != null && i < c.length(); i++) chars.add(c.optString(i));
                loaded = true;
            }
            if (d != null) d.on(err);
        });
    }

    static void setItem(Anime a, String st, String note, boolean fav, final Done d) {
        try {
            JSONObject b = new JSONObject().put("slug", a.slug).put("title", a.title).put("poster", a.poster)
                    .put("st", st).put("note", note).put("fav", fav);
            Net.post("/me/lib/item", b, (res, err) -> {
                if (res != null) {
                    JSONObject it = res.optJSONObject("item");
                    try { if (it == null) items.remove(a.slug); else items.put(a.slug, it); } catch (Exception ignored) { }
                }
                if (d != null) d.on(err);
            });
        } catch (Exception e) { if (d != null) d.on(e.getMessage()); }
    }

    static void watch(String slug, String title, String poster, String ep, long sec) {
        if (!Session.loggedIn() || slug == null || slug.isEmpty()) return;
        try {
            Net.post("/me/lib/watch", new JSONObject().put("slug", slug).put("title", title).put("poster", poster)
                    .put("episode", ep).put("secs", sec), (r, e) -> { });
        } catch (Exception ignored) { }
    }

    private static JSONObject localResume(Context c) {
        JSONObject o = new JSONObject();
        try {
            for (java.util.Map.Entry<String, ?> e : c.getSharedPreferences("resume2", 0).getAll().entrySet())
                if (e.getValue() instanceof Long) o.put(e.getKey(), (Long) e.getValue());
        } catch (Exception ignored) { }
        return o;
    }

    private static JSONObject localSettings(Context c) {
        JSONObject o = new JSONObject();
        try {
            SharedPreferences sp = c.getSharedPreferences("anibu", Context.MODE_PRIVATE);
            o.put("notifOn", sp.getBoolean("notifOn", true)).put("notifSys", sp.getBoolean("notifSys", true))
                    .put("bubbleColor", sp.getInt("bubbleColor", 0xE0404040));
        } catch (Exception ignored) { }
        return o;
    }

    /** Upload resume positions, settings and favourite characters. */
    static void backup(Context c, final Done d) {
        if (!Session.loggedIn()) { if (d != null) d.on("Masuk dulu."); return; }
        try {
            JSONObject b = new JSONObject().put("resume", localResume(c)).put("settings", localSettings(c));
            JSONArray ch = new JSONArray();
            for (String s : chars) ch.put(s);
            b.put("chars", ch);
            Net.post("/me/lib/sync", b, (res, err) -> { lastPush = System.currentTimeMillis(); if (d != null) d.on(err); });
        } catch (Exception e) { if (d != null) d.on(e.getMessage()); }
    }

    /** Throttled auto-sync used by the player (at most every 45 s). */
    static void autoPush(Context c) {
        if (System.currentTimeMillis() - lastPush < 45000) return;
        lastPush = System.currentTimeMillis();
        backup(c.getApplicationContext(), null);
    }

    /** Download everything the account has and merge it into this phone (the larger resume position wins). */
    static void restore(final Context c, final Done d) {
        if (!Session.loggedIn()) { if (d != null) d.on("Masuk dulu."); return; }
        final Context app = c.getApplicationContext();
        Net.get("/me/lib", (res, err) -> {
            if (res == null) { if (d != null) d.on(err == null ? "Gagal." : err); return; }
            try {
                SharedPreferences rp = app.getSharedPreferences("resume2", 0);
                SharedPreferences.Editor ed = rp.edit();
                JSONObject r = res.optJSONObject("resume");
                for (Iterator<String> it = r == null ? new JSONObject().keys() : r.keys(); it.hasNext(); ) {
                    String k = it.next();
                    long v = r.optLong(k);
                    if (v > rp.getLong(k, 0)) ed.putLong(k, v);
                }
                ed.apply();
                JSONObject st = res.optJSONObject("settings");
                if (st != null && st.length() > 0) {
                    SharedPreferences.Editor se = app.getSharedPreferences("anibu", Context.MODE_PRIVATE).edit();
                    if (st.has("notifOn")) se.putBoolean("notifOn", st.optBoolean("notifOn"));
                    if (st.has("notifSys")) se.putBoolean("notifSys", st.optBoolean("notifSys"));
                    if (st.has("bubbleColor")) se.putInt("bubbleColor", st.optInt("bubbleColor"));
                    se.apply();
                }
                items = res.optJSONObject("items") == null ? new JSONObject() : res.optJSONObject("items");
                log = res.optJSONArray("log") == null ? new JSONArray() : res.optJSONArray("log");
                secs = res.optLong("secs");
                chars.clear();
                JSONArray ca = res.optJSONArray("chars");
                for (int i = 0; ca != null && i < ca.length(); i++) chars.add(ca.optString(i));
                loaded = true;
            } catch (Exception ignored) { }
            if (d != null) d.on(null);
        });
    }

    static String date(long ms) { return new java.text.SimpleDateFormat("d MMM yyyy, HH:mm", new java.util.Locale("id")).format(new java.util.Date(ms)); }
    static String dur(long s) { long h = s / 3600, m = s / 60 % 60; return h > 0 ? h + " jam " + m + " mnt" : m + " menit"; }

    static Anime find(String slug) {
        for (Anime a : Catalog.all) if (a.slug.equals(slug)) return a;
        return null;
    }

    static long dirSize(java.io.File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long n = 0;
        java.io.File[] k = f.listFiles();
        if (k != null) for (java.io.File c : k) n += dirSize(c);
        return n;
    }

    static void wipe(java.io.File f, boolean keepRoot) {
        if (f == null || !f.exists()) return;
        java.io.File[] k = f.listFiles();
        if (k != null) for (java.io.File c : k) wipe(c, false);
        if (!keepRoot) f.delete();
    }

    /** Called at start: if the cache grew past 120 MB, clear it. */
    static void autoClean(Context c) {
        try { if (dirSize(c.getCacheDir()) > 120L * 1024 * 1024) wipe(c.getCacheDir(), true); } catch (Exception ignored) { }
    }
}
