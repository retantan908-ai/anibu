package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/** Full-screen dark purple night sky: gradient, soft glows, a pale moon and a few stars. */
public final class Backdrop extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Shader sky, glowA, glowB, moon;
    private float[] stars = new float[0];
    private int w, h;

    public Backdrop(Context c) { super(c); }

    @Override protected void onSizeChanged(int nw, int nh, int ow, int oh) {
        super.onSizeChanged(nw, nh, ow, oh);
        w = nw; h = nh;
        if (w <= 0 || h <= 0) return;
        sky = new LinearGradient(0, 0, 0, h, new int[]{0xFF0B0716, 0xFF1B0F38, 0xFF0A0613},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        glowA = new RadialGradient(w * 0.1f, h * 0.08f, w * 0.95f, 0x663E1C8A, 0x00000000, Shader.TileMode.CLAMP);
        glowB = new RadialGradient(w * 0.95f, h * 0.58f, w * 0.85f, 0x552F1472, 0x00000000, Shader.TileMode.CLAMP);
        moon = new RadialGradient(w * 0.8f, h * 0.1f, w * 0.24f,
                new int[]{0x66C7B0FF, 0x33B79BFF, 0x00000000}, new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP);
        Random r = new Random(7);
        stars = new float[60 * 3];
        for (int i = 0; i < 60; i++) {
            stars[i * 3] = r.nextFloat() * w;
            stars[i * 3 + 1] = r.nextFloat() * h * 0.7f;
            stars[i * 3 + 2] = 0.6f + r.nextFloat() * 1.4f;
        }
    }

    @Override protected void onDraw(Canvas c) {
        if (sky == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setShader(sky); c.drawRect(0, 0, w, h, p);
        p.setShader(glowA); c.drawRect(0, 0, w, h, p);
        p.setShader(glowB); c.drawRect(0, 0, w, h, p);
        p.setShader(moon); c.drawRect(0, 0, w, h * 0.35f, p);
        p.setShader(null);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < stars.length; i += 3) {
            p.setColor(0x33FFFFFF + ((i / 3) % 4) * 0x0A000000);
            c.drawCircle(stars[i], stars[i + 1], stars[i + 2] * d * 0.6f, p);
        }
    }
}
