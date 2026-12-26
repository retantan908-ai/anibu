package com.anibu.app;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.widget.TextView;

import java.util.WeakHashMap;

/** Little objects that float around a coloured name: petals for sakura, embers for fire, snowflakes for ice, and so on. */
final class FxParticles extends Drawable {
    private static final WeakHashMap<TextView, FxParticles> ON = new WeakHashMap<>();

    /** shape: 0 petal, 1 flame, 2 flake, 3 sparkle, 4 bubble, 5 heart, 6 drop, 7 bolt, 8 char, 9 diamond. mode: 0 fall, 1 rise, 2 twinkle. */
    private static final class Spec {
        final int shape, mode, n; final int[] cols; Spec(int shape, int mode, int n, int... cols) { this.shape = shape; this.mode = mode; this.n = n; this.cols = cols; }
    }

    private static Spec spec(String fx) {
        switch (fx) {
            case "sakura": return new Spec(0, 0, 9, 0xFFFFB7D5, 0xFFFF8FBF, 0xFFFFD6E8);
            case "rose": return new Spec(5, 1, 6, 0xFFFF3D7F, 0xFFFFB3C7);
            case "candy": return new Spec(5, 1, 6, 0xFFFF7EB6, 0xFFFFD166, 0xFF7EE7FF);
            case "fire": case "lava": return new Spec(1, 1, 9, 0xFFFFD36E, 0xFFFF7A1A, 0xFFFF3B1A);
            case "ice": return new Spec(2, 0, 9, 0xFFFFFFFF, 0xFFBDEBFF);
            case "ocean": case "toxic": return new Spec(4, 1, 8, fx.equals("toxic") ? 0xFFB6FF2B : 0xFF9AE6FF, fx.equals("toxic") ? 0xFF3DFF6A : 0xFFFFFFFF);
            case "gold": case "royal": return new Spec(3, 2, 8, 0xFFFFF3B0, 0xFFFFC857, 0xFFFFFFFF);
            case "diamond": return new Spec(9, 2, 8, 0xFFFFFFFF, 0xFF8EE8FF);
            case "galaxy": case "aurora": return new Spec(3, 2, 10, 0xFFFFFFFF, 0xFFC4B5FD, 0xFF67E8F9, 0xFFF9A8D4);
            case "blood": return new Spec(6, 0, 7, 0xFFFF1A3C, 0xFFB3001B);
            case "thunder": return new Spec(7, 2, 3, 0xFFFFF176, 0xFFFFFFFF);
            case "matrix": return new Spec(8, 0, 9, 0xFF00FF66, 0xFFB6FFCF);
            case "cyber": case "glitch": return new Spec(8, 2, 8, 0xFFFF2BD6, 0xFF00F5FF, 0xFFFFE600);
            case "sunset": return new Spec(3, 1, 7, 0xFFFFD166, 0xFFFF7A59);
            case "rainbow": return new Spec(3, 2, 10, 0xFFFF3B30, 0xFFFFC93C, 0xFF5CE08B, 0xFF4FC3FF, 0xFFA77BFF);
            default: return null;
        }
    }

    static void apply(final TextView t, String fx) {
        FxParticles old = ON.remove(t);
        if (old != null) t.getOverlay().remove(old);
        Spec s = fx == null ? null : spec(fx);
        if (s == null) return;
        FxParticles d = new FxParticles(s, t);
        ON.put(t, d);
        t.getOverlay().add(d);
    }

    private final Spec s;
    private final TextView host;
    private final float[] ph, sp, sz, px;
    private final int[] col;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final long t0 = SystemClock.uptimeMillis();
    private final String[] chars = {"0", "1", "ア", "ｦ", "7", "Z"};

    private FxParticles(Spec s, TextView host) {
        this.s = s; this.host = host;
        java.util.Random r = new java.util.Random(host.hashCode());
        ph = new float[s.n]; sp = new float[s.n]; sz = new float[s.n]; px = new float[s.n]; col = new int[s.n];
        for (int i = 0; i < s.n; i++) { ph[i] = r.nextFloat(); sp[i] = 0.25f + r.nextFloat() * 0.45f; sz[i] = 0.7f + r.nextFloat() * 0.7f; px[i] = r.nextFloat(); col[i] = s.cols[r.nextInt(s.cols.length)]; }
    }

