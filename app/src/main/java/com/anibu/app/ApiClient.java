package com.anibu.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * One shared client. API calls and image downloads use SEPARATE thread pools: before this change
 * a screen full of posters could keep every worker busy and the catalog request waited behind them.
 */
public class ApiClient {
    /** Tried in order; the one that last worked is tried first. */
    public static final String[] BASES = {
            "https://rest-api-anime-muehehehe.vercel.app",
            "http://node-free-sgp-5.hostkita.xyz:20573"};
    private volatile int preferred = 0;
    public static final String USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/124.0.0.0 Mobile Safari/537.36 Anibu/0.4";

    private static final ApiClient INSTANCE = new ApiClient();

    public static ApiClient shared() { return INSTANCE; }

    private final ExecutorService apiPool = Executors.newFixedThreadPool(3);
    private final ExecutorService imagePool = Executors.newFixedThreadPool(4);
    private final ExecutorService externalPool = Executors.newFixedThreadPool(2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final HashMap<String, Object[]> jsonCache = new HashMap<>();
    private final LruCache<String, Bitmap> images = new LruCache<String, Bitmap>(32 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };

    public interface JsonCallback { void onResult(JSONObject result, Exception error); }
    public interface ImageCallback { void onImage(Bitmap bitmap); }

    public void get(String path, JsonCallback callback) { get(path, 0, callback); }

    /** GET [path]; when [ttlMs] > 0 a fresh in-memory copy is returned without hitting the network. */
    public void get(final String path, final long ttlMs, final JsonCallback callback) {
        if (path.startsWith("/api/series/nx-") || path.startsWith("/api/episode/nx-") || path.startsWith("/api/url/nx-")) {   // admin-made anime live on our own server
            String custom = path.startsWith("/api/series/") ? "/anime/series/" + path.substring("/api/series/".length())
                    : "/anime/episode/" + path.substring(path.indexOf("nx-"));
            Net.get(custom, new Net.Cb() { @Override public void on(JSONObject res, String err) {
                if (res == null) callback.onResult(null, new IllegalStateException(err == null ? "Gagal memuat." : err)); else callback.onResult(res, null);
            } });
            return;
        }
        if (path.startsWith("/api/episode/fm-")) {   // film trailer from the Free Movie DB: one direct MP4, no network lookup needed
            final String id = path.substring("/api/episode/fm-".length()).replaceAll("[^A-Za-z0-9]", "");
            main.post(new Runnable() { @Override public void run() {
                try {
                    JSONObject vd = new JSONObject().put("provide", "Trailer").put("reso", "720p").put("data", "https://imdb.iamidiotareyoutoo.com/media/" + id);
                    JSONObject st = new JSONObject().put("reso", "720p").put("video_data", new org.json.JSONArray().put(vd));
                    callback.onResult(new JSONObject().put("data", new JSONObject().put("stream", new org.json.JSONArray().put(st))), null);
                } catch (Exception e) { callback.onResult(null, e); }
            } });
            return;
        }
        if (ttlMs > 0) {
            Object[] hit;
            synchronized (jsonCache) { hit = jsonCache.get(path); }
            if (hit != null && System.currentTimeMillis() - (Long) hit[0] < ttlMs) {
                final JSONObject cached = (JSONObject) hit[1];
                main.post(new Runnable() { @Override public void run() { callback.onResult(Catalog.scrub(cached), null); } });
                return;
            }
        }
        apiPool.execute(new Runnable() {
            @Override public void run() {
                Exception last = null;
                for (int n = 0; n < BASES.length; n++) {
                    int bi = (preferred + n) % BASES.length;
                    HttpURLConnection connection = null;
                    try {
                        connection = (HttpURLConnection) new URL(BASES[bi] + path).openConnection();
                        connection.setRequestMethod("GET");
                        connection.setConnectTimeout(10000);
                        connection.setReadTimeout(20000);
                        connection.setInstanceFollowRedirects(true);
                        connection.setRequestProperty("Accept", "application/json");
                        connection.setRequestProperty("User-Agent", USER_AGENT);
                        int code = connection.getResponseCode();
                        InputStream stream = code >= 200 && code < 400
                                ? connection.getInputStream() : connection.getErrorStream();
                        if (stream == null) throw new IllegalStateException("API tidak mengirim response (HTTP " + code + ").");
                        String body = readAll(stream);
                        if (code < 200 || code >= 400) {
                            String snip = body.length() > 160 ? body.substring(0, 160) : body;
                            throw new IllegalStateException("HTTP " + code + ": " + snip);
                        }
                        final JSONObject json = body.trim().startsWith("[")
                                ? new JSONObject().put("data", new org.json.JSONArray(body)) : new JSONObject(body);
                        preferred = bi;
                        if (ttlMs > 0) synchronized (jsonCache) {
                            jsonCache.put(path, new Object[]{System.currentTimeMillis(), json});
                        }
                        main.post(new Runnable() { @Override public void run() { callback.onResult(Catalog.scrub(json), null); } });
                        return;
                    } catch (Exception error) {
                        last = error;
                    } finally {
                        if (connection != null) connection.disconnect();
                    }
                }
                final Exception fail = last;
                main.post(new Runnable() { @Override public void run() { callback.onResult(null, fail); } });
            }
        });
    }

    private static java.io.File externalCacheFile(String key) {
        try {
            if (Net.appCtx == null) return null;
            byte[] hash = java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes("UTF-8"));
            StringBuilder name = new StringBuilder();
            for (byte b : hash) name.append(String.format("%02x", b));
            java.io.File dir = new java.io.File(Net.appCtx.getCacheDir(), "sansekai-json");
            if (!dir.exists()) dir.mkdirs();
            return new java.io.File(dir, name.toString() + ".json");
        } catch (Exception e) { return null; }
    }

