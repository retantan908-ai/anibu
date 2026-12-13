package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/** Slowly drifting colour blobs plus twinkling dots: a living background that is transparent where nothing glows. */
public final class AuroraView extends View {
    private static final int[] COLORS = {0x886A3DFF, 0x77FF4FA8, 0x6638B6FF, 0x667A3FE0, 0x55FFB35C};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient[] shaders = new RadialGradient[COLORS.length];
    private final float[] radius = new float[COLORS.length];
    private final float[] sparks = new float[40 * 4]; // x, y, size, phase
    private final boolean solid;
    private int w, h;

    public AuroraView(Context c, boolean solid) {
        super(c);
        this.solid = solid;
    }

    @Override protected void onSizeChanged(int nw, int nh, int ow, int oh) {
        super.onSizeChanged(nw, nh, ow, oh);
        w = nw; h = nh;
        if (w <= 0 || h <= 0) return;
        for (int i = 0; i < COLORS.length; i++) {
            radius[i] = w * (0.55f + 0.12f * i);
            shaders[i] = new RadialGradient(0, 0, radius[i], COLORS[i], 0x00000000, Shader.TileMode.CLAMP);
        }
        Random r = new Random(11);
        for (int i = 0; i < sparks.length; i += 4) {
            sparks[i] = r.nextFloat() * w;
            sparks[i + 1] = r.nextFloat() * h;
            sparks[i + 2] = 0.8f + r.nextFloat() * 1.6f;
            sparks[i + 3] = r.nextFloat() * 6.28f;
        }
    }

    @Override protected void onDraw(Canvas c) {
        if (shaders[0] == null) return;
        double t = SystemClock.uptimeMillis() / 1000.0;
        if (solid) {
            p.setShader(null);
            p.setColor(0xFF0A0613);
            c.drawRect(0, 0, w, h, p);
        }
        for (int i = 0; i < COLORS.length; i++) {
            float x = (float) (w * (0.5 + 0.45 * Math.sin(t * (0.11 + 0.035 * i) + i * 1.7)));
            float y = (float) (h * (0.5 + 0.42 * Math.cos(t * (0.09 + 0.03 * i) + i * 2.3)));
            p.setShader(shaders[i]);
            c.save();
            c.translate(x, y);
            c.drawCircle(0, 0, radius[i], p);
            c.restore();
        }
        p.setShader(null);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < sparks.length; i += 4) {
            float a = 0.25f + 0.75f * (float) (0.5 + 0.5 * Math.sin(t * 1.3 + sparks[i + 3]));
            p.setColor(((int) (a * 150) << 24) | 0xFFFFFF);
            float y = (sparks[i + 1] - (float) (t * 6 * d) % h + h) % h;
            c.drawCircle(sparks[i], y, sparks[i + 2] * d * 0.7f, p);
        }
        if (isShown()) postInvalidateOnAnimation();
    }

    @Override protected void onVisibilityChanged(View v, int vis) {
        super.onVisibilityChanged(v, vis);
        if (vis == VISIBLE) postInvalidateOnAnimation();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postInvalidateOnAnimation();
    }
}
