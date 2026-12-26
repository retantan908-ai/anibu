package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.view.View;

/** Opening-screen art: glowing core, three spinning energy arcs, orbiting sparks, ripples and shooting stars. */
public final class SplashArt extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final long t0 = SystemClock.uptimeMillis();
    private final float cyOffsetDp;
    private final float[] ssx = new float[5], ssy = new float[5], sst = new float[5];

    public SplashArt(Context c, float cyOffsetDp) {
        super(c);
        this.cyOffsetDp = cyOffsetDp;
        for (int i = 0; i < 5; i++) sst[i] = -1f - i * 0.9f;
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        float d = getResources().getDisplayMetrics().density;
        float t = (SystemClock.uptimeMillis() - t0) / 1000f;
        float cx = w / 2f, cy = h / 2f + cyOffsetDp * d;

        // pulsing glow
        float gr = (95 + 14 * (float) Math.sin(t * 2.2f)) * d;
        p.setShader(new RadialGradient(cx, cy, gr, (Theme.P.glow & 0xFFFFFF) | 0x88000000, Theme.P.glow & 0xFFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, gr, p);
        p.setShader(null);

        // ripples
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 3; i++) {
            float k = ((t * 0.55f) + i / 3f) % 1f;
            p.setStrokeWidth(2 * d);
            p.setColor(((int) (150 * (1 - k)) << 24) | (Theme.P.accent & 0x00FFFFFF));
            c.drawCircle(cx, cy, (50 + 90 * k) * d, p);
        }

        // spinning arcs (sweep gradients)
        float[] radii = {60, 74, 88};
        float[] speed = {140, -95, 60};
        int[] cols = {Theme.P.accent, Theme.P.gold, Theme.P.btn[2]};
        for (int i = 0; i < 3; i++) {
            float rr = radii[i] * d;
            c.save();
            c.rotate(t * speed[i], cx, cy);
            p.setShader(new SweepGradient(cx, cy, new int[]{0x00000000, cols[i], 0x00000000}, new float[]{0f, 0.35f, 0.4f}));
            p.setStrokeWidth((3.2f - i * 0.6f) * d);
            p.setStrokeCap(Paint.Cap.ROUND);
            rf.set(cx - rr, cy - rr, cx + rr, cy + rr);
            c.drawArc(rf, 0, 140 + i * 30, false, p);
            p.setShader(null);
            c.restore();
        }

        // orbiting sparks
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 12; i++) {
            float ang = t * (0.8f + (i % 3) * 0.35f) + i * 0.52f;
            float rr = (66 + (i % 4) * 11) * d;
            float tw = 0.5f + 0.5f * (float) Math.sin(t * 3 + i);
            p.setColor(((int) (120 + 120 * tw) << 24) | 0x00FFFFFF);
            c.drawCircle(cx + (float) Math.cos(ang) * rr, cy + (float) Math.sin(ang) * rr, (1.4f + tw * 1.4f) * d, p);
        }

        // shooting stars
        for (int i = 0; i < 5; i++) {
            sst[i] += 0.016f * 1.1f;
            if (sst[i] > 1f) { sst[i] = -(float) Math.random() * 2f; ssx[i] = (float) Math.random() * w; ssy[i] = (float) Math.random() * h * 0.6f; }
            if (sst[i] < 0f) continue;
            float k = sst[i], x = ssx[i] + k * 160 * d, y = ssy[i] + k * 90 * d;
            p.setStrokeWidth(2 * d);
            p.setStyle(Paint.Style.STROKE);
            p.setShader(new android.graphics.LinearGradient(x - 70 * d, y - 40 * d, x, y, 0x00FFFFFF, ((int) (230 * (1 - k)) << 24) | 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawLine(x - 70 * d, y - 40 * d, x, y, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
        }
        postInvalidateOnAnimation();
    }
}
