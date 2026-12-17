package com.anibu.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Base64;
import android.util.LruCache;


import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Public profile mirror (profiles/{uid}: username, photo, border, clanTag, verified) so chat and
 * comments can show other people's avatars without exposing their private user document.
 * Photos are small JPEGs stored as base64 text, and sent to the NexaStream server.
 */
final class Profiles {
    static final class Prof {
        String username = "", photo = "", border = "", clanTag = "", bf = "", badge = "", fx = "";
        boolean verified;
    }

    interface Cb { void on(Prof p); }
    interface Done { void done(boolean ok, String message); }

    static final int MAX_B64 = 55000;
    private static final HashMap<String, Prof> cache = new HashMap<>();
    private static final HashMap<String, ArrayList<Cb>> waiters = new HashMap<>();
    private static final LruCache<String, Bitmap> bitmaps = new LruCache<>(40);

    private Profiles() {}

    static Prof peek(String uid) { return cache.get(uid); }

    static void put(String uid, Prof p) { cache.put(uid, p); }

    static Prof from(JSONObject o) {
        Prof p = new Prof();
        if (o == null) return p;
        p.username = o.optString("username");
        p.photo = o.optString("photo");
        p.border = o.optString("border");
        p.clanTag = o.optString("clanTag");
        p.verified = o.optBoolean("verified");
        p.bf = o.optString("bf");
        p.badge = o.optString("badge");
        p.fx = o.optString("fx");
        return p;
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static boolean flushQueued;

    /** Public profiles are fetched in one batch (a short moment after the first request). */
    static void get(final String uid, Cb cb) {
        Prof hit = cache.get(uid);
        if (hit != null) { cb.on(hit); return; }
        if (uid == null || uid.isEmpty()) return;
        ArrayList<Cb> w = waiters.get(uid);
        if (w == null) { w = new ArrayList<>(); waiters.put(uid, w); }
        w.add(cb);
        if (flushQueued) return;
        flushQueued = true;
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            flushQueued = false;
            final ArrayList<String> ids = new ArrayList<>(waiters.keySet());
            if (ids.isEmpty()) return;
            Net.get("/profiles?ids=" + android.net.Uri.encode(android.text.TextUtils.join(",", ids)), (res, err) -> {
                JSONObject map = res == null ? null : res.optJSONObject("profiles");
                for (String id : ids) {
                    Prof p = from(map == null ? null : map.optJSONObject(id));
                    if (map != null) cache.put(id, p);
                    ArrayList<Cb> list = waiters.remove(id);
                    if (list != null) for (Cb c : list) c.on(p);
                }
            });
        }, 60);
    }

    static Bitmap photoBitmap(String b64) {
        if (b64 == null || b64.isEmpty()) return null;
        String key = b64.length() + ":" + b64.hashCode();
        Bitmap b = bitmaps.get(key);
        if (b != null) return b;
        try {
            byte[] raw = Base64.decode(b64, Base64.DEFAULT);
            b = BitmapFactory.decodeByteArray(raw, 0, raw.length);
            if (b != null) bitmaps.put(key, b);
        } catch (Throwable ignored) {
            // corrupted photo: fall back to initials
        }
        return b;
    }

    /** Centre-crop to a square, 192px, JPEG; returns base64 or throws with a readable message. */
    static String encodePhoto(Context c, Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 384) sample *= 2;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        Bitmap src;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            src = BitmapFactory.decodeStream(in, null, o);
        }
        if (src == null) throw new IllegalStateException("File bukan gambar yang valid.");
        int rotate = 0;
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                int ori = new android.media.ExifInterface(in).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL);
                if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_90) rotate = 90;
                else if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_180) rotate = 180;
                else if (ori == android.media.ExifInterface.ORIENTATION_ROTATE_270) rotate = 270;
            } catch (Exception ignored) {
                // no EXIF: keep as is
            }
        }
        int side = Math.min(src.getWidth(), src.getHeight());
        Matrix m = new Matrix();
        float scale = 192f / side;
        m.postScale(scale, scale);
        if (rotate != 0) m.postRotate(rotate, 96, 96);
        Bitmap square = Bitmap.createBitmap(src, (src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side, m, true);
        for (int q = 82; q >= 40; q -= 14) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            square.compress(Bitmap.CompressFormat.JPEG, q, bo);
            String b64 = Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP);
            if (b64.length() <= MAX_B64) return b64;
        }
        throw new IllegalStateException("Foto terlalu besar. Pilih foto lain.");
    }

    /** Save name / bio / border (and optionally a new photo) to the server. */
    static void saveOwn(Map<String, Object> userPatch, String photo, final Done cb) {
        if (!Session.loggedIn()) { cb.done(false, "Belum masuk."); return; }
        JSONObject body = new JSONObject();
        try {
            for (Map.Entry<String, Object> e : userPatch.entrySet()) body.put(e.getKey(), e.getValue());
            if (photo != null) body.put("photo", photo);
        } catch (Exception e) { cb.done(false, "Data tidak valid."); return; }
        Net.put("/me", body, (res, err) -> {
            if (err != null || res == null) { cb.done(false, err); return; }
            Session.apply(res.optJSONObject("user"), true);
            cb.done(true, "Tersimpan.");
        });
    }

    static void afterClanChange(String tag) {
        Prof p = cache.get(Session.uid());
        if (p != null) p.clanTag = tag;
    }
}
