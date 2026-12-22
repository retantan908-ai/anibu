package com.anibu.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;

import java.util.Random;

/** A short burst of confetti over the whole screen, for rewards. */
final class Confetti extends View {
    private static final int N = 70;
    private final float[] x = new float[N], y = new float[N], vx = new float[N], vy = new float[N], rot = new float[N], vr = new float[N], sz = new float[N];
    private final int[] col = new int[N];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long t0;

    static void burst(Activity a) {
        try {
            final ViewGroup root = (ViewGroup) a.getWindow().getDecorView();
            final Confetti c = new Confetti(a);
            root.addView(c, new ViewGroup.LayoutParams(-1, -1));
            c.postDelayed(() -> root.removeView(c), 2400);
            c.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);
        } catch (Throwable ignored) { }
    }

    private Confetti(Context c) {
        super(c);
        setClickable(false);
        int w = c.getResources().getDisplayMetrics().widthPixels, h = c.getResources().getDisplayMetrics().heightPixels;
        Random r = new Random();
        int[] pal = {0xFFFF5A5A, 0xFFFFC857, 0xFF5AD1FF, 0xFF7CFF8A, 0xFFB47CFF, 0xFFFFFFFF};
        for (int i = 0; i < N; i++) {
            x[i] = w / 2f + (r.nextFloat() - .5f) * w * .3f; y[i] = h * .55f;
            double ang = Math.PI * (1.1 + r.nextFloat() * .8);
            float sp = Ui.dp(7) + r.nextFloat() * Ui.dp(11);
            vx[i] = (float) Math.cos(ang) * sp * (1.2f + r.nextFloat()); vy[i] = (float) Math.sin(ang) * sp * 1.4f;
            rot[i] = r.nextFloat() * 360; vr[i] = (r.nextFloat() - .5f) * 20; sz[i] = Ui.dp(5) + r.nextFloat() * Ui.dp(5); col[i] = pal[r.nextInt(pal.length)];
        }
        t0 = System.currentTimeMillis();
    }

    @Override protected void onDraw(Canvas c) {
        float age = (System.currentTimeMillis() - t0) / 2200f;
        if (age >= 1f) return;
        float g = Ui.dp(0.55f);
        for (int i = 0; i < N; i++) {
            vy[i] += g; vx[i] *= 0.992f; x[i] += vx[i]; y[i] += vy[i]; rot[i] += vr[i];
            p.setColor(col[i]); p.setAlpha((int) (255 * Math.min(1f, (1f - age) * 2.2f)));
            c.save(); c.rotate(rot[i], x[i], y[i]); c.drawRect(x[i] - sz[i], y[i] - sz[i] / 2, x[i] + sz[i], y[i] + sz[i] / 2, p); c.restore();
        }
        postInvalidateOnAnimation();
    }
}
