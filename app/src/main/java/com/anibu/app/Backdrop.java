package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** Full-screen night sky: slow drifting aurora glows plus twinkling stars. Animation can be switched off in the profile menu. */
public final class Backdrop extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] sx = new float[32], sy = new float[32], ss = new float[32], sp = new float[32];
    private LinearGradient base;
    private boolean animate = true;
    private long last;

    public Backdrop(Context c) {
        super(c);
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < sx.length; i++) { sx[i] = r.nextFloat(); sy[i] = r.nextFloat(); ss[i] = 0.5f + r.nextFloat() * 1.4f; sp[i] = 0.6f + r.nextFloat() * 2.2f; }
        animate = Effects.sky(c);
    }

    void setAnimate(boolean on) { animate = on; invalidate(); }

    @Override protected void onSizeChanged(int nw, int nh, int ow, int oh) {
        super.onSizeChanged(nw, nh, ow, oh);
        int top = Theme.blue ? 0xFF0A1B46 : Theme.P.bgTop, bot = Theme.blue ? 0xFF040B20 : Theme.P.bgBot;
        base = new LinearGradient(0, 0, 0, nh, top, bot, Shader.TileMode.CLAMP);
    }

    private void blob(Canvas c, float cx, float cy, float rad, int col) {
        p.setShader(new RadialGradient(cx, cy, rad, col, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, rad, p);
        p.setShader(null);
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        p.setAlpha(255);
        p.setShader(base);
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        float t = (animate ? SystemClock.uptimeMillis() : 0) / 1000f;
        boolean bl = Theme.blue;
        p.setAlpha(255);
        float drift = (float) Math.sin(t * .32f);
        blob(c, w * (.08f + .1f * drift), h * .36f, w * .81f, 0x59374EFF);
        blob(c, w * (.91f - .12f * drift), h * .67f, w * .74f,
                (Ui.PURPLE & 0xffffff) | 0x4C000000);
        blob(c, w * .65f, h * (.98f - .06f * drift), w * .63f, 0x6D702FD6);
        float d = getResources().getDisplayMetrics().density;
        blob(c, w * (0.80f + 0.10f * (float) Math.sin(t * 0.21f)), h * (0.10f + 0.04f * (float) Math.cos(t * 0.17f)), w * 0.95f, bl ? 0x552F7DE1 : Theme.P.blob1);
        blob(c, w * (0.12f + 0.10f * (float) Math.cos(t * 0.19f)), h * (0.92f + 0.03f * (float) Math.sin(t * 0.23f)), w * 0.85f, bl ? 0x442A5FD0 : Theme.P.blob2);
        blob(c, w * (0.50f + 0.25f * (float) Math.sin(t * 0.13f)), h * (0.50f + 0.12f * (float) Math.cos(t * 0.11f)), w * 0.65f, bl ? 0x2236C5F0 : Theme.P.blob3);
        for (int i = 0; i < sx.length; i++) {
            float tw = animate ? 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(t * sp[i] + i)) : 0.6f;
            p.setColor(((int) (200 * tw) << 24) | 0x00FFFFFF);
            c.drawCircle(sx[i] * w, sy[i] * h, ss[i] * d * (0.7f + 0.3f * tw), p);
        }
        if (animate) {
            long now = SystemClock.uptimeMillis();
            if (now - last >= 33) { last = now; postInvalidateOnAnimation(); } else postInvalidateDelayed(33 - (now - last));
        }
    }
}
