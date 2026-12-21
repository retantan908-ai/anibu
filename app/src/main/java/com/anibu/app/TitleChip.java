package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import org.json.JSONObject;

/** Leaderboard title: a metallic chip (diamond / silver / bronze / donor green) with gems or dollars falling through it. */
final class TitleChip extends View {
    private final String tier, text;
    private final int c1, c2, edge, particle;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG), pp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final Path clip = new Path(), gem = new Path();
    private static final int N = 9;
    private final float[] px = new float[N], ps = new float[N], pv = new float[N], pph = new float[N];
    private boolean attached;
    private long t0 = System.nanoTime();
    private float tw;

    static View make(Context c, JSONObject m) {
        JSONObject t = m == null ? null : m.optJSONObject("title");
        if (t == null || t.optString("text").isEmpty()) return null;
        return new TitleChip(c, t.optString("tier"), t.optString("text"));
    }

    TitleChip(Context c, String tier, String text) {
        super(c);
        this.tier = tier; this.text = text;
        switch (tier) {
            case "donor": c1 = 0xFF0A4A22; c2 = 0xFF22B857; edge = 0xFF9BFFB8; particle = 0xFFD6FFE0; break;
            case "silver": c1 = 0xFF3B414B; c2 = 0xFF9AA4B4; edge = 0xFFEFF3FA; particle = 0xFFF4F8FF; break;
            case "bronze": c1 = 0xFF4B2910; c2 = 0xFFC47A33; edge = 0xFFFFCB94; particle = 0xFFFFBE7A; break;
            default: c1 = 0xFF0A3566; c2 = 0xFF22A0E8; edge = 0xFF9AEEFF; particle = 0xFFB4F4FF; break;
        }
        tp.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        tp.setTextSize(Ui.dp(9.5f));
        tp.setColor(0xFFFFFFFF);
        tp.setShadowLayer(Ui.dp(1.2f), 0, Ui.dp(0.6f), 0xAA000000);
        tp.setLetterSpacing(0.04f);
        tw = tp.measureText(text);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Ui.dp(1.2f));
        line.setColor(edge);
        java.util.Random r = new java.util.Random(text.hashCode() * 31L + tier.hashCode());
        for (int i = 0; i < N; i++) { px[i] = r.nextFloat(); ps[i] = 0.6f + r.nextFloat() * 0.7f; pv[i] = 0.35f + r.nextFloat() * 0.5f; pph[i] = r.nextFloat(); }
    }

    private int symW() { return Ui.dp(15); }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension((int) (tw + symW() + Ui.dp(14)), Ui.dp(21));
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); attached = true; postInvalidateOnAnimation(); }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); attached = false; }

    private void drawGem(Canvas c, float cx, float cy, float s) {
        gem.reset();
        gem.moveTo(cx - s * .6f, cy - s * .35f); gem.lineTo(cx - s * .3f, cy - s * .7f);
        gem.lineTo(cx + s * .3f, cy - s * .7f); gem.lineTo(cx + s * .6f, cy - s * .35f);
        gem.lineTo(cx, cy + s * .75f); gem.close();
        c.drawPath(gem, pp);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = h / 2f;
        float t = (System.nanoTime() - t0) / 1e9f;
        rf.set(Ui.dp(0.8f), Ui.dp(0.8f), w - Ui.dp(0.8f), h - Ui.dp(0.8f));
        fill.setShader(new LinearGradient(0, 0, w, h, c1, c2, Shader.TileMode.CLAMP));
        c.drawRoundRect(rf, r, r, fill);
        c.save();
        clip.reset(); clip.addRoundRect(rf, r, r, Path.Direction.CW); c.clipPath(clip);
        // moving shine
        float sx = ((t * 0.45f) % 1.6f - 0.3f) * w;
        fill.setShader(new LinearGradient(sx - Ui.dp(14), 0, sx + Ui.dp(14), h, new int[]{0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, fill);
        // falling particles
        for (int i = 0; i < N; i++) {
            float f = (t * pv[i] * 0.9f + pph[i]) % 1f;
            float y = -Ui.dp(4) + f * (h + Ui.dp(8));
            float x = px[i] * w + (float) Math.sin(t * 2 + i) * Ui.dp(1.5f);
            int a = (int) (255 * Math.min(1f, Math.min(f * 6f, (1f - f) * 3f)) * 0.85f);
            pp.setColor((particle & 0x00FFFFFF) | (a << 24));
            pp.setStyle(Paint.Style.FILL);
            float s = Ui.dp(3.6f) * ps[i];
            if (tier.equals("donor")) {
                pp.setTypeface(Typeface.DEFAULT_BOLD); pp.setTextSize(s * 2.6f); pp.setTextAlign(Paint.Align.CENTER);
                c.save(); c.rotate((float) Math.sin(t * 3 + i) * 18, x, y); c.drawText("$", x, y, pp); c.restore();
            } else drawGem(c, x, y, s);
        }
        c.restore();
        c.drawRoundRect(rf, r, r, line);
        // icon + text
        float cy = h / 2f;
        pp.setColor(0xFFFFFFFF); pp.setStyle(Paint.Style.FILL);
        float ix = Ui.dp(9);
        if (tier.equals("donor")) {
            pp.setTypeface(Typeface.DEFAULT_BOLD); pp.setTextAlign(Paint.Align.CENTER); pp.setTextSize(Ui.dp(12));
            pp.setColor(0xFFFFE27A); c.drawText("$", ix, cy + Ui.dp(4.2f), pp);
        } else {
            pp.setColor(0xFFFFFFFF); drawGem(c, ix, cy, Ui.dp(5.6f));
            pp.setColor(edge); pp.setStyle(Paint.Style.STROKE); pp.setStrokeWidth(Ui.dp(.8f)); drawGem(c, ix, cy, Ui.dp(5.6f)); pp.setStyle(Paint.Style.FILL);
        }
        c.drawText(text, symW() + Ui.dp(5), cy + Ui.dp(3.4f), tp);
        if (attached) postInvalidateOnAnimation();
    }
}
