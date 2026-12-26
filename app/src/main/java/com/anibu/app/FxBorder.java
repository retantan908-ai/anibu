package com.anibu.app;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/** Thick animated avatar borders drawn in code (no image files). Names end in ".fx". */
final class FxBorder extends Drawable {
    static final String[] NAMES = {"free_aurora", "free_neon", "free_ice", "free_sakura", "free_rainbow", "free_toxic",
            "royal", "flame", "galaxy", "thunder", "diamond", "blood"};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final String key;
    private final long t0 = SystemClock.uptimeMillis();
    private int[] cols;
    private int glow, partCol, parts;
    private float spin, pulse;
    private boolean bolt, rainbow;

    FxBorder(String file) {
        key = file.replace(".fx", "").replace("free_", "");
        switch (key) {
            case "aurora": cols = new int[]{0xFF10B981, 0xFF06B6D4, 0xFF67E8F9, 0xFFF9A8D4, 0xFF10B981}; glow = 0xFF2DD4BF; spin = 70; parts = 8; partCol = 0xFFCCFBF1; break;
            case "neon": cols = new int[]{0xFFFF2BD6, 0xFF00F5FF, 0xFFFF2BD6}; glow = 0xFFFF2BD6; spin = 120; pulse = 1; parts = 6; partCol = 0xFFFFFFFF; break;
            case "ice": cols = new int[]{0xFFFFFFFF, 0xFF9AE0FF, 0xFF4FA8FF, 0xFFFFFFFF}; glow = 0xFF9AE0FF; spin = 45; parts = 14; partCol = 0xFFFFFFFF; break;
            case "sakura": cols = new int[]{0xFFFFD1E8, 0xFFFF7FB8, 0xFFFFD1E8}; glow = 0xFFFF7FB8; spin = 50; parts = 12; partCol = 0xFFFFC0DD; break;
            case "rainbow": rainbow = true; glow = 0xFFFFFFFF; spin = 150; parts = 8; partCol = 0xFFFFFFFF; break;
            case "toxic": cols = new int[]{0xFFB6FF2B, 0xFF1F9D12, 0xFFE8FF6A, 0xFFB6FF2B}; glow = 0xFF8EFF1F; spin = -90; pulse = 1; parts = 10; partCol = 0xFFD7FF6A; break;
            case "royal": cols = new int[]{0xFFFFE27A, 0xFFB8860B, 0xFFFFF3B0, 0xFFFFB300, 0xFFFFE27A}; glow = 0xFFFFC857; spin = 55; parts = 10; partCol = 0xFFFFF3B0; break;
            case "flame": cols = new int[]{0xFFFFF176, 0xFFFF8A00, 0xFFFF2D1A, 0xFFFFF176}; glow = 0xFFFF5A1A; spin = 160; pulse = 1; parts = 16; partCol = 0xFFFFC857; break;
            case "galaxy": cols = new int[]{0xFF5B3FD0, 0xFF1B1B6B, 0xFF9D5BFF, 0xFF22D3EE, 0xFF5B3FD0}; glow = 0xFF8B5CF6; spin = 40; parts = 18; partCol = 0xFFFFFFFF; break;
            case "thunder": cols = new int[]{0xFF38BDF8, 0xFFFFFFFF, 0xFF38BDF8, 0xFF0EA5E9}; glow = 0xFF7DD3FC; spin = 200; bolt = true; parts = 6; partCol = 0xFFE0F7FF; break;
            case "diamond": cols = new int[]{0xFFFFFFFF, 0xFF8EE8FF, 0xFFE0F7FF, 0xFF4FC3FF, 0xFFFFFFFF}; glow = 0xFF8EE8FF; spin = 85; parts = 12; partCol = 0xFFFFFFFF; break;
            default: cols = new int[]{0xFFFF1A3C, 0xFF5A0010, 0xFFFF5A6E, 0xFFFF1A3C}; glow = 0xFFFF1A3C; spin = -60; pulse = 1; parts = 8; partCol = 0xFFFF8A99; break;
        }
        if (rainbow) cols = new int[]{0xFFFF3B30, 0xFFFFC93C, 0xFF5CE08B, 0xFF4FC3FF, 0xFFA77BFF, 0xFFFF3B30};
    }

