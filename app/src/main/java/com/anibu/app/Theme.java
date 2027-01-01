package com.anibu.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

/** App theme: the default black-and-white comic look, or the blue theme (Premium only). */
final class Theme {
    private Theme() {}

    static boolean blue;
    static int NOVA_ACCENT = 0xFF14B8A6, NOVA_BORDER = 0xFF2DD4BF;

    /** Colour set of the default (non-blue) look. Several presets, chosen in the profile menu. */
    static final class Pal {
        final String name;
        final int accent, border, light, muted, panel, panel2, deep, gold, bgTop, bgBot, blob1, blob2, blob3, glassA, glassB, glow;
        final int[] btn, spark, shimmer;
        final float[] k;
        final int[] tx;
        Pal(String name, int accent, int border, int light, int muted, int panel, int panel2, int deep, int gold, int bgTop, int bgBot,
            int blob1, int blob2, int blob3, int glassA, int glassB, int glow, int[] btn, int[] spark, int[] shimmer, float[] k, int[] tx) {
            this.name = name; this.accent = accent; this.border = border; this.light = light; this.muted = muted; this.panel = panel; this.panel2 = panel2;
            this.deep = deep; this.gold = gold; this.bgTop = bgTop; this.bgBot = bgBot; this.blob1 = blob1; this.blob2 = blob2; this.blob3 = blob3;
            this.glassA = glassA; this.glassB = glassB; this.glow = glow; this.btn = btn; this.spark = spark; this.shimmer = shimmer; this.k = k; this.tx = tx;
        }
    }

    static final Pal[] LOOKS = {
        new Pal("Aurora Warna-warni", 0xFF38BDF8, 0xFF38BDF8, 0xFFE3F2FF, 0xFFA3B8D8, 0xFF0B1630, 0xFF132447, 0xFF1D4E89, 0xFFFFC857, 0xFF0A1536, 0xFF02060F,
            0x5538BDF8, 0x44F472B6, 0x22FACC15, 0xE60F2040, 0xE6081228, 0xFF38BDF8,
            new int[]{0xFF06B6D4, 0xFF3B82F6, 0xFFF472B6}, new int[]{0xFF7DD3FC, 0xFFF9A8D4, 0xFFFDE68A, 0xFF86EFAC, 0xFFFFFFFF},
            new int[]{0xFFFFFFFF, 0xFF7DD3FC, 0xFFF9A8D4, 0xFFFDE68A}, new float[]{0.66f, 0.80f, 1.0f, 6, 10, 36}, new int[]{150, 165, 205, 80, 70, 45}),
        new Pal("Tosca", 0xFF14B8A6, 0xFF2DD4BF, 0xFFE6FFFA, 0xFF9CC4BE, 0xFF0A1C1C, 0xFF112A2A, 0xFF0F766E, 0xFFFFC857, 0xFF05211F, 0xFF010807,
            0x5510B981, 0x44F59E0B, 0x2206B6D4, 0xE6113030, 0xE6071A1A, 0xFF14B8A6,
            new int[]{0xFF10B981, 0xFF14B8A6, 0xFF06B6D4}, new int[]{0xFF5EEAD4, 0xFF67E8F9, 0xFFFDE68A, 0xFFFFC857, 0xFFFFFFFF},
            new int[]{0xFFFFFFFF, 0xFF99F6E4, 0xFF67E8F9, 0xFFFFD98A}, new float[]{0.66f, 0.98f, 0.94f, 4, 26, 24}, new int[]{140, 185, 178, 85, 55, 60}),
        new Pal("Nebula", 0xFF8B5CF6, 0xFF7C6CFF, 0xFFEDE9FE, 0xFFA9A3D6, 0xFF120C2B, 0xFF1D1342, 0xFF5B3FD0, 0xFFFFD36E, 0xFF0C0626, 0xFF04020E,
            0x558B5CF6, 0x44E0449C, 0x2230B8F0, 0xE61F1547, 0xE60E0928, 0xFF8B5CF6,
            new int[]{0xFF8B5CF6, 0xFFC04BE8, 0xFFEC4899}, new int[]{0xFFB69CFF, 0xFF7DD3FC, 0xFFF9A8D4, 0xFFFFE08A, 0xFFFFFFFF},
            new int[]{0xFFFFFFFF, 0xFFC9B8FF, 0xFF9BDCFF, 0xFFFFC2E2}, new float[]{0.82f, 0.66f, 1.0f, 12, 5, 38}, new int[]{150, 140, 205, 85, 85, 40}),
        new Pal("Mawar", 0xFFFB7185, 0xFFFB7185, 0xFFFFE4E8, 0xFFD6A3AE, 0xFF260B14, 0xFF3A1220, 0xFF9F1239, 0xFFFFD27A, 0xFF220812, 0xFF0A0206,
            0x55F43F5E, 0x44F97316, 0x22EC4899, 0xE6301020, 0xE61A0810, 0xFFF43F5E,
            new int[]{0xFFF43F5E, 0xFFEC4899, 0xFFF97316}, new int[]{0xFFFDA4AF, 0xFFFDBA74, 0xFFF9A8D4, 0xFFFDE68A, 0xFFFFFFFF},
            new int[]{0xFFFFFFFF, 0xFFFDA4AF, 0xFFF9A8D4, 0xFFFDBA74}, new float[]{1.0f, 0.62f, 0.74f, 34, 6, 14}, new int[]{200, 150, 160, 50, 85, 80}),
        new Pal("Senja", 0xFFFB923C, 0xFFFB923C, 0xFFFFEDD5, 0xFFD6B496, 0xFF241407, 0xFF3A2010, 0xFF9A3412, 0xFFFFE08A, 0xFF1E1006, 0xFF0A0502,
            0x55F59E0B, 0x44EF4444, 0x22FDE047, 0xE62E1A0C, 0xE6180D05, 0xFFF97316,
            new int[]{0xFFF59E0B, 0xFFF97316, 0xFFEF4444}, new int[]{0xFFFDBA74, 0xFFFDE047, 0xFFFCA5A5, 0xFFFFE08A, 0xFFFFFFFF},
            new int[]{0xFFFFFFFF, 0xFFFDE68A, 0xFFFDBA74, 0xFFFCA5A5}, new float[]{1.0f, 0.78f, 0.58f, 34, 16, 6}, new int[]{200, 170, 140, 50, 70, 90}),
        new Pal("Es Biru", 0xFF7DD3FC, 0xFF7DD3FC, 0xFFE0F7FF, 0xFFA5C4D8, 0xFF0A1B2A, 0xFF11293E, 0xFF1D6FA5, 0xFFBAE6FD, 0xFF06182A, 0xFF01070E,
            0x5538BDF8, 0x44A5F3FC, 0x2260A5FA, 0xE60E2238, 0xE6071524, 0xFF7DD3FC,
            new int[]{0xFF38BDF8, 0xFF60A5FA, 0xFFA5F3FC}, new int[]{0xFFBAE6FD, 0xFFA5F3FC, 0xFFE0F2FE, 0xFF93C5FD, 0xFFFFFFFF},
            new int[]{0xFFFFFFFF, 0xFFBAE6FD, 0xFFA5F3FC, 0xFF93C5FD}, new float[]{0.72f, 0.90f, 1.0f, 6, 18, 36}, new int[]{140, 175, 205, 90, 60, 40}),
        new Pal("Nexa Midnight", 0xFF6FDAF3, 0xFF435675, 0xFFE7F6FF, 0xFFABBCD2, 0xFF101A2C, 0xFF1B2D46, 0xFF254987, 0xFFFFC857, 0xFF0D172C, 0xFF050811,
            0x263C7AF7, 0x1F7240FF, 0x1019C8FF, 0xF5162339, 0xF50F182B, 0xFF59D9FF,
            new int[]{0xFF215EC6, 0xFF5942D2}, new int[]{0xFF72E7FF, 0xFFB69AFF, 0xFFFFFFFF, 0xFF80C1FF, 0xFFFFACCA},
            new int[]{0xFFFFFFFF, 0xFFA8ECFF, 0xFFCDC2FF, 0xFFFFFFFF}, new float[]{0.65f, 0.77f, 0.98f, 3, 9, 24}, new int[]{148, 160, 184, 76, 76, 65}),
    };
    static int look;
    static Pal P = LOOKS[0];

