package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/** Vector icons drawn on a 24x24 grid, so every phone shows the same shapes (no font glyphs). */
public final class IconView extends View {
    public static final int HOME = 0, COMPASS = 1, SPARKLE = 2, CHAT = 3, USER = 4, SEARCH = 5,
            BELL = 6, STAR = 7, COIN = 8, DIAMOND = 9, PLAY = 10, CHECK = 11, CHEVRON = 12,
            SEND = 13, BACK = 14, CLOSE = 15, SHIELD = 16, TROPHY = 17, LOGOUT = 18, PLUS = 19,
            BAG = 20, TARGET = 21, BOOKMARK = 22, HEART = 23, UPLOAD = 24, TRASH = 25, GIFT = 26,
            BOOK = 27, CLAPPER = 28, PEOPLE = 29, FILM = 30, LINK = 31;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int type;
    private int color;
    private boolean filled;

    public IconView(Context c, int type, int color) {
        super(c);
        this.type = type;
        this.color = color;
    }

    public IconView set(int type, int color, boolean filled) {
        this.type = type;
        this.color = color;
        this.filled = filled;
        invalidate();
        return this;
    }

    private void stroke(float w) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
    }

    private void fill(int c) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(c);
    }

    private void fillStroke(float w) {
        stroke(w);
        p.setStyle(Paint.Style.FILL_AND_STROKE);
    }

    private static Path sparkle(float cx, float cy, float r) {
        Path s = new Path();
        float k = r * 0.12f;
        s.moveTo(cx, cy - r);
        s.quadTo(cx + k, cy - k, cx + r, cy);
        s.quadTo(cx + k, cy + k, cx, cy + r);
        s.quadTo(cx - k, cy + k, cx - r, cy);
        s.quadTo(cx - k, cy - k, cx, cy - r);
        s.close();
        return s;
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float s = Math.min(w, h) / 24f;
        c.save();
        c.translate((w - 24 * s) / 2f, (h - 24 * s) / 2f);
        c.scale(s, s);
        Path path = new Path();
        switch (type) {
            case HOME:
                if (filled) {
                    path.moveTo(12, 3.5f); path.lineTo(21, 11.5f); path.lineTo(18.5f, 11.5f);
                    path.lineTo(18.5f, 20); path.lineTo(14, 20); path.lineTo(14, 14.5f);
                    path.lineTo(10, 14.5f); path.lineTo(10, 20); path.lineTo(5.5f, 20);
                    path.lineTo(5.5f, 11.5f); path.lineTo(3, 11.5f); path.close();
                    fillStroke(1.6f);
                } else {
                    path.moveTo(3, 11.5f); path.lineTo(12, 3.5f); path.lineTo(21, 11.5f);
                    path.moveTo(5.5f, 10); path.lineTo(5.5f, 20); path.lineTo(10, 20);
                    path.lineTo(10, 14.5f); path.lineTo(14, 14.5f); path.lineTo(14, 20);
                    path.lineTo(18.5f, 20); path.lineTo(18.5f, 10);
                    stroke(1.9f);
                }
                c.drawPath(path, p);
                break;
            case COMPASS:
                stroke(1.9f);
                c.drawCircle(12, 12, 9, p);
                path.moveTo(15.8f, 8.2f); path.lineTo(13.6f, 13.6f);
                path.lineTo(8.2f, 15.8f); path.lineTo(10.4f, 10.4f); path.close();
                if (filled) p.setStyle(Paint.Style.FILL_AND_STROKE);
                c.drawPath(path, p);
                break;
            case SPARKLE:
                fill(color);
                c.drawPath(sparkle(11, 13, 9), p);
                c.drawPath(sparkle(19, 5, 3.6f), p);
                break;
            case CHAT:
                path.moveTo(4, 5.5f); path.quadTo(4, 4, 5.5f, 4); path.lineTo(18.5f, 4);
                path.quadTo(20, 4, 20, 5.5f); path.lineTo(20, 14.5f); path.quadTo(20, 16, 18.5f, 16);
                path.lineTo(10, 16); path.lineTo(6, 20); path.lineTo(6, 16); path.lineTo(5.5f, 16);
                path.quadTo(4, 16, 4, 14.5f); path.close();
                if (filled) fillStroke(1.6f); else stroke(1.9f);
                c.drawPath(path, p);
                fill(filled ? Color.argb(255, 20, 12, 36) : color);
                c.drawCircle(8.5f, 10, 1.1f, p);
                c.drawCircle(12, 10, 1.1f, p);
                c.drawCircle(15.5f, 10, 1.1f, p);
                break;
            case USER:
                if (filled) fillStroke(1.9f); else stroke(1.9f);
                c.drawCircle(12, 8, 3.8f, p);
                stroke(1.9f);
                path.moveTo(4.5f, 20.5f); path.quadTo(4.5f, 14, 12, 14); path.quadTo(19.5f, 14, 19.5f, 20.5f);
                c.drawPath(path, p);
                break;
            case SEARCH:
                stroke(2f);
                c.drawCircle(10.5f, 10.5f, 6.5f, p);
                c.drawLine(15.5f, 15.5f, 20.5f, 20.5f, p);
                break;
            case BELL:
                stroke(1.9f);
                path.moveTo(6, 16.5f); path.lineTo(6, 11); path.quadTo(6, 5, 12, 5);
                path.quadTo(18, 5, 18, 11); path.lineTo(18, 16.5f); path.lineTo(19.5f, 18);
                path.lineTo(4.5f, 18); path.close();
                c.drawPath(path, p);
                Path clap = new Path();
                clap.moveTo(10, 20.5f); clap.quadTo(12, 22.5f, 14, 20.5f);
                clap.moveTo(12, 3); clap.lineTo(12, 5);
                c.drawPath(clap, p);
                break;
            case STAR: {
                Path st = new Path();
                for (int i = 0; i < 10; i++) {
                    double ang = Math.toRadians(-90 + i * 36);
                    float r = (i % 2 == 0) ? 10f : 4.4f;
                    float x = (float) (12 + r * Math.cos(ang));
                    float y = (float) (12.6f + r * Math.sin(ang));
                    if (i == 0) st.moveTo(x, y); else st.lineTo(x, y);
                }
                st.close();
                p.setShader(new LinearGradient(0, 2, 24, 22, 0xFFD6B8FF, 0xFF8A4DF0, Shader.TileMode.CLAMP));
                p.setStyle(Paint.Style.FILL_AND_STROKE);
                p.setStrokeWidth(1.4f);
                p.setStrokeJoin(Paint.Join.ROUND);
                c.drawPath(st, p);
                p.setShader(null);
                break;
            }
            case COIN:
                fill(0xFFFFC83D);
                c.drawCircle(12, 12, 10, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f);
                p.setColor(0xFFD58A10);
                c.drawCircle(12, 12, 7, p);
                fill(0xFFD58A10);
                p.setTextAlign(Paint.Align.CENTER);
                p.setFakeBoldText(true);
                p.setTextSize(10);
                c.drawText("$", 12, 15.4f, p);
                p.setFakeBoldText(false);
                break;
            case DIAMOND:
                p.setShader(new LinearGradient(2, 2, 22, 22, 0xFFA8E6FF, 0xFF3E7BFF, Shader.TileMode.CLAMP));
                p.setStyle(Paint.Style.FILL);
                c.drawPath(sparkle(12, 12, 11), p);
                p.setShader(null);
                break;
            case PLAY:
                fill(color);
                path.moveTo(7, 4.5f); path.lineTo(19.5f, 12); path.lineTo(7, 19.5f); path.close();
                c.drawPath(path, p);
                break;
            case CHECK:
                fill(0xFF6C63FF);
                c.drawCircle(12, 12, 10, p);
                stroke(2.3f);
                p.setColor(Color.WHITE);
                path.moveTo(7.5f, 12.4f); path.lineTo(10.6f, 15.5f); path.lineTo(16.6f, 8.8f);
                c.drawPath(path, p);
                break;
            case CHEVRON:
                stroke(2.2f);
                path.moveTo(9, 5.5f); path.lineTo(15.5f, 12); path.lineTo(9, 18.5f);
                c.drawPath(path, p);
                break;
            case BACK:
                stroke(2.2f);
                path.moveTo(15, 5.5f); path.lineTo(8.5f, 12); path.lineTo(15, 18.5f);
                c.drawPath(path, p);
                break;
            case SEND:
                fillStroke(1.6f);
                path.moveTo(3.5f, 11); path.lineTo(20.5f, 3.5f); path.lineTo(14, 20.5f);
                path.lineTo(11.5f, 13.5f); path.close();
                c.drawPath(path, p);
                break;
            case CLOSE:
                stroke(2.2f);
                c.drawLine(6, 6, 18, 18, p);
                c.drawLine(18, 6, 6, 18, p);
                break;
            case SHIELD:
                stroke(1.9f);
                path.moveTo(12, 3); path.lineTo(19.5f, 6); path.lineTo(19.5f, 12);
                path.quadTo(19.5f, 18, 12, 21); path.quadTo(4.5f, 18, 4.5f, 12);
                path.lineTo(4.5f, 6); path.close();
                c.drawPath(path, p);
                Path ck = new Path();
                ck.moveTo(9, 12); ck.lineTo(11.2f, 14.2f); ck.lineTo(15, 10);
                c.drawPath(ck, p);
                break;
            case TROPHY:
                stroke(1.9f);
                path.moveTo(8, 4); path.lineTo(16, 4); path.lineTo(16, 10);
                path.quadTo(16, 14, 12, 14); path.quadTo(8, 14, 8, 10); path.close();
                path.moveTo(8, 6); path.lineTo(5, 6); path.quadTo(5, 10, 8, 10.5f);
                path.moveTo(16, 6); path.lineTo(19, 6); path.quadTo(19, 10, 16, 10.5f);
                path.moveTo(12, 14); path.lineTo(12, 17.5f);
                path.moveTo(9.5f, 17.5f); path.lineTo(14.5f, 17.5f);
                path.moveTo(8.5f, 20.5f); path.lineTo(15.5f, 20.5f);
                c.drawPath(path, p);
                break;
            case LOGOUT:
                stroke(2f);
                path.moveTo(10, 4); path.lineTo(5, 4); path.lineTo(5, 20); path.lineTo(10, 20);
                path.moveTo(9.5f, 12); path.lineTo(20, 12);
                path.moveTo(16, 8); path.lineTo(20, 12); path.lineTo(16, 16);
                c.drawPath(path, p);
                break;
            case PLUS:
                stroke(2.2f);
                c.drawLine(12, 5, 12, 19, p);
                c.drawLine(5, 12, 19, 12, p);
                break;
            case BAG:
                stroke(1.9f);
                path.moveTo(5, 8); path.lineTo(19, 8); path.lineTo(18, 20); path.lineTo(6, 20); path.close();
                path.moveTo(9, 8); path.quadTo(9, 3.5f, 12, 3.5f); path.quadTo(15, 3.5f, 15, 8);
                c.drawPath(path, p);
                break;
            case TARGET:
                stroke(1.9f);
                c.drawCircle(12, 12, 8.5f, p);
                c.drawCircle(12, 12, 4.5f, p);
                fill(color);
                c.drawCircle(12, 12, 1.4f, p);
                break;
            case BOOKMARK:
                stroke(1.9f);
                path.moveTo(6.5f, 3.5f); path.lineTo(17.5f, 3.5f); path.lineTo(17.5f, 20.5f);
                path.lineTo(12, 16); path.lineTo(6.5f, 20.5f); path.close();
                if (filled) p.setStyle(Paint.Style.FILL_AND_STROKE);
                c.drawPath(path, p);
                break;
            case HEART:
                fillStroke(1.4f);
                path.moveTo(12, 20.5f);
                path.cubicTo(3, 14, 3.5f, 6, 8.5f, 5.5f);
                path.cubicTo(10.3f, 5.4f, 11.5f, 6.4f, 12, 7.6f);
                path.cubicTo(12.5f, 6.4f, 13.7f, 5.4f, 15.5f, 5.5f);
                path.cubicTo(20.5f, 6, 21, 14, 12, 20.5f);
                c.drawPath(path, p);
                break;
            case UPLOAD:
                stroke(2f);
                path.moveTo(12, 16); path.lineTo(12, 5);
                path.moveTo(7.5f, 9); path.lineTo(12, 4.5f); path.lineTo(16.5f, 9);
                path.moveTo(5, 15); path.lineTo(5, 19.5f); path.lineTo(19, 19.5f); path.lineTo(19, 15);
                c.drawPath(path, p);
                break;
            case TRASH:
                stroke(1.9f);
                path.moveTo(5, 7); path.lineTo(19, 7);
                path.moveTo(9.5f, 7); path.lineTo(9.5f, 4.5f); path.lineTo(14.5f, 4.5f); path.lineTo(14.5f, 7);
                path.moveTo(7, 7); path.lineTo(8, 20); path.lineTo(16, 20); path.lineTo(17, 7);
                c.drawPath(path, p);
                break;
            case GIFT:
                stroke(1.9f);
                path.moveTo(4.5f, 10); path.lineTo(19.5f, 10); path.lineTo(19.5f, 20); path.lineTo(4.5f, 20); path.close();
                path.moveTo(3.5f, 7); path.lineTo(20.5f, 7); path.lineTo(20.5f, 10); path.lineTo(3.5f, 10); path.close();
                path.moveTo(12, 7); path.lineTo(12, 20);
                path.moveTo(12, 7); path.cubicTo(8, 7, 7, 3, 9.5f, 3.5f); path.cubicTo(11.5f, 4, 12, 7, 12, 7);
                path.moveTo(12, 7); path.cubicTo(16, 7, 17, 3, 14.5f, 3.5f); path.cubicTo(12.5f, 4, 12, 7, 12, 7);
                c.drawPath(path, p);
                break;
            case BOOK:
                stroke(1.9f);
                path.moveTo(12, 6.5f); path.cubicTo(9.5f, 4.5f, 6, 4.5f, 3.5f, 5.5f); path.lineTo(3.5f, 18.5f); path.cubicTo(6, 17.5f, 9.5f, 17.5f, 12, 19.5f);
                path.cubicTo(14.5f, 17.5f, 18, 17.5f, 20.5f, 18.5f); path.lineTo(20.5f, 5.5f); path.cubicTo(18, 4.5f, 14.5f, 4.5f, 12, 6.5f);
                path.moveTo(12, 6.5f); path.lineTo(12, 19.5f);
                c.drawPath(path, p);
                break;
            case CLAPPER:
                stroke(1.9f);
                path.moveTo(4, 10); path.lineTo(20, 10); path.lineTo(20, 19.5f); path.lineTo(4, 19.5f); path.close();
                path.moveTo(4, 10); path.lineTo(3.2f, 6.2f); path.lineTo(19.5f, 4); path.lineTo(20, 8);
                path.moveTo(8, 5.5f); path.lineTo(10, 9.2f); path.moveTo(12.5f, 4.9f); path.lineTo(14.5f, 8.6f);
                c.drawPath(path, p);
                break;
            case PEOPLE:
                stroke(1.9f);
                c.drawCircle(9, 8.5f, 3.2f, p);
                c.drawCircle(17, 9.5f, 2.5f, p);
                path.moveTo(3, 19.5f); path.cubicTo(3, 14.5f, 15, 14.5f, 15, 19.5f);
                path.moveTo(15.5f, 14.2f); path.cubicTo(19.5f, 13.8f, 21.5f, 16, 21.5f, 19);
                c.drawPath(path, p);
                break;
            case FILM:
                stroke(1.9f);
                path.moveTo(4, 4.5f); path.lineTo(20, 4.5f); path.lineTo(20, 19.5f); path.lineTo(4, 19.5f); path.close();
                path.moveTo(8, 4.5f); path.lineTo(8, 19.5f); path.moveTo(16, 4.5f); path.lineTo(16, 19.5f);
                path.moveTo(4, 9.5f); path.lineTo(8, 9.5f); path.moveTo(4, 14.5f); path.lineTo(8, 14.5f);
                path.moveTo(16, 9.5f); path.lineTo(20, 9.5f); path.moveTo(16, 14.5f); path.lineTo(20, 14.5f);
                c.drawPath(path, p);
                break;
            default:
                break;
        }
        c.restore();
    }
}
