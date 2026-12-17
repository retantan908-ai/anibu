package com.anibu.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Full-screen black "manga page": a halftone screentone that fades from the top-right and bottom-left corners. */
public final class Backdrop extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap tone;

    public Backdrop(Context c) { super(c); }

    @Override protected void onSizeChanged(int nw, int nh, int ow, int oh) {
        super.onSizeChanged(nw, nh, ow, oh);
        if (nw <= 0 || nh <= 0) return;
        float d = getResources().getDisplayMetrics().density, step = 11 * d;
        tone = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(tone);
        if (Theme.blue) {
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, nh, 0xFF0A1B46, 0xFF040B20, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, nw, nh, p);
            p.setShader(new android.graphics.RadialGradient(nw * 0.85f, nh * 0.08f, nw * 0.9f, 0x552F7DE1, 0x00000000, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, nw, nh, p);
            p.setShader(new android.graphics.RadialGradient(nw * 0.1f, nh * 0.95f, nw * 0.8f, 0x442A5FD0, 0x00000000, android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, nw, nh, p);
            p.setShader(null);
            return;
        }
        c.drawColor(0xFF050505);
        p.setColor(0xFF2B2B2B);
        int row = 0;
        for (float y = 0; y < nh + step; y += step * 0.5f, row++) {
            for (float x = (row % 2 == 0 ? 0 : step * 0.5f); x < nw + step; x += step) {
                float a = Math.max(0f, 1f - (float) Math.hypot(nw - x, y) / (nw * 0.95f));
                float b = Math.max(0f, 1f - (float) Math.hypot(x, nh - y) / (nw * 0.8f));
                float k = Math.max(a, b);
                if (k > 0.04f) c.drawCircle(x, y, step * 0.36f * k, p);
            }
        }
    }

    @Override protected void onDraw(Canvas c) {
        if (tone != null) c.drawBitmap(tone, 0, 0, null);
        else c.drawColor(Ui.BG);
    }
}