    @Override public void draw(Canvas c) {
        int w = host.getWidth(), h = host.getHeight();
        if (w <= 0 || h <= 0) return;
        float d = host.getResources().getDisplayMetrics().density, t = (SystemClock.uptimeMillis() - t0) / 1000f;
        float textW = Math.min(w, host.getPaint().measureText(String.valueOf(host.getText())) + host.getPaddingLeft() + host.getPaddingRight());
        float base = Math.max(6f, Math.min(h * 0.34f, 9f * d));
        for (int i = 0; i < s.n; i++) {
            float k = (t * sp[i] + ph[i]) % 1f;
            float x = host.getPaddingLeft() + px[i] * Math.max(8f, textW - host.getPaddingLeft()), y;
            float alpha = 1f;
            if (s.mode == 0) { y = -base + k * (h + 2 * base); x += (float) Math.sin(t * 1.6f + i * 2f) * 5f * d; alpha = (float) Math.sin(Math.PI * k) * 1.2f; }
            else if (s.mode == 1) { y = h + base - k * (h + 2 * base); x += (float) Math.sin(t * 2f + i) * 3f * d; alpha = (float) Math.sin(Math.PI * k) * 1.2f; }
            else { y = h * (0.15f + 0.7f * ((i * 0.37f + ph[i]) % 1f)); alpha = 0.5f + 0.5f * (float) Math.sin(t * 3.2f + i * 1.9f); if (s.shape == 7) alpha = ((int) (t * 5 + i) % 4 == 0) ? 1f : 0f; }
            alpha = Math.max(0f, Math.min(1f, alpha));
            if (alpha <= 0.02f) continue;
            float r = base * sz[i];
            p.setStyle(Paint.Style.FILL);
            p.setColor((col[i] & 0x00FFFFFF) | ((int) (235 * alpha) << 24));
            switch (s.shape) {
                case 0: c.save(); c.rotate(t * 90 * sp[i] + i * 40, x, y); c.drawOval(x - r * 0.9f, y - r * 0.5f, x + r * 0.9f, y + r * 0.5f, p); c.restore(); break;
                case 1: path.reset(); path.moveTo(x, y - r * 1.2f); path.quadTo(x + r * 0.9f, y, x, y + r * 0.6f); path.quadTo(x - r * 0.9f, y, x, y - r * 1.2f); c.drawPath(path, p); break;
                case 2: p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d)); c.drawLine(x - r * 0.7f, y, x + r * 0.7f, y, p); c.drawLine(x, y - r * 0.7f, x, y + r * 0.7f, p); c.drawLine(x - r * 0.5f, y - r * 0.5f, x + r * 0.5f, y + r * 0.5f, p); c.drawLine(x - r * 0.5f, y + r * 0.5f, x + r * 0.5f, y - r * 0.5f, p); break;
                case 3: spark(c, x, y, r * 1.1f); break;
                case 4: p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, d)); c.drawCircle(x, y, r * 0.55f, p); break;
                case 5: path.reset(); path.moveTo(x, y + r * 0.7f); path.cubicTo(x - r * 1.3f, y - r * 0.2f, x - r * 0.5f, y - r * 1.0f, x, y - r * 0.3f); path.cubicTo(x + r * 0.5f, y - r * 1.0f, x + r * 1.3f, y - r * 0.2f, x, y + r * 0.7f); c.drawPath(path, p); break;
                case 6: path.reset(); path.moveTo(x, y - r * 0.9f); path.quadTo(x + r * 0.7f, y + r * 0.2f, x, y + r * 0.7f); path.quadTo(x - r * 0.7f, y + r * 0.2f, x, y - r * 0.9f); c.drawPath(path, p); break;
                case 7: p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, 1.6f * d)); path.reset(); path.moveTo(x, y - r * 1.2f); path.lineTo(x - r * 0.5f, y); path.lineTo(x + r * 0.3f, y); path.lineTo(x - r * 0.3f, y + r * 1.2f); c.drawPath(path, p); break;
                case 8: p.setTextSize(r * 1.5f); c.drawText(chars[(i + (int) (t * 4)) % chars.length], x, y, p); break;
                default: path.reset(); path.moveTo(x, y - r); path.lineTo(x + r * 0.7f, y); path.lineTo(x, y + r); path.lineTo(x - r * 0.7f, y); path.close(); c.drawPath(path, p);
            }
        }
        invalidateSelf();
    }

    private void spark(Canvas c, float x, float y, float r) {
        float k = r * 0.18f;
        path.reset();
        path.moveTo(x, y - r); path.quadTo(x + k, y - k, x + r, y); path.quadTo(x + k, y + k, x, y + r);
        path.quadTo(x - k, y + k, x - r, y); path.quadTo(x - k, y - k, x, y - r);
        c.drawPath(path, p);
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
