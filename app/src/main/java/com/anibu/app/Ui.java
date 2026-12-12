package com.anibu.app;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Small shared helpers: colours, dp, text, rounded backgrounds, insets. */
final class Ui {
    static final int BG = 0xFF0A0613;
    static final int PANEL = 0xFF1B1530;
    static final int PANEL_2 = 0xFF261F37;
    static final int PURPLE = 0xFFB99BFF;
    static final int PURPLE_DEEP = 0xFF7A3FE0;
    static final int LAVENDER = 0xFFE3D5FF;
    static final int MUTED = 0xFFABA4BC;
    static final int GOLD = 0xFFFFD36B;
    static final int STROKE = 0x886E55A4;

    private Ui() {}

    static int dp(float v) {
        return Math.round(v * Resources.getSystem().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    static GradientDrawable round(int fill, float radiusDp, float strokeDp, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return d;
    }

    static GradientDrawable grad(int[] colors, GradientDrawable.Orientation o, float radiusDp,
                                 float strokeDp, int stroke) {
        GradientDrawable d = new GradientDrawable(o, colors);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return d;
    }

    /** "Liquid glass": translucent dark base, soft light sheen from the top-left and a bright rim. */
    static android.graphics.drawable.Drawable glass(float radiusDp, boolean circle) {
        GradientDrawable base = new GradientDrawable();
        GradientDrawable sheen = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x40FFFFFF, 0x0DFFFFFF, 0x1FB48CFF});
        GradientDrawable rim = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x00000000, 0x00000000});
        base.setColor(0xB3160F2C);
        for (GradientDrawable g : new GradientDrawable[]{base, sheen, rim}) {
            if (circle) g.setShape(GradientDrawable.OVAL); else g.setCornerRadius(dp(radiusDp));
        }
        rim.setStroke(Math.max(1, dp(1.2f)), 0x66FFFFFF);
        return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{base, sheen, rim});
    }

    static String ago(long ms) {
        long s = Math.max(0, (System.currentTimeMillis() - ms) / 1000);
        if (s < 60) return "baru saja";
        if (s < 3600) return (s / 60) + " menit lalu";
        if (s < 86400) return (s / 3600) + " jam lalu";
        return (s / 86400) + " hari lalu";
    }

    static GradientDrawable circle(int fill, float strokeDp, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(fill);
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return d;
    }

    /** Clip a view to a rounded rectangle (works for ImageView content too). */
    static void clip(View v, final float radiusDp) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(radiusDp));
            }
        });
        v.setClipToOutline(true);
    }

    /** 53200 -> 53.2K, 1200000 -> 1.2M */
    static String compact(long n) {
        if (n < 1000) return String.valueOf(Math.max(0, n));
        if (n < 1000000) return trim(String.format(Locale.US, "%.1f", n / 1000.0)) + "K";
        return trim(String.format(Locale.US, "%.1f", n / 1000000.0)) + "M";
    }

    private static String trim(String s) {
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    static String clock(long ms) {
        return new SimpleDateFormat("HH.mm", Locale.US).format(new Date(ms));
    }

    static String initial(String name) {
        if (name == null) return "?";
        String t = name.trim();
        if (t.isEmpty()) return "?";
        return t.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    /** Round avatar showing the first letter of a name. */
    static TextView avatar(Context c, String name, int sizeDp) {
        TextView t = text(c, initial(name), sizeDp * 0.42f, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        int[] palette = {0xFF7A3FE0, 0xFF3F6FE0, 0xFFC03FA0, 0xFF2FA58A, 0xFFE07A3F, 0xFF5B3FE0};
        int idx = name == null ? 0 : Math.abs(name.hashCode()) % palette.length;
        t.setBackground(grad(new int[]{palette[idx], 0xFF24123F}, GradientDrawable.Orientation.TL_BR, sizeDp, 1.5f, 0xAAD9BCFF));
        return t;
    }

    /** Horizontal two-colour gradient on a TextView's glyphs. */
    static void gradientText(TextView t, float widthDp, int c1, int c2) {
        t.getPaint().setShader(new android.graphics.LinearGradient(0, 0, dp(widthDp), 0, c1, c2,
                android.graphics.Shader.TileMode.CLAMP));
        t.invalidate();
    }

    static GradientDrawable topSheet(int[] colors, float radiusDp, int stroke) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        float r = dp(radiusDp);
        d.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        d.setStroke(Math.max(1, dp(1)), stroke);
        return d;
    }

    static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- images

    /** Load an anime poster into an ImageView, fetching the poster from the detail API if missing. */
    static void poster(final ImageView iv, final Anime a, final int reqWidthPx) {
        iv.setImageDrawable(null);
        iv.setTag(a.slug);
        Runnable go = new Runnable() {
            @Override public void run() {
                if (a.poster.isEmpty()) return;
                ApiClient.shared().loadImage(a.poster, reqWidthPx, new ApiClient.ImageCallback() {
                    @Override public void onImage(android.graphics.Bitmap b) {
                        if (b != null && a.slug.equals(iv.getTag())) iv.setImageBitmap(b);
                    }
                });
            }
        };
        if (a.poster.isEmpty()) Catalog.ensurePoster(a, go);
        else go.run();
    }

    // --------------------------------------------------------------- insets

    interface InsetsCallback { void onInsets(int l, int t, int r, int b); }

    /** Draw behind the system bars (needed for Android 15 which enforces edge-to-edge). */
    static void edgeToEdge(Activity a) {
        Window w = a.getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        if (Build.VERSION.SDK_INT >= 29) w.setNavigationBarContrastEnforced(false);
    }

    /** Pad [v] by the system bars / cutout / keyboard, on top of the given base padding. */
    static void applyInsets(final View v, final int bl, final int bt, final int br, final int bb,
                            final InsetsCallback cb) {
        v.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View view, WindowInsets ins) {
                int l, t, r, b;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets i = ins.getInsets(WindowInsets.Type.systemBars()
                            | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                    l = i.left; t = i.top; r = i.right; b = i.bottom;
                } else {
                    l = ins.getSystemWindowInsetLeft();
                    t = ins.getSystemWindowInsetTop();
                    r = ins.getSystemWindowInsetRight();
                    b = ins.getSystemWindowInsetBottom();
                }
                view.setPadding(bl + l, bt + t, br + r, bb + b);
                if (cb != null) cb.onInsets(l, t, r, b);
                return ins;
            }
        });
        v.requestApplyInsets();
    }

    static void immersive(Activity a, boolean on) {
        Window w = a.getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = w.getInsetsController();
            if (c == null) return;
            if (on) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            } else {
                c.show(WindowInsets.Type.systemBars());
            }
        } else {
            int base = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            w.getDecorView().setSystemUiVisibility(on
                    ? base | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    : base);
        }
    }
}
