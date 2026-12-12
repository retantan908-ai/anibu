package com.anibu.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Base64;
import android.util.LruCache;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Public profile mirror (profiles/{uid}: username, photo, border, clanTag, verified) so chat and
 * comments can show other people's avatars without exposing their private user document.
 * Photos are small JPEGs stored as base64 text, so no paid Firebase Storage is needed.
 */
final class Profiles {
    static final class Prof {
        String username = "", photo = "", border = "", clanTag = "";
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

    static Prof from(DocumentSnapshot s) {
        Prof p = new Prof();
        if (s == null || !s.exists()) return p;
        p.username = nz(s.getString("username"));
        p.photo = nz(s.getString("photo"));
        p.border = nz(s.getString("border"));
        p.clanTag = nz(s.getString("clanTag"));
        p.verified = Boolean.TRUE.equals(s.getBoolean("verified"));
        return p;
    }

    private static String nz(String s) { return s == null ? "" : s; }

    static void get(final String uid, Cb cb) {
        Prof hit = cache.get(uid);
        if (hit != null) { cb.on(hit); return; }
        if (!Session.available || uid == null || uid.isEmpty()) return;
        ArrayList<Cb> w = waiters.get(uid);
        if (w != null) { w.add(cb); return; }
        w = new ArrayList<>();
        w.add(cb);
        waiters.put(uid, w);
        Session.db.collection("profiles").document(uid).get().addOnCompleteListener(t -> {
            Prof p = t.isSuccessful() ? from(t.getResult()) : new Prof();
            cache.put(uid, p);
            ArrayList<Cb> list = waiters.remove(uid);
            if (list != null) for (Cb c : list) c.on(p);
        });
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

    /**
     * Save changes to my private user doc and the public profile mirror in one batch.
     * [userPatch] may hold bio / username / border; [photo] null = keep the current photo.
     */
    static void saveOwn(Map<String, Object> userPatch, String photo, final Done cb) {
        Session.Profile me = Session.me;
        if (!Session.available || !Session.loggedIn() || me == null) { cb.done(false, "Belum masuk."); return; }
        String uid = me.uid;
        String username = userPatch.containsKey("username") ? String.valueOf(userPatch.get("username")) : me.username;
        String border = userPatch.containsKey("border") ? String.valueOf(userPatch.get("border")) : me.border;
        String newPhoto = photo != null ? photo : Session.photo;
        Map<String, Object> pub = new HashMap<>();
        pub.put("username", username);
        pub.put("photo", newPhoto);
        pub.put("border", border);
        pub.put("clanTag", me.clanTag);
        pub.put("verified", me.verified);
        WriteBatch b = Session.db.batch();
        if (!userPatch.isEmpty()) b.update(Session.db.collection("users").document(uid), userPatch);
        b.set(Session.db.collection("profiles").document(uid), pub, SetOptions.merge());
        b.commit().addOnCompleteListener(t -> {
            if (t.isSuccessful()) {
                Prof p = new Prof();
                p.username = username;
                p.photo = newPhoto;
                p.border = border;
                p.clanTag = me.clanTag;
                p.verified = me.verified;
                cache.put(uid, p);
                Session.photo = newPhoto;
                cb.done(true, "Tersimpan.");
            } else {
                cb.done(false, t.getException() == null ? "Gagal menyimpan." : t.getException().getMessage());
            }
        });
    }

    /** Adds "set my clanTag" (private doc + public mirror) to [b]; commit it yourself. tag "" = leave. */
    static void clanOps(WriteBatch b, String tag) {
        Session.Profile me = Session.me;
        b.update(Session.db.collection("users").document(me.uid), "clanTag", tag);
        Map<String, Object> pub = new HashMap<>();
        pub.put("username", me.username);
        pub.put("photo", Session.photo);
        pub.put("border", me.border);
        pub.put("clanTag", tag);
        pub.put("verified", me.verified);
        b.set(Session.db.collection("profiles").document(me.uid), pub, SetOptions.merge());
    }

    static void afterClanChange(String tag) {
        Prof p = cache.get(Session.uid());
        if (p != null) p.clanTag = tag;
    }

    /** Make sure the public mirror exists and matches the private doc (first login after the update). */
    static void syncIfNeeded(Prof current) {
        Session.Profile me = Session.me;
        if (me == null || !Session.available) return;
        if (me.username.equals(current.username) && me.border.equals(current.border)
                && me.clanTag.equals(current.clanTag) && me.verified == current.verified && Session.photoKnown) return;
        Map<String, Object> pub = new HashMap<>();
        pub.put("username", me.username);
        pub.put("photo", current.photo);
        pub.put("border", me.border);
        pub.put("clanTag", me.clanTag);
        pub.put("verified", me.verified);
        Session.db.collection("profiles").document(me.uid).set(pub, SetOptions.merge());
    }
}
