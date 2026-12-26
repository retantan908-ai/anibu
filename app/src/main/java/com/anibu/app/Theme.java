package com.anibu.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

/** App theme: the default black-and-white comic look, or the blue theme (Premium only). */
final class Theme {
    private Theme() {}

    static boolean blue;
    static final int NOVA_ACCENT = 0xFF14B8A6, NOVA_BORDER = 0xFF2DD4BF;
    static final int ACCENT = 0xFF2E7BE6, ACCENT_LIGHT = 0xFF6DB3FF, BORDER = 0xFF3E7BD6;

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("anibu", Context.MODE_PRIVATE); }

    /** Call as early as possible (before any view is built). */
    static void init(Context c) {
        blue = prefs(c).getBoolean(key(c), false);
        applyPalette();
    }

    /** The choice is kept per account, so switching accounts brings back each account's own theme. */
    private static String key(Context c) {
        String uid = Session.me != null ? Session.me.uid : "";
        if (uid == null || uid.isEmpty()) uid = prefs(c).getString("themeUid", "");
        else prefs(c).edit().putString("themeUid", uid).apply();
        return "themeBlue_" + uid;
    }

    static boolean allowed() { return Session.me != null && (Session.me.premium || Session.isStaff()); }

    static void set(Activity a, boolean on) {
        blue = on;
        prefs(a).edit().putBoolean(key(a), on).apply();
        applyPalette();
        a.recreate();
    }

    /** A free account that still has the blue theme saved (premium ran out) goes back to the default look. */
    static void enforce(Activity a) {
        if (Session.me == null) return;
        boolean saved = prefs(a).getBoolean(key(a), false) && allowed();
        if (saved != blue) { set(a, saved); }
        else if (blue && !allowed()) set(a, false);
    }

    static void applyPalette() {
        if (blue) {
            Ui.BG = 0xFF061230; Ui.PANEL = 0xFF0B1D42; Ui.PANEL_2 = 0xFF12295A; Ui.PURPLE = 0xFF6DB3FF; Ui.PURPLE_DEEP = 0xFF1E4A94;
            Ui.LAVENDER = 0xFFDCEBFF; Ui.MUTED = 0xFF9DB4D8; Ui.GOLD = 0xFF9CCBFF; Ui.STROKE = BORDER;
        } else {
            Ui.BG = 0xFF03100F; Ui.PANEL = 0xFF0A1C1C; Ui.PANEL_2 = 0xFF112A2A; Ui.PURPLE = 0xFF5EEAD4; Ui.PURPLE_DEEP = 0xFF0F766E;
            Ui.LAVENDER = 0xFFE6FFFA; Ui.MUTED = 0xFF9CC4BE; Ui.GOLD = 0xFFFFC857; Ui.STROKE = NOVA_BORDER;
        }
    }

    private static boolean neutral(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 24;
    }

    private static int lum(int c) { return (((c >> 16) & 255) + ((c >> 8) & 255) + (c & 255)) / 3; }

    private static int tint(int c) {
        int a = c >>> 24, v = lum(c);
        float t = v / 255f;
        int r = Math.round(v * 0.62f), g = Math.round(v * 0.78f + 6 * (1 - t)), b = Math.min(255, Math.round(v * 0.95f + 40 * (1 - t)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int tintNova(int c) {
        int a = c >>> 24, v = lum(c);
        float t = v / 255f;
        int r = Math.round(v * 0.66f + 4 * (1 - t)), g = Math.min(255, Math.round(v * 0.98f + 26 * (1 - t))), b = Math.min(255, Math.round(v * 0.94f + 24 * (1 - t)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Fill colour: white buttons/papers become the accent, greys become deep indigo. */
    static int fill(int c) {
        if (!neutral(c)) return c;
        int a = c >>> 24, v = lum(c);
        if (v >= 235) return a >= 0xCC ? (blue ? ACCENT : NOVA_ACCENT) : c;
        return blue ? tint(c) : tintNova(c);
    }

    /** Text colour: near-black ink turns white, greys turn blue-grey, white stays. */
    static int text(int c) {
        if (!neutral(c)) return c;
        int v = lum(c);
        if (v < 60) return (c & 0xFF000000) | 0x00FFFFFF;
        if (v >= 235) return c;
        float k = (v - 60) / 175f;
        int r = Math.round(120 + 85 * k), g = Math.round(150 + 72 * k), b = Math.round(200 + 45 * k);
        if (!blue) { r = Math.round(140 + 85 * k); g = Math.round(185 + 55 * k); b = Math.round(178 + 60 * k); }
        return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** Stroke colour: every white/black comic outline becomes a soft blue border. */
    static int stroke(int c) {
        if (!neutral(c)) return c;
        int v = lum(c);
        int a = c >>> 24;
        if (v >= 120 || v < 40) return (a << 24) | ((blue ? BORDER : NOVA_BORDER) & 0xFFFFFF);
        return blue ? tint(c) : tintNova(c);
    }
}