    static void setLook(Activity a, int i) {
        look = Math.max(0, Math.min(LOOKS.length - 1, i));
        prefs(a).edit().putInt("look", look).apply();
        applyPalette();
        a.recreate();
    }
    static final int ACCENT = 0xFF2E7BE6, ACCENT_LIGHT = 0xFF6DB3FF, BORDER = 0xFF3E7BD6;

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("anibu", Context.MODE_PRIVATE); }

    /** Call as early as possible (before any view is built). */
    static void init(Context c) {
        blue = prefs(c).getBoolean(key(c), false);
        look = Math.max(0, Math.min(LOOKS.length - 1, prefs(c).getInt("look", LOOKS.length - 1)));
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
            P = LOOKS[look];
            NOVA_ACCENT = P.accent; NOVA_BORDER = P.border;
            Ui.BG = P.bgBot; Ui.PANEL = P.panel; Ui.PANEL_2 = P.panel2; Ui.PURPLE = P.accent; Ui.PURPLE_DEEP = P.deep;
            Ui.LAVENDER = P.light; Ui.MUTED = P.muted; Ui.GOLD = P.gold; Ui.STROKE = P.border;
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
        float[] k = P.k;
        int r = Math.min(255, Math.round(v * k[0] + k[3] * (1 - t))), g = Math.min(255, Math.round(v * k[1] + k[4] * (1 - t))), b = Math.min(255, Math.round(v * k[2] + k[5] * (1 - t)));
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
        if (!blue) { int[] x = P.tx; r = Math.round(x[0] + x[3] * k); g = Math.round(x[1] + x[4] * k); b = Math.round(x[2] + x[5] * k); }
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
