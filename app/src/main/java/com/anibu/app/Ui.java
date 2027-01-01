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
    static int BG = 0xFF050505;
    static int PANEL = 0xFF101010;
    static int PANEL_2 = 0xFF1C1C1C;
    static int PURPLE = 0xFFFFFFFF;
    static int PURPLE_DEEP = 0xFF3A3A3A;
    static int LAVENDER = 0xFFEDEDED;
    static int MUTED = 0xFFA6A6A6;
    static int GOLD = 0xFFFFFFFF;
    static int STROKE = 0xFFFFFFFF;

    private Ui() {}

    static int dp(float v) {
        return Math.round(v * Resources.getSystem().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(Theme.text(color));
        t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", bold && sp >= 18 ? Typeface.BOLD : Typeface.NORMAL));
        if (sp >= 18) t.setLetterSpacing(-0.018f);
        return t;
    }

    static GradientDrawable round(int fill, float radiusDp, float strokeDp, int stroke) {
        if (radiusDp >= 10 && (fill == PANEL || fill == PANEL_2
                || (Color.alpha(fill) >= 95 && Color.red(fill) == Color.blue(fill)
                && Color.green(fill) == Color.red(fill) && Color.red(fill) < 100))) {
            return new LiquidSurface(radiusDp, false, PURPLE, false);
        }
        GradientDrawable d = new GradientDrawable();
        int fc = Theme.fill(fill);
        if (!Theme.blue && fc == Theme.NOVA_ACCENT) { d.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT); d.setColors(Theme.P.btn); }
        else d.setColor(fc);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(strokeDp)), Theme.stroke(stroke));
        return d;
    }

    static GradientDrawable grad(int[] colors, GradientDrawable.Orientation o, float radiusDp,
                                 float strokeDp, int stroke) {
        int[] cc = colors.clone();
        for (int i = 0; i < cc.length; i++) cc[i] = Theme.fill(cc[i]);
        GradientDrawable d = radiusDp >= 12 ? new LiquidSurface(radiusDp, false, PURPLE, false)
                : new GradientDrawable(o, cc);
        if (d instanceof LiquidSurface) {
            for (int i=0; i<cc.length; i++) cc[i] = (cc[i] & 0xffffff) | (Math.min(Color.alpha(cc[i]), 194) << 24);
            d.setOrientation(o);
            d.setColors(cc);
        }
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(strokeDp)), Theme.stroke(stroke));
        return d;
    }

    static GradientDrawable primary(float radius) {
        LiquidSurface button = new LiquidSurface(radius, false, PURPLE, true);
        button.setColors(new int[]{PURPLE_DEEP, Theme.blue ? 0xEA2646B8 : Theme.P.btn[1]});
        return button;
    }

    static GradientDrawable glass(float radiusDp, boolean circle) {
        return new LiquidSurface(radiusDp, circle, PURPLE, false);
    }

    static String ago(long ms) {
        long s = Math.max(0, (System.currentTimeMillis() - ms) / 1000);
        if (s < 60) return "baru saja";
        if (s < 3600) return (s / 60) + " menit lalu";
        if (s < 86400) return (s / 3600) + " jam lalu";
        return (s / 86400) + " hari lalu";
    }

    static GradientDrawable circle(int fill, float strokeDp, int stroke) {
        if (strokeDp > 0 && Color.red(fill) == Color.green(fill) && Color.red(fill) < 100)
            return glass(22, true);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(Theme.fill(fill));
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(strokeDp)), Theme.stroke(stroke));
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
        int[] palette = {0xFF636363, 0xFF6E6E6E, 0xFF717171, 0xFF7F7F7F, 0xFF929292, 0xFF5A5A5A};
        int idx = name == null ? 0 : Math.abs(name.hashCode()) % palette.length;
        t.setBackground(grad(new int[]{palette[idx], 0xFF1D1D1D}, GradientDrawable.Orientation.TL_BR, sizeDp, 1.5f, 0xAACCCCCC));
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
    static void poster(ImageView iv, Anime a, int reqWidthPx) { poster(iv, a, reqWidthPx, true); }

    /** Small "Ditonton" ribbon on the poster's top-left corner (only when the poster sits in a FrameLayout). */
    private static void watchedBadge(final ImageView iv, final Anime a, final boolean mark) {
        iv.post(new Runnable() {
            @Override public void run() {
                if (!(iv.getParent() instanceof android.widget.FrameLayout)) return;
                android.widget.FrameLayout p = (android.widget.FrameLayout) iv.getParent();
                for (int i = p.getChildCount() - 1; i >= 0; i--) if ("wbadge".equals(p.getChildAt(i).getTag())) p.removeViewAt(i);
                String ep = mark ? History.watchedEp(iv.getContext(), a.slug) : null;
                if (ep == null) return;
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(ep);
                String n = ""; while (m.find()) n = m.group(1);
                TextView b = text(iv.getContext(), "✓ Ditonton" + (n.isEmpty() ? "" : " · EP " + n), 9.5f, Color.WHITE, true);
                b.setTag("wbadge");
                b.setPadding(dp(6), dp(3), dp(6), dp(3));
                b.setBackground(round(0xDD10B981, 8, 0, 0));
                android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
                lp.setMargins(dp(5), dp(5), 0, 0);
                p.addView(b, lp);
            }
        });
    }

    static void poster(final ImageView iv, final Anime a, final int reqWidthPx, boolean mark) {
        watchedBadge(iv, a, mark);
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
