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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Talks to the NexaStream server (the Node app that runs on Pterodactyl). Token + address are kept on the phone. */
final class Net {
    /** Put your server here before building (e.g. "http://123.45.67.89:25565"); users can also change it in the app. */
    static final String DEFAULT_BASE = "http://node-free-sgp-2.hostkita.xyz:20026";
    static final String BOOTSTRAP_BASE = "http://node-free-sgp-2.hostkita.xyz:20026";

    interface Cb { void on(JSONObject res, String err); }

    static String base = "", token = "";
    private static SharedPreferences sp;
    private static String hw = "";
    private static volatile boolean configReady;
    private static final List<Runnable> waiting = new ArrayList<>();
    private static final ExecutorService pool = Executors.newFixedThreadPool(3);
    private static final Handler main = new Handler(Looper.getMainLooper());

    private Net() {}

    static Context appCtx;

    static void init(Context c) {
        if (sp != null) return;
        appCtx = c.getApplicationContext();
        sp = c.getApplicationContext().getSharedPreferences("anibu_net", Context.MODE_PRIVATE);
        String def = DEFAULT_BASE;
        if (def.isEmpty()) def = assetBase(c);
        base = sp.getString("base", def);
        if (base.isEmpty()) base = def;
        token = sp.getString("token", "");
        configReady = false;
        pool.execute(() -> loadCentralConfig());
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

    private static void loadCentralConfig() {
        String chosen = "";
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(BOOTSTRAP_BASE + "/public/server-config").openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(10000);
            c.setRequestProperty("Accept", "application/json");
            String raw = read(c.getInputStream());
            JSONObject j = new JSONObject(raw);
            chosen = cleanBase(j.optString("activeServer", ""));
        } catch (Exception ignored) {
            // Use the last known server, or the fixed bootstrap address on first launch.
        } finally { if (c != null) c.disconnect(); }
        synchronized (Net.class) {
            if (!chosen.isEmpty()) {
                base = chosen;
                sp.edit().putString("base", chosen).apply();
            } else if (base == null || base.isEmpty()) {
                base = BOOTSTRAP_BASE;
            }
            configReady = true;
            for (Runnable r : new ArrayList<>(waiting)) pool.execute(r);
            waiting.clear();
        }
    }

    private static String cleanBase(String b) {
        try {
            b = b == null ? "" : b.trim();
            if (b.isEmpty()) return "";
            if (!b.startsWith("http://") && !b.startsWith("https://")) b = "http://" + b;
            while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
            java.net.URI u = new java.net.URI(b);
            if (u.getHost() == null || u.getUserInfo() != null || (u.getRawPath() != null && !u.getRawPath().isEmpty())) return "";
            return b;
        } catch (Exception e) { return ""; }
    }

    static void centralGet(String path, Cb cb) { centralCall("GET", path, null, cb); }
    static void centralPut(String path, JSONObject body, Cb cb) { centralCall("PUT", path, body, cb); }
    static void centralCall(String method, String path, JSONObject body, Cb cb) {
        pool.execute(() -> {
            HttpURLConnection c = null; JSONObject res = null; String err = null;
            try {
                c = (HttpURLConnection) new URL(BOOTSTRAP_BASE + path).openConnection();
                c.setRequestMethod(method); c.setConnectTimeout(10000); c.setReadTimeout(15000);
                c.setRequestProperty("Accept", "application/json");
                if (!token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
                c.setRequestProperty("X-Device", sp.getString("device", ""));
                if (!hw.isEmpty()) c.setRequestProperty("X-Hw", hw);
                if (body != null) {
                    c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json");
                    try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes("UTF-8")); }
                }
                int code = c.getResponseCode();
                InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String raw = in == null ? "" : read(in);
                res = new JSONObject(raw);
                if (code >= 400) err = res.optString("error", "HTTP " + code);
            } catch (Exception e) { err = "Tidak bisa menghubungi server konfigurasi pusat."; }
            finally { if (c != null) c.disconnect(); }
            final JSONObject result = res; final String error = err;
            main.post(() -> cb.on(error == null ? result : null, error));
        });
    }

    static void applyCentralServer(String address) {
        String cleaned = cleanBase(address);
        if (!cleaned.isEmpty()) {
            base = cleaned;
            sp.edit().putString("base", cleaned).apply();
        }
    }

    static boolean hasBase() { return !base.isEmpty(); }

    static void setBase(String b) {
        b = cleanBase(b);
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
        synchronized (Net.class) {
            if (!configReady) { waiting.add(() -> call(method, path, body, cb)); return; }
        }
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

    interface Prog { void on(long sent, long total); }

    /** Streams a local file (video or poster) to the admin upload route; the server returns its /media url. */
    static void uploadFile(final android.content.Context ctx, final android.net.Uri uri, final String kind, final Prog prog, final Cb cb) {
        if (base.isEmpty()) { cb.on(null, "Alamat server belum diisi."); return; }
        new Thread(() -> {
            HttpURLConnection c = null; JSONObject res = null; String err = null;
            try {
                android.content.ContentResolver cr = ctx.getContentResolver();
                String name = "", mime = cr.getType(uri) == null ? "" : cr.getType(uri);
                long total = -1;
                try (android.database.Cursor q = cr.query(uri, null, null, null, null)) {
                    if (q != null && q.moveToFirst()) {
                        int ni = q.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME), si = q.getColumnIndex(android.provider.OpenableColumns.SIZE);
                        if (ni >= 0) name = q.getString(ni) == null ? "" : q.getString(ni);
                        if (si >= 0 && !q.isNull(si)) total = q.getLong(si);
                    }
                } catch (Exception ignored) { }
                String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
                if (ext.isEmpty() || ext.length() > 5) ext = mime.contains("webm") ? "webm" : mime.contains("png") ? "png" : mime.contains("webp") ? "webp" : mime.startsWith("image") ? "jpg" : "mp4";
                c = (HttpURLConnection) new URL(base + "/admin/upload?kind=" + kind + "&ext=" + ext).openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(15000);
                c.setReadTimeout(180000);
                c.setDoOutput(true);
                c.setChunkedStreamingMode(64 * 1024);
                c.setRequestProperty("Content-Type", "application/octet-stream");
                c.setRequestProperty("Accept", "application/json");
                if (!token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
                c.setRequestProperty("X-Device", sp.getString("device", ""));
                if (!hw.isEmpty()) c.setRequestProperty("X-Hw", hw);
                long sent = 0, lastTick = 0;
                try (InputStream in = cr.openInputStream(uri); OutputStream os = c.getOutputStream()) {
                    byte[] buf = new byte[64 * 1024]; int n;
                    while (in != null && (n = in.read(buf)) != -1) {
                        os.write(buf, 0, n); sent += n;
                        if (prog != null && sent - lastTick >= 512 * 1024) { lastTick = sent; final long s2 = sent, t2 = total; main.post(() -> prog.on(s2, t2)); }
                    }
                }
                int code = c.getResponseCode();
                InputStream rin = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String text = rin == null ? "" : read(rin);
                try { res = new JSONObject(text); } catch (Exception e) { res = new JSONObject(); }
                if (code >= 400) err = res.optString("error", "HTTP " + code);
            } catch (Exception e) {
                err = "Upload gagal: " + (e.getMessage() == null ? "koneksi terputus" : e.getMessage());
            } finally { if (c != null) c.disconnect(); }
            final JSONObject r = res; final String er = err;
            main.post(() -> cb.on(er == null ? r : null, er));
        }).start();
    }

    static String absMedia(String u) { return u != null && u.startsWith("/media/") ? base + u : u; }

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
