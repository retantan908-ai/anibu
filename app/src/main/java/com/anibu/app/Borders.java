package com.anibu.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.ImageDecoder;
import android.os.Build;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

/**
 * Avatar borders live in app/src/main/assets/borders/. "free_*" files are open to everybody,
 * every other file must be granted by an admin (users/{uid}.ownedBorders). GIF/WebP animate on Android 9+.
 */
final class Borders {
    private static ArrayList<String> cached;

    private Borders() {}

    static ArrayList<String> list(Context c) {
        if (cached != null) return cached;
        ArrayList<String> out = new ArrayList<>();
        try {
            String[] files = c.getAssets().list("borders");
            if (files != null) {
                Arrays.sort(files);
                for (String f : files) {
                    String l = f.toLowerCase(Locale.ROOT);
                    if (l.endsWith(".png") || l.endsWith(".gif") || l.endsWith(".webp") || l.endsWith(".jpg")) out.add(f);
                }
            }
        } catch (Exception ignored) {
            // no border folder = no borders
        }
        for (String n : FxBorder.NAMES) out.add(n + ".fx");
        cached = out;
        return out;
    }

    static boolean exists(Context c, String file) { return file != null && !file.isEmpty() && list(c).contains(file); }

    static boolean isFree(String file) { return file.startsWith("free_"); }

    static String label(String file) {
        String n = file;
        int dot = n.lastIndexOf('.');
        if (dot > 0) n = n.substring(0, dot);
        if (file.endsWith(".fx")) n = n.replace("free_", "").replace("mythic_", "Mythic ") + " ✦";
        if (n.startsWith("free_")) n = n.substring(5);
        n = n.replace('_', ' ').replace('-', ' ').trim();
        return n.isEmpty() ? file : n.substring(0, 1).toUpperCase(Locale.ROOT) + n.substring(1);
    }

    /** A fresh drawable per call (animated drawables cannot be shared between views). */
    static Drawable load(Context c, String file) {
        if (file != null && file.endsWith(".fx")) return new FxBorder(file);
        try {
            if (Build.VERSION.SDK_INT >= 28) return Api28.load(c, file);
            InputStream in = c.getAssets().open("borders/" + file);
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 1;
                Bitmap b = BitmapFactory.decodeStream(in, null, o);
                return b == null ? null : new BitmapDrawable(c.getResources(), b);
            } finally {
                in.close();
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private static final class Api28 {
        static Drawable load(Context c, String file) throws Exception {
            ImageDecoder.Source src = ImageDecoder.createSource(c.getAssets(), "borders/" + file);
            Drawable d = ImageDecoder.decodeDrawable(src, new ImageDecoder.OnHeaderDecodedListener() {
                @Override public void onHeaderDecoded(ImageDecoder decoder, ImageDecoder.ImageInfo info, ImageDecoder.Source source) {
                    int w = info.getSize().getWidth();
                    if (w > 400) decoder.setTargetSampleSize(Math.max(1, w / 400));
                }
            });
            if (d instanceof AnimatedImageDrawable) {
                AnimatedImageDrawable a = (AnimatedImageDrawable) d;
                a.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
                a.start();
            }
            return d;
        }
    }
}
