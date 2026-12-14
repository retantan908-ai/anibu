package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** Clan tag drawn in one of six comic-style shapes, tinted with the clan colour. */
final class ClanTagView extends View {
    static final String[] STYLE_NAMES = {"Papan Komik", "Balon", "Ledakan", "Pita", "Tameng", "Tinta Miring"};
    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG), strokeP = new Paint(Paint.ANTI_ALIAS_FLAG), textP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String text;
    private final int color, style;
    private final float sp;

    ClanTagView(Context c, String tag, String hex, int style, float sp) {
        super(c);
        this.text = tag == null ? "" : tag;
        int col = 0xFFFFFFFF;
        try { if (hex != null && hex.startsWith("#")) col = Color.parseColor(hex); } catch (Exception ignored) { }
        this.color = col;
        this.style = Math.max(0, Math.min(5, style));
        this.sp = sp;
        textP.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        textP.setTextAlign(Paint.Align.CENTER);
        textP.setTextSize(sp * c.getResources().getDisplayMetrics().scaledDensity);
        strokeP.setStyle(Paint.Style.STROKE);
        strokeP.setStrokeJoin(Paint.Join.ROUND);
        strokeP.setStrokeWidth(Ui.dp(1.6f));
        fillP.setStyle(Paint.Style.FILL);
    }

    private int padH() { return style == 2 ? Ui.dp(11) : style == 3 ? Ui.dp(12) : Ui.dp(8); }
    private int padV() { return style == 2 ? Ui.dp(6) : style == 1 ? Ui.dp(3) : Ui.dp(3); }

    @Override protected void onMeasure(int wm, int hm) {
        int w = (int) textP.measureText(text) + padH() * 2 + Ui.dp(3);
        int h = (int) (textP.getTextSize() * 1.15f) + padV() * 2 + Ui.dp(style == 1 ? 5 : 3);
        setMeasuredDimension(w, h);
    }

    private static boolean light(int c) {
        return (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) > 150;
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth() - Ui.dp(3), h = getHeight() - Ui.dp(3), o = Ui.dp(2);
        Path p = new Path();
        int fill = color, ink = 0xFF000000, txt;
        switch (style) {
            case 0: p.addRoundRect(new RectF(0, 0, w, h), Ui.dp(2), Ui.dp(2), Path.Direction.CW); break;
            case 1: {
                float b = h - Ui.dp(4);
                p.addRoundRect(new RectF(0, 0, w, b), Ui.dp(8), Ui.dp(8), Path.Direction.CW);
                p.moveTo(w * 0.2f, b - 1); p.lineTo(w * 0.12f, h); p.lineTo(w * 0.36f, b - 1); p.close();
                fill = 0xFFFFFFFF; break;
            }
            case 2: {
                int n = 12; float cx = w / 2, cy = h / 2;
                for (int i = 0; i < n * 2; i++) {
                    double a = Math.PI * i / n;
                    float rx = (i % 2 == 0 ? 0.5f : 0.36f) * w, ry = (i % 2 == 0 ? 0.5f : 0.34f) * h;
                    float x = cx + (float) Math.cos(a) * rx, y = cy + (float) Math.sin(a) * ry;
                    if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
                }
                p.close(); break;
            }
            case 3: {
                float n = h * 0.32f;
                p.moveTo(0, 0); p.lineTo(w, 0); p.lineTo(w - n, h / 2); p.lineTo(w, h); p.lineTo(0, h); p.lineTo(n, h / 2); p.close(); break;
            }
            case 4: {
                p.moveTo(0, 0); p.lineTo(w, 0); p.lineTo(w, h * 0.55f); p.lineTo(w / 2, h); p.lineTo(0, h * 0.55f); p.close(); break;
            }
            default: {
                float s = h * 0.35f;
                p.moveTo(s, 0); p.lineTo(w, 0); p.lineTo(w - s, h); p.lineTo(0, h); p.close();
                fill = 0xFF000000; ink = color; break;
            }
        }
        // hard offset shadow
        cv.save();
        cv.translate(o, o);
        fillP.setColor(style == 5 ? color : 0xFF000000);
        if (style != 1) cv.drawPath(p, fillP);
        cv.restore();
        fillP.setColor(fill);
        cv.drawPath(p, fillP);
        strokeP.setColor(ink);
        cv.drawPath(p, strokeP);
        txt = style == 5 ? 0xFFFFFFFF : (style == 1 ? color == 0xFFFFFFFF ? 0xFF000000 : (light(color) ? 0xFF000000 : color) : (light(fill) ? 0xFF000000 : 0xFFFFFFFF));
        textP.setColor(txt);
        float by = style == 1 ? (h - Ui.dp(4)) / 2f : h / 2f;
        cv.drawText(text, w / 2f, by - (textP.ascent() + textP.descent()) / 2f, textP);
    }
}
