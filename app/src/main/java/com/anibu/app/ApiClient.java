package com.anibu.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.util.LruCache;

public class ApiClient {
    // API host is the documentation host supplied for Anibu.
    // Keep this as a public catalog API only; no cookies or private session data are sent.
    public static final String BASE_URL = "https://www.sankavollerei.web.id";
    private final ExecutorService network = Executors.newFixedThreadPool(2);
    private final LruCache<String, Bitmap> imageCache = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };
    private final Handler main = new Handler(Looper.getMainLooper());

    public interface JsonCallback {
        void onResult(JSONObject result, Exception error);
    }

    public void get(String path, JsonCallback callback) {
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(BASE_URL + path);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent", "Anibu-Android/0.1");
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 400
                        ? connection.getInputStream() : connection.getErrorStream();
                if (stream == null) throw new IllegalStateException("API tidak mengirim response.");
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                if (code < 200 || code >= 400) {
                    throw new IllegalStateException("HTTP " + code + ": " + body);
                }
                JSONObject json = new JSONObject(body.toString());
                main.post(() -> callback.onResult(json, null));
            } catch (Exception error) {
                main.post(() -> callback.onResult(null, error));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    public void loadImage(String imageUrl, ImageCallback callback) {
        Bitmap cached = imageCache.get(imageUrl);
        if (cached != null) { callback.onImage(cached); return; }
        network.execute(() -> {
            Bitmap bitmap = null;
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(imageUrl).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(12000);
                connection.setInstanceFollowRedirects(true);
                try (InputStream input = connection.getInputStream()) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = 2;
                    options.inPreferredConfig = Bitmap.Config.RGB_565;
                    bitmap = BitmapFactory.decodeStream(input, null, options);
                }
            } catch (Exception ignored) {
                // A missing poster should not stop catalog browsing.
            } finally {
                if (connection != null) connection.disconnect();
            }
            Bitmap result = bitmap;
            if (result != null) imageCache.put(imageUrl, result);
            main.post(() -> callback.onImage(result));
        });
    }

    public interface ImageCallback {
        void onImage(Bitmap bitmap);
    }
}
