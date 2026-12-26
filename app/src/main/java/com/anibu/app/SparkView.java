package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/** Little glowing sparks that burst from the finger on every tap and trail behind a swipe. Does not take touches. */
public final class SparkView extends View {
    private static final int N = 90;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[N], y = new float[N], vx = new float[N], vy = new float[N], life = new float[N], max = new float[N], sz = new float[N];
    private final int[] col = new int[N];
    private int next;
    private long last;
    private boolean running;
    private static final int[] COLORS = {0xFF5EEAD4, 0xFF67E8F9, 0xFFFDE68A, 0xFFFFC857, 0xFFFFFFFF};

    public SparkView(Context c) { super(c); setClickable(false); setFocusable(false); }

    void emit(float px, float py, int count, float speed) {
        float d = getResources().getDisplayMetrics().density;
        for (int k = 0; k < count; k++) {
            int i = next++ % N;
            double a = Math.random() * Math.PI * 2;
            float s = (0.3f + (float) Math.random()) * speed * d;
            x[i] = px; y[i] = py; vx[i] = (float) Math.cos(a) * s; vy[i] = (float) Math.sin(a) * s - 20 * d;
            max[i] = life[i] = 0.45f + (float) Math.random() * 0.5f;
            sz[i] = (1.5f + (float) Math.random() * 2.5f) * d;
            col[i] = Theme.P.spark[(int) (Math.random() * Theme.P.spark.length)];
        }
        if (!running) { running = true; last = 0; postInvalidateOnAnimation(); }
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        boolean any = false;
        float g = 140 * getResources().getDisplayMetrics().density;
        for (int i = 0; i < N; i++) {
            if (life[i] <= 0) continue;
            life[i] -= dt; any = true;
            x[i] += vx[i] * dt; y[i] += vy[i] * dt; vy[i] += g * dt;
            float k = Math.max(0, life[i] / max[i]);
            p.setColor((col[i] & 0x00FFFFFF) | ((int) (230 * k) << 24));
            c.drawCircle(x[i], y[i], sz[i] * (0.4f + 0.6f * k), p);
        }
        if (any) postInvalidateOnAnimation(); else running = false;
    }
}
