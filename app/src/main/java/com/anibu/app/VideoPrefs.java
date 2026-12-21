package com.anibu.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;

/** Player preferences set from Profile menu > Pengaturan Video. */
final class VideoPrefs {
    private VideoPrefs() {}
    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("anibu_playback", Context.MODE_PRIVATE); }

    static final int[] SEEK = {5, 10, 15, 20, 30};
    static final int[] INTRO = {60, 75, 85, 90, 100, 120};
    static final int[] OUTRO = {60, 75, 90, 120, 150};
    static final String[] RESO = {"auto", "1080p", "720p", "480p", "360p"};

    static int seek(Context c) { return sp(c).getInt("seekSecs", 10); }
    static int intro(Context c) { return sp(c).getInt("introSecs", 90); }
    static int outro(Context c) { return sp(c).getInt("outroSecs", 90); }
    static String reso(Context c) { return sp(c).getString("reso", "auto"); }
    static boolean autoServer(Context c) { return sp(c).getBoolean("autoServer", true); }

    private interface Pick { void on(int i); }

    private static void choose(Activity a, String title, String[] labels, int cur, Pick p, Runnable back) {
        new AlertDialog.Builder(a).setTitle(title).setSingleChoiceItems(labels, cur, (d, i) -> { d.dismiss(); p.on(i); back.run(); })
                .setNegativeButton("Batal", (d, w) -> back.run()).show();
    }

    private static int idx(int[] arr, int v) { for (int i = 0; i < arr.length; i++) if (arr[i] == v) return i; return 1; }
    private static String[] secs(int[] arr) { String[] s = new String[arr.length]; for (int i = 0; i < s.length; i++) s[i] = arr[i] + " detik"; return s; }

    static void dialog(final Activity a) {
        final SharedPreferences p = sp(a);
        String[] items = {
                "Ketuk 2x untuk loncat: " + seek(a) + " detik",
                "Lewati intro: " + intro(a) + " detik",
                "Lewati outro: " + outro(a) + " detik sebelum selesai",
                "Resolusi: " + reso(a),
                "Ganti server otomatis jika gagal: " + (autoServer(a) ? "Ya" : "Tidak")};
        final Runnable again = () -> dialog(a);
        new AlertDialog.Builder(a).setTitle("Pengaturan Video").setItems(items, (d, i) -> {
            switch (i) {
                case 0: choose(a, "Loncat saat ketuk 2x", secs(SEEK), idx(SEEK, seek(a)), k -> p.edit().putInt("seekSecs", SEEK[k]).apply(), again); break;
                case 1: choose(a, "Lewati intro (detik dari awal)", secs(INTRO), idx(INTRO, intro(a)), k -> p.edit().putInt("introSecs", INTRO[k]).apply(), again); break;
                case 2: choose(a, "Lewati outro (detik sebelum selesai)", secs(OUTRO), idx(OUTRO, outro(a)), k -> p.edit().putInt("outroSecs", OUTRO[k]).apply(), again); break;
                case 3: { int cur = 0; for (int k = 0; k < RESO.length; k++) if (RESO[k].equals(reso(a))) cur = k;
                    choose(a, "Resolusi utama (kalau tak ada, otomatis pakai yang lain)", RESO, cur, k -> p.edit().putString("reso", RESO[k]).apply(), again); break; }
                default: p.edit().putBoolean("autoServer", !autoServer(a)).apply(); again.run();
            }
        }).setNegativeButton("Tutup", null).show();
    }
}