    @Override public void draw(Canvas c) {
        android.graphics.Rect b = getBounds();
        float s = Math.min(b.width(), b.height());
        if (s <= 0) return;
        float cx = b.exactCenterX(), cy = b.exactCenterY(), t = (SystemClock.uptimeMillis() - t0) / 1000f;
        float pu = pulse > 0 ? 0.5f + 0.5f * (float) Math.sin(t * 3.2f) : 0.5f;
        float outer = s * 0.5f, inner = s * 0.375f, mid = (outer + inner) / 2f, wd = (outer - inner) * (0.82f + 0.18f * pu);

        // glow halo
        p.setStyle(Paint.Style.STROKE);
        p.setShader(null);
        p.setStrokeWidth(wd + s * 0.07f);
        p.setColor((glow & 0x00FFFFFF) | ((int) (60 + 70 * pu) << 24));
        c.drawCircle(cx, cy, mid, p);

        // main thick ring: rotating sweep gradient
        c.save();
        c.rotate(t * spin, cx, cy);
        p.setShader(new SweepGradient(cx, cy, cols, null));
        p.setStrokeWidth(wd);
        c.drawCircle(cx, cy, mid, p);
        p.setShader(null);
        c.restore();

        // crisp rims
        p.setStrokeWidth(Math.max(1f, s * 0.012f));
        p.setColor(0xCCFFFFFF);
        c.drawCircle(cx, cy, mid + wd / 2f, p);
        p.setColor(0x88FFFFFF);
        c.drawCircle(cx, cy, mid - wd / 2f, p);

        // moving highlight
        float ang = t * 260f;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(wd * 0.35f);
        p.setColor(0xB0FFFFFF);
        rf.set(cx - mid, cy - mid, cx + mid, cy + mid);
        c.drawArc(rf, ang, 22, false, p);
        p.setStrokeCap(Paint.Cap.BUTT);

        // lightning
        if (bolt && ((int) (t * 7)) % 3 != 0) {
            p.setColor(0xFFFFFFFF);
            p.setStrokeWidth(Math.max(1.5f, s * 0.018f));
            java.util.Random r = new java.util.Random((long) (t * 7));
            for (int k = 0; k < 2; k++) {
                float a = (float) (r.nextFloat() * Math.PI * 2), x = cx + (float) Math.cos(a) * outer, y = cy + (float) Math.sin(a) * outer;
                for (int j = 0; j < 4; j++) {
                    float a2 = a + (r.nextFloat() - 0.5f) * 0.6f, rr = outer + s * (0.03f + 0.03f * j);
                    float nx = cx + (float) Math.cos(a2) * rr, ny = cy + (float) Math.sin(a2) * rr;
                    c.drawLine(x, y, nx, ny, p);
                    x = nx; y = ny;
                }
            }
        }

        // orbiting / floating particles
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < parts; i++) {
            float k = (t * (0.25f + (i % 3) * 0.12f) + i / (float) parts) % 1f;
            float a = (float) (i * 2.399 + t * (0.5f + (i % 2) * 0.4f));
            float rr = mid + (key.equals("flame") ? -k * 0 + wd * 0.2f + k * s * 0.10f : (float) Math.sin(t * 2 + i) * wd * 0.45f);
            float tw = 0.5f + 0.5f * (float) Math.sin(t * 4 + i * 1.7f);
            p.setColor((partCol & 0x00FFFFFF) | ((int) (230 * (key.equals("flame") ? 1 - k : tw)) << 24));
            c.drawCircle(cx + (float) Math.cos(a) * rr, cy + (float) Math.sin(a) * rr, s * (0.012f + 0.014f * tw), p);
        }
        invalidateSelf();
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