    private static JSONObject readExternalDisk(String key, long ttlMs) {
        try {
            java.io.File f = externalCacheFile(key);
            if (f == null || !f.isFile() || System.currentTimeMillis() - f.lastModified() > ttlMs) return null;
            byte[] data = new byte[(int) f.length()];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int off = 0, n;
                while (off < data.length && (n = in.read(data, off, data.length - off)) > 0) off += n;
            }
            f.setLastModified(System.currentTimeMillis());
            return new JSONObject(new String(data, "UTF-8"));
        } catch (Exception e) { return null; }
    }

    private static void writeExternalDisk(String key, JSONObject json) {
        try {
            java.io.File f = externalCacheFile(key);
            if (f == null) return;
            java.io.File tmp = new java.io.File(f.getPath() + ".tmp");
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(tmp)) {
                out.write(json.toString().getBytes("UTF-8"));
            }
            if (!tmp.renameTo(f)) { tmp.delete(); }
            java.io.File[] files = f.getParentFile().listFiles();
            if (files != null && files.length > 80) {
                java.util.Arrays.sort(files, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
                for (int i = 0; i < files.length - 60; i++) files[i].delete();
            }
        } catch (Exception ignored) { }
    }

    /** Public Sansekai catalog API. Uses memory + private disk cache to avoid repeat quota usage across launches. */
    public void getExternal(final String baseUrl, final String path, final long ttlMs, final JsonCallback callback) {
        final String cacheKey = "external:" + baseUrl + path;
        if (ttlMs > 0) {
            Object[] hit;
            synchronized (jsonCache) { hit = jsonCache.get(cacheKey); }
            if (hit != null && System.currentTimeMillis() - (Long) hit[0] < ttlMs) {
                final JSONObject cached = (JSONObject) hit[1];
                main.post(() -> callback.onResult(cached, null));
                return;
            }
            final JSONObject disk = readExternalDisk(cacheKey, ttlMs);
            if (disk != null) {
                synchronized (jsonCache) { jsonCache.put(cacheKey, new Object[]{System.currentTimeMillis(), disk}); }
                main.post(() -> callback.onResult(disk, null));
                return;
            }
        }
        externalPool.execute(() -> {
            HttpURLConnection connection = null;
            try {
                String cleanBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
                connection = (HttpURLConnection) new URL(cleanBase + path).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(7000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Accept", baseUrl.contains("kitsu.io") ? "application/vnd.api+json" : "application/json");
                connection.setRequestProperty("User-Agent", USER_AGENT);
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                if (stream == null) throw new IllegalStateException("API tidak mengirim response (HTTP " + code + ").");
                String body = readAll(stream);
                if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code + ": " + body.substring(0, Math.min(160, body.length())));
                final JSONObject json = body.trim().startsWith("[")
                        ? new JSONObject().put("data", new org.json.JSONArray(body)) : new JSONObject(body);
                if (ttlMs > 0) {
                    synchronized (jsonCache) { jsonCache.put(cacheKey, new Object[]{System.currentTimeMillis(), json}); }
                    writeExternalDisk(cacheKey, json);
                }
                main.post(() -> callback.onResult(json, null));
            } catch (Exception e) {
                final Exception error = e;
                main.post(() -> callback.onResult(null, error));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static String readAll(InputStream in) throws java.io.IOException {
        StringBuilder sb = new StringBuilder();
        try (Reader r = new InputStreamReader(in, "UTF-8")) {
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) != -1) sb.append(buf, 0, n);
        }
        return sb.toString();
    }

    public void loadImage(String url, ImageCallback callback) { loadImage(url, 480, callback); }

    /** Decode no larger than needed for [reqWidth] pixels so lists stay light on memory. */
    public void loadImage(final String imageUrl, final int reqWidthIn, final ImageCallback callback) {
        final int reqWidth = reqWidthIn <= 0 ? 480 : reqWidthIn;
        final String key = imageUrl + "#" + reqWidth;
        Bitmap cached = images.get(key);
        if (cached != null) { callback.onImage(cached); return; }
        imagePool.execute(new Runnable() {
            @Override public void run() {
                String https = imageUrl.startsWith("http://") ? "https://" + imageUrl.substring(7) : imageUrl;
                byte[] data = diskGet(imageUrl);   // stickers, avatars and posters survive memory trims and restarts
                if (data == null) {
                    data = download(https);
                    if (data == null && !https.equals(imageUrl)) data = download(imageUrl);
                    if (data != null) diskPut(imageUrl, data);
                }
                Bitmap bmp = null;
                if (data != null) {
                    try {
                        BitmapFactory.Options o = new BitmapFactory.Options();
                        o.inJustDecodeBounds = true;
                        BitmapFactory.decodeByteArray(data, 0, data.length, o);
                        int sample = 1;
                        while (o.outWidth / (sample * 2) >= reqWidth) sample *= 2;
                        BitmapFactory.Options d = new BitmapFactory.Options();
                        d.inSampleSize = sample;
                        bmp = BitmapFactory.decodeByteArray(data, 0, data.length, d);
                    } catch (Throwable ignored) {
                        // A broken poster must never break browsing.
                    }
                }
                final Bitmap result = bmp;
                if (result != null) images.put(key, result);
                main.post(new Runnable() { @Override public void run() { callback.onImage(result); } });
            }
        });
    }

    private static java.io.File diskFile(String url) {
        try {
            java.io.File dir = new java.io.File(Net.appCtx.getCacheDir(), "img");
            if (!dir.exists()) dir.mkdirs();
            byte[] h = java.security.MessageDigest.getInstance("SHA-1").digest(url.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return new java.io.File(dir, sb.toString());
        } catch (Throwable t) { return null; }
    }

    private static byte[] diskGet(String url) {
        try {
            java.io.File f = diskFile(url);
            if (f == null || !f.exists() || f.length() == 0) return null;
            byte[] d = new byte[(int) f.length()];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int off = 0, n;
                while (off < d.length && (n = in.read(d, off, d.length - off)) > 0) off += n;
            }
            f.setLastModified(System.currentTimeMillis());
            return d;
        } catch (Throwable t) { return null; }
    }

    private static void diskPut(String url, byte[] data) {
        try {
            java.io.File f = diskFile(url);
            if (f == null) return;
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) { out.write(data); }
            java.io.File[] all = f.getParentFile().listFiles();   // keep the folder under ~120 MB, dropping the least recently used
            if (all != null && all.length > 600) {
                java.util.Arrays.sort(all, (x, y) -> Long.compare(x.lastModified(), y.lastModified()));
                for (int i = 0; i < 150; i++) all[i].delete();
            }
        } catch (Throwable ignored) { }
    }

    private static byte[] download(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", USER_AGENT);
            if (c.getResponseCode() != 200) return null;
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n, total = 0;
                while ((n = in.read(buf)) != -1) {
                    total += n;
                    if (total > 8 * 1024 * 1024) return null;
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
