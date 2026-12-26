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
            "royal", "flame", "galaxy", "thunder", "diamond", "blood",
            "mythic_reality", "mythic_dragon", "mythic_sword", "mythic_seraph", "mythic_monarch", "mythic_eclipse"};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final String key;
    private final long t0 = SystemClock.uptimeMillis();
    private int[] cols;
    private int glow, partCol, parts;
    private float spin, pulse;
    private boolean bolt, rainbow;
    private int orn, orn2;   // 1 shards, 2 flames, 3 blades, 4 wings, 5 chain+spikes, 6 horns
    private final android.graphics.Path path = new android.graphics.Path();

    FxBorder(String file) {
        key = file.replace(".fx", "").replace("free_", "").replace("mythic_", "");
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
            case "reality": cols = new int[]{0xFFFF1A3C, 0xFFFF6B81, 0xFF7A0019, 0xFFFF1A3C}; glow = 0xFFFF1A3C; spin = 80; pulse = 1; orn = 1; orn2 = 0xFF1A0008; parts = 10; partCol = 0xFFFFD27A; break;
            case "dragon": cols = new int[]{0xFFFFD36E, 0xFFFF7A1A, 0xFFB3260A, 0xFFFFD36E}; glow = 0xFFFF7A1A; spin = 40; pulse = 1; orn = 2; parts = 16; partCol = 0xFFFFE08A; break;
            case "sword": cols = new int[]{0xFF67E8F9, 0xFF14B8A6, 0xFFD1FFF7, 0xFF67E8F9}; glow = 0xFF2DD4BF; spin = -50; orn = 3; orn2 = 0xFFB9F5EC; parts = 8; partCol = 0xFFFFFFFF; break;
            case "seraph": cols = new int[]{0xFFD9FF9A, 0xFF86EFAC, 0xFFFFF2A8, 0xFFD9FF9A}; glow = 0xFF86EFAC; spin = 35; orn = 4; orn2 = 0xFFE9FFC7; parts = 12; partCol = 0xFFFFFFFF; break;
            case "monarch": cols = new int[]{0xFF8B5CF6, 0xFF2B1B5E, 0xFFC4A1FF, 0xFF8B5CF6}; glow = 0xFF8B5CF6; spin = -30; pulse = 1; orn = 5; orn2 = 0xFF1B0F3D; parts = 10; partCol = 0xFFD8C2FF; break;
            case "eclipse": cols = new int[]{0xFFFFC857, 0xFF7A0010, 0xFFFF3B4E, 0xFFFFC857}; glow = 0xFFFF3B4E; spin = 45; pulse = 1; orn = 6; orn2 = 0xFF3A0008; parts = 8; partCol = 0xFFFFC857; break;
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
        float outer = s * (orn > 0 ? 0.425f : 0.5f), inner = s * (orn > 0 ? 0.36f : 0.375f), mid = (outer + inner) / 2f, wd = (outer - inner) * (0.82f + 0.18f * pu);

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

        if (orn > 0) ornaments(c, cx, cy, outer, s, t);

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

    private void ornaments(Canvas c, float cx, float cy, float r0, float s, float t) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        float reach = s * 0.5f - r0;                       // how far the decoration may stick out
        switch (orn) {
            case 1: {   // red shards, two layers turning against each other
                for (int layer = 0; layer < 2; layer++) {
                    int n = layer == 0 ? 14 : 9;
                    float base = (layer == 0 ? t * 14f : -t * 22f) * 0.0175f, len = reach * (layer == 0 ? 0.95f : 0.65f);
                    for (int i = 0; i < n; i++) {
                        float a = base + i * (float) (2 * Math.PI / n), w = 0.11f * (layer == 0 ? 1f : 1.3f), L = len * (0.75f + 0.25f * (float) Math.sin(t * 3 + i * 2));
                        path.reset();
                        path.moveTo(cx + (float) Math.cos(a - w) * (r0 - 2), cy + (float) Math.sin(a - w) * (r0 - 2));
                        path.lineTo(cx + (float) Math.cos(a) * (r0 + L), cy + (float) Math.sin(a) * (r0 + L));
                        path.lineTo(cx + (float) Math.cos(a + w) * (r0 - 2), cy + (float) Math.sin(a + w) * (r0 - 2));
                        path.close();
                        p.setColor(layer == 0 ? orn2 : 0xFFFF3350);
                        c.drawPath(path, p);
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, s * 0.008f)); p.setColor(0xFFFF8FA0);
                        c.drawPath(path, p); p.setStyle(Paint.Style.FILL);
                    }
                }
                break;
            }
            case 2: {   // flame tongues licking outward
                for (int i = 0; i < 18; i++) {
                    float a = i * (float) (2 * Math.PI / 18) + t * 0.2f, fl = 0.55f + 0.45f * (float) Math.sin(t * 6 + i * 1.9f), L = reach * (0.7f + 0.55f * fl);
                    float w = 0.17f, sway = (float) Math.sin(t * 4 + i) * 0.12f;
                    for (int k = 0; k < 2; k++) {
                        float ll = k == 0 ? L : L * 0.55f, ww = k == 0 ? w : w * 0.55f;
                        path.reset();
                        path.moveTo(cx + (float) Math.cos(a - ww) * r0, cy + (float) Math.sin(a - ww) * r0);
                        path.quadTo(cx + (float) Math.cos(a - ww * 0.4f + sway) * (r0 + ll * 0.6f), cy + (float) Math.sin(a - ww * 0.4f + sway) * (r0 + ll * 0.6f),
                                cx + (float) Math.cos(a + sway * 1.6f) * (r0 + ll), cy + (float) Math.sin(a + sway * 1.6f) * (r0 + ll));
                        path.quadTo(cx + (float) Math.cos(a + ww * 0.4f + sway) * (r0 + ll * 0.6f), cy + (float) Math.sin(a + ww * 0.4f + sway) * (r0 + ll * 0.6f),
                                cx + (float) Math.cos(a + ww) * r0, cy + (float) Math.sin(a + ww) * r0);
                        path.close();
                        p.setColor(k == 0 ? 0xE6FF5A1A : 0xF2FFE08A);
                        c.drawPath(path, p);
                    }
                }
                break;
            }
            case 3: {   // eight long blades with a bright edge, slowly turning
                for (int i = 0; i < 8; i++) {
                    float a = i * (float) (Math.PI / 4) + t * 0.25f, L = reach * (i % 2 == 0 ? 1.0f : 0.62f), w = 0.075f;
                    float tipX = cx + (float) Math.cos(a) * (r0 + L), tipY = cy + (float) Math.sin(a) * (r0 + L);
                    path.reset();
                    path.moveTo(cx + (float) Math.cos(a - w) * r0, cy + (float) Math.sin(a - w) * r0);
                    path.lineTo(cx + (float) Math.cos(a) * (r0 + L * 0.35f) + (float) Math.cos(a - 1.57f) * s * 0.012f, cy + (float) Math.sin(a) * (r0 + L * 0.35f) + (float) Math.sin(a - 1.57f) * s * 0.012f);
                    path.lineTo(tipX, tipY);
                    path.lineTo(cx + (float) Math.cos(a) * (r0 + L * 0.35f) + (float) Math.cos(a + 1.57f) * s * 0.012f, cy + (float) Math.sin(a) * (r0 + L * 0.35f) + (float) Math.sin(a + 1.57f) * s * 0.012f);
                    path.lineTo(cx + (float) Math.cos(a + w) * r0, cy + (float) Math.sin(a + w) * r0);
                    path.close();
                    p.setColor(0xDD0E7C78);
                    c.drawPath(path, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, s * 0.009f)); p.setColor(orn2);
                    c.drawPath(path, p); p.setStyle(Paint.Style.FILL);
                }
                break;
            }
            case 4: {   // two feathered wings, flapping
                float flap = 0.10f * (float) Math.sin(t * 3.2f);
                for (int side = -1; side <= 1; side += 2) {
                    for (int j = 0; j < 7; j++) {
                        float a = (side < 0 ? (float) Math.PI : 0f) + side * (-1.05f + j * 0.2f + flap) * -1f + (side < 0 ? 0 : 0);
                        float L = reach * (1.55f - j * 0.12f), w = 0.13f;
                        float bx = cx + (float) Math.cos(a) * r0, by = cy + (float) Math.sin(a) * r0;
                        float tx = cx + (float) Math.cos(a) * (r0 + L), ty = cy + (float) Math.sin(a) * (r0 + L);
                        float nx = -(float) Math.sin(a) * L * w, ny = (float) Math.cos(a) * L * w;
                        path.reset();
                        path.moveTo(bx, by);
                        path.quadTo((bx + tx) / 2f + nx, (by + ty) / 2f + ny, tx, ty);
                        path.quadTo((bx + tx) / 2f - nx, (by + ty) / 2f - ny, bx, by);
                        p.setColor(j % 2 == 0 ? 0xEEA8F59A : 0xEE5FD38A);
                        c.drawPath(path, p);
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, s * 0.007f)); p.setColor(orn2);
                        c.drawPath(path, p); p.setStyle(Paint.Style.FILL);
                    }
                }
                break;
            }
            case 5: {   // purple chain links + small crown spikes
                for (int i = 0; i < 28; i++) {
                    float a = i * (float) (2 * Math.PI / 28) - t * 0.4f;
                    float x = cx + (float) Math.cos(a) * (r0 + reach * 0.15f), y = cy + (float) Math.sin(a) * (r0 + reach * 0.15f);
                    c.save(); c.rotate((float) Math.toDegrees(a) + (i % 2 == 0 ? 90 : 0), x, y);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.4f, s * 0.014f)); p.setColor(i % 2 == 0 ? 0xFFC4A1FF : 0xFF6E4BD8);
                    c.drawOval(x - s * 0.022f, y - s * 0.012f, x + s * 0.022f, y + s * 0.012f, p);
                    c.restore();
                }
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 5; i++) {
                    float a = -1.5708f + (i - 2) * 0.32f, L = reach * (i == 2 ? 1.0f : 0.72f);
                    path.reset();
                    path.moveTo(cx + (float) Math.cos(a - 0.07f) * (r0 + reach * 0.2f), cy + (float) Math.sin(a - 0.07f) * (r0 + reach * 0.2f));
                    path.lineTo(cx + (float) Math.cos(a) * (r0 + L), cy + (float) Math.sin(a) * (r0 + L));
                    path.lineTo(cx + (float) Math.cos(a + 0.07f) * (r0 + reach * 0.2f), cy + (float) Math.sin(a + 0.07f) * (r0 + reach * 0.2f));
                    path.close();
                    p.setColor(0xFFE9D5FF);
                    c.drawPath(path, p);
                }
                break;
            }
            default: {  // 6: curved horns on top, hanging gems below
                float pulseG = 0.6f + 0.4f * (float) Math.sin(t * 3);
                for (int side = -1; side <= 1; side += 2) {
                    float sx = cx + side * r0 * 0.62f, sy = cy - r0 * 0.78f;
                    path.reset();
                    path.moveTo(sx - side * s * 0.03f, sy + s * 0.02f);
                    path.cubicTo(sx + side * s * 0.05f, sy - s * 0.02f, sx + side * s * 0.12f, sy - s * 0.1f, sx + side * s * 0.08f, sy - s * 0.2f);
                    path.cubicTo(sx + side * s * 0.05f, sy - s * 0.1f, sx + side * s * 0.01f, sy - s * 0.04f, sx + side * s * 0.0f, sy + s * 0.05f);
                    path.close();
                    p.setColor(orn2);
                    c.drawPath(path, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.2f, s * 0.012f)); p.setColor(0xFFFF5A6E);
                    c.drawPath(path, p); p.setStyle(Paint.Style.FILL);
                }
                for (int i = 0; i < 3; i++) {
                    float x = cx + (i - 1) * s * 0.07f, y = cy + r0 + s * (0.02f + (i == 1 ? 0.035f : 0.012f));
                    p.setColor(((int) (255 * pulseG) << 24) | 0x00FF3B4E);
                    c.drawCircle(x, y, s * 0.02f, p);
                    p.setColor(0xFFFFE08A);
                    c.drawCircle(x, y, s * 0.008f, p);
                }
            }
        }
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
