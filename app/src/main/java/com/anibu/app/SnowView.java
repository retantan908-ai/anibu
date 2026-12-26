package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/** Falling snow drawn above the whole app. Does not take touches. */
public final class SnowView extends View {
    private static final int N = 80;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[N], y = new float[N], r = new float[N], v = new float[N], ph = new float[N], sw = new float[N];
    private long last;
    private boolean ready;

    public SnowView(Context c) { super(c); setClickable(false); setFocusable(false); }

    private void init(int w, int h) {
        java.util.Random rnd = new java.util.Random();
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < N; i++) {
            float depth = rnd.nextFloat();           // 0 far, 1 near
            r[i] = (1.2f + depth * 3.4f) * d;
            v[i] = (28f + depth * 70f) * d;          // px per second
            sw[i] = (8f + rnd.nextFloat() * 22f) * d;
            ph[i] = rnd.nextFloat() * 6.28f;
            x[i] = rnd.nextFloat() * w; y[i] = rnd.nextFloat() * h;
        }
        ready = true;
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!ready) init(w, h);
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        float t = now / 1000f;
        for (int i = 0; i < N; i++) {
            y[i] += v[i] * dt;
            float px = x[i] + (float) Math.sin(t * 0.9f + ph[i]) * sw[i];
            if (y[i] - r[i] > h) { y[i] = -r[i]; x[i] = (float) Math.random() * w; }
            int a = (int) (110 + 120 * (r[i] / (4.6f * getResources().getDisplayMetrics().density)));
            p.setColor((Math.min(235, a) << 24) | 0x00FFFFFF);
            c.drawCircle(px, y[i], r[i], p);
        }
        postInvalidateOnAnimation();
    }
}
