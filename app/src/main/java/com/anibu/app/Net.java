package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Talks to the Anibu server (the Node app that runs on Pterodactyl). Token + address are kept on the phone. */
final class Net {
    /** Put your server here before building (e.g. "http://123.45.67.89:25565"); users can also change it in the app. */
    static final String DEFAULT_BASE = "";

    interface Cb { void on(JSONObject res, String err); }

    static String base = "", token = "";
    private static SharedPreferences sp;
    private static String hw = "";
    private static final ExecutorService pool = Executors.newFixedThreadPool(3);
    private static final Handler main = new Handler(Looper.getMainLooper());

    private Net() {}

    static void init(Context c) {
        if (sp != null) return;
        sp = c.getApplicationContext().getSharedPreferences("anibu_net", Context.MODE_PRIVATE);
        String def = DEFAULT_BASE;
        if (def.isEmpty()) def = assetBase(c);
        base = sp.getString("base", def);
        if (base.isEmpty()) base = def;
        token = sp.getString("token", "");
        try {
            String aid = android.provider.Settings.Secure.getString(c.getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
            if (aid != null && !aid.isEmpty()) {
                byte[] h = java.security.MessageDigest.getInstance("SHA-256").digest(("anibu:" + aid).getBytes("UTF-8"));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 16; i++) sb.append(String.format("%02x", h[i]));
                hw = sb.toString();
            }
        } catch (Exception ignored) { }
    }

    /** First non-comment line of assets/server.txt: the server the super admin built into the app. */
    private static String assetBase(Context c) {
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(c.getAssets().open("server.txt")))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                while (line.endsWith("/")) line = line.substring(0, line.length() - 1);
                if (!line.startsWith("http")) line = "http://" + line;
                return line;
            }
        } catch (Exception ignored) { /* no asset */ }
        return "";
    }

    static boolean hasBase() { return !base.isEmpty(); }

    static void setBase(String b) {
        b = b == null ? "" : b.trim();
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        if (!b.isEmpty() && !b.startsWith("http")) b = "http://" + b;
        base = b;
        sp.edit().putString("base", b).apply();
    }

    static void setToken(String t) {
        token = t == null ? "" : t;
        sp.edit().putString("token", token).apply();
    }

    static String deviceId(Context c) {
        String d = sp.getString("device", null);
        if (d == null) {
            d = java.util.UUID.randomUUID().toString().replace("-", "");
            sp.edit().putString("device", d).apply();
        }
        return d;
    }

    static void saveMe(String json) { sp.edit().putString("me", json).apply(); }
    static String savedMe() { return sp.getString("me", ""); }

    static void call(final String method, final String path, final JSONObject body, final Cb cb) {
        if (base.isEmpty()) { main.post(() -> cb.on(null, "Alamat server belum diisi.")); return; }
        pool.execute(() -> {
            HttpURLConnection c = null;
            JSONObject res = null;
            String err = null;
            int code = 0;
            try {
                c = (HttpURLConnection) new URL(base + path).openConnection();
                c.setRequestMethod(method);
                c.setConnectTimeout(10000);
                c.setReadTimeout(20000);
                c.setRequestProperty("Accept", "application/json");
                if (!token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
                c.setRequestProperty("X-Device", sp.getString("device", ""));
                if (!hw.isEmpty()) c.setRequestProperty("X-Hw", hw);
                if (body != null) {
                    byte[] data = body.toString().getBytes("UTF-8");
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/json");
                    try (OutputStream os = c.getOutputStream()) { os.write(data); }
                }
                code = c.getResponseCode();
                InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String text = in == null ? "" : read(in);
                try { res = new JSONObject(text); } catch (Exception e) { res = new JSONObject(); }
                if (code >= 400) err = res.optString("error", "HTTP " + code);
            } catch (Exception e) {
                err = "Tidak bisa terhubung ke server (" + base + "). Periksa alamat dan koneksi.";
            } finally {
                if (c != null) c.disconnect();
            }
            final JSONObject r = res;
            final String er = err;
            final int cd = code;
            main.post(() -> {
                if (cd == 401 && !token.isEmpty()) Session.onUnauthorized();
                cb.on(er == null ? r : null, er);
            });
        });
    }

    static void get(String path, Cb cb) { call("GET", path, null, cb); }
    static void post(String path, JSONObject body, Cb cb) { call("POST", path, body == null ? new JSONObject() : body, cb); }
    static void put(String path, JSONObject body, Cb cb) { call("PUT", path, body, cb); }
    static void delete(String path, Cb cb) { call("DELETE", path, null, cb); }

    private static String read(InputStream in) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        return out.toString("UTF-8");
    }
}
