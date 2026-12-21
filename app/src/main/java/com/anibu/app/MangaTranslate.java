package com.anibu.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.LruCache;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;

/** Reads the speech bubbles of an English page on the phone (ML Kit OCR), translates them to Indonesian and paints the result over the page. */
final class MangaTranslate {
    private MangaTranslate() {}

    interface Done { void on(Bitmap out); }
    interface Ready { void on(String error); }

    private static Translator tr;
    private static TextRecognizer rec;
    private static boolean ready, loading;
    private static final LruCache<String, Bitmap> cache = new LruCache<>(8);

    static Bitmap cached(String url) { synchronized (cache) { return cache.get(url); } }

    /** Downloads the translation model once (about 30 MB), then calls back. */
    static void ensure(final Ready cb) {
        if (ready) { cb.on(null); return; }
        if (loading) { cb.on("Model sedang diunduh, tunggu sebentar."); return; }
        loading = true;
        try {
            tr = Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.INDONESIAN).build());
            rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            tr.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                    .addOnSuccessListener(v -> { ready = true; loading = false; cb.on(null); })
                    .addOnFailureListener(e -> { loading = false; cb.on("Model terjemahan gagal diunduh. Cek koneksi internet."); });
        } catch (Throwable t) { loading = false; cb.on("Terjemahan tidak tersedia di perangkat ini."); }
    }

    static void page(final String key, final Bitmap src, final Done done) {
        if (!ready || src == null) { done.on(null); return; }
        final Bitmap work = src.copy(Bitmap.Config.ARGB_8888, true);
        if (work == null) { done.on(null); return; }
        rec.process(InputImage.fromBitmap(work, 0)).addOnSuccessListener(text -> {
            final ArrayList<Text.TextBlock> blocks = new ArrayList<>();
            for (Text.TextBlock b : text.getTextBlocks()) {
                String t = b.getText().replace('\n', ' ').trim();
                int letters = 0;
                for (int i = 0; i < t.length(); i++) if (Character.isLetter(t.charAt(i))) letters++;
                if (letters >= 3 && b.getBoundingBox() != null) blocks.add(b);
            }
            if (blocks.isEmpty()) { done.on(null); return; }
            final String[] out = new String[blocks.size()];
            final int[] left = {blocks.size()};
            for (int i = 0; i < blocks.size(); i++) {
                final int k = i;
                String t = blocks.get(i).getText().replace("-\n", "").replace('\n', ' ').trim();
                tr.translate(t.toLowerCase().equals(t) ? t : t.substring(0, 1) + t.substring(1).toLowerCase())
                        .addOnSuccessListener(r -> { out[k] = r; if (--left[0] == 0) finish(key, work, blocks, out, done); })
                        .addOnFailureListener(e -> { out[k] = null; if (--left[0] == 0) finish(key, work, blocks, out, done); });
            }
        }).addOnFailureListener(e -> done.on(null));
    }

    private static void finish(String key, Bitmap bmp, ArrayList<Text.TextBlock> blocks, String[] out, Done done) {
        Canvas c = new Canvas(bmp);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < blocks.size(); i++) {
            if (out[i] == null || out[i].trim().isEmpty()) continue;
            Rect r = new Rect(blocks.get(i).getBoundingBox());
            r.inset(-4, -3);
            r.intersect(0, 0, bmp.getWidth(), bmp.getHeight());
            if (r.width() < 12 || r.height() < 8) continue;
            int bg = edgeColor(bmp, r);
            fill.setColor(bg);
            c.drawRoundRect(new RectF(r), 6, 6, fill);
            boolean light = (Color.red(bg) * 299 + Color.green(bg) * 587 + Color.blue(bg) * 114) / 1000 > 128;
            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setColor(light ? 0xFF111111 : 0xFFF5F5F5);
            tp.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            int w = Math.max(10, r.width() - 6);
            float size = Math.min(40f, Math.max(10f, r.height() / 2f));
            StaticLayout sl = null;
            for (; size >= 8f; size -= 1f) {
                tp.setTextSize(size);
                sl = StaticLayout.Builder.obtain(out[i], 0, out[i].length(), tp, w).setAlignment(Layout.Alignment.ALIGN_CENTER).build();
                if (sl.getHeight() <= r.height() - 2) break;
            }
            if (sl == null) continue;
            c.save();
            c.translate(r.left + 3, r.top + Math.max(0, (r.height() - sl.getHeight()) / 2f));
            sl.draw(c);
            c.restore();
        }
        synchronized (cache) { cache.put(key, bmp); }
        done.on(bmp);
    }

    /** Average colour along the rim of the box: the bubble's own background. */
    private static int edgeColor(Bitmap b, Rect r) {
        long rs = 0, gs = 0, bs = 0; int n = 0;
        int x0 = Math.max(0, r.left - 2), x1 = Math.min(b.getWidth() - 1, r.right + 2), y0 = Math.max(0, r.top - 2), y1 = Math.min(b.getHeight() - 1, r.bottom + 2);
        for (int x = x0; x <= x1; x += 3) for (int y : new int[]{y0, y1}) { int p = b.getPixel(x, y); rs += Color.red(p); gs += Color.green(p); bs += Color.blue(p); n++; }
        for (int y = y0; y <= y1; y += 3) for (int x : new int[]{x0, x1}) { int p = b.getPixel(x, y); rs += Color.red(p); gs += Color.green(p); bs += Color.blue(p); n++; }
        return n == 0 ? Color.WHITE : Color.rgb((int) (rs / n), (int) (gs / n), (int) (bs / n));
    }
}
