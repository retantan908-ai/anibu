package com.anibu.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Per-user chat wallpaper, stored only on this phone. */
final class ChatBg {
    private ChatBg() {}
    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("anibu", Context.MODE_PRIVATE); }
    private static File file(Context c) { return new File(c.getFilesDir(), "chat_bg.jpg"); }

    /** Puts the wallpaper (if any) behind a chat screen. */
    static View wrap(Context c, View content) {
        File f = file(c);
        if (!f.exists()) return content;
        Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
        if (b == null) return content;
        FrameLayout root = new FrameLayout(c);
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageBitmap(b);
        root.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        View dim = new View(c);
        dim.setBackgroundColor(Color.argb(sp(c).getInt("chatBgDim", 45) * 255 / 100, 0, 0, 0));
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        return root;
    }

    private static void save(Context c, Uri u) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(u)) { BitmapFactory.decodeStream(in, null, o); }
        int s = 1;
        if (o.outWidth <= 0) throw new Exception("Gambar tidak bisa dibaca.");
        while (o.outWidth / s > 1280 || o.outHeight / s > 1280) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        Bitmap b;
        try (InputStream in = c.getContentResolver().openInputStream(u)) { b = BitmapFactory.decodeStream(in, null, o); }
        if (b == null) throw new Exception("Gambar tidak bisa dibaca.");
        try (FileOutputStream out = new FileOutputStream(file(c))) { b.compress(Bitmap.CompressFormat.JPEG, 85, out); }
    }

    static void dialog(final Activity a) {
        final int[] dims = {0, 25, 45, 65};
        new AlertDialog.Builder(a).setTitle("Background Chat")
                .setItems(new String[]{"Pilih gambar dari galeri", "Kegelapan: " + sp(a).getInt("chatBgDim", 45) + "%", "Hapus background"}, (d, i) -> {
                    if (i == 0) Upload.pickImage(a, uri -> {
                        Ui.toast(a, "Memproses gambar…");
                        // decoding a big photo on the UI thread froze the app for seconds: do it in the background
                        new Thread(() -> {
                            String msg;
                            try { save(a.getApplicationContext(), uri); msg = "Background chat diganti. Buka ulang halaman chat."; }
                            catch (Throwable e) { msg = e.getMessage() == null ? "Gagal memproses gambar." : e.getMessage(); }
                            final String m = msg;
                            a.runOnUiThread(() -> Ui.toast(a, m));
                        }).start();
                    });
                    else if (i == 1) {
                        String[] l = new String[dims.length];
                        for (int k = 0; k < l.length; k++) l[k] = dims[k] + "%";
                        new AlertDialog.Builder(a).setTitle("Kegelapan background").setItems(l, (d2, k) -> { sp(a).edit().putInt("chatBgDim", dims[k]).apply(); Ui.toast(a, "Tersimpan."); }).show();
                    } else { file(a).delete(); Ui.toast(a, "Background dihapus."); }
                }).setNegativeButton("Tutup", null).show();
    }
}
