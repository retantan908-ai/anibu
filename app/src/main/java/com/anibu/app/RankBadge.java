package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/** Hex-plate rank tag (Pendatang ... Celestial). Colours follow the tier, drawn in code so it stays sharp. */
final class RankBadge extends View {
    static final int[] LEVELS = {5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 125, 150, 200, 300, 500};
    static final String[] NAMES = {"Pendatang", "Pemula", "Anggota", "Penggemar", "Aktif", "VIP", "Elite", "Legend", "Dewa", "Master",
            "Shinobi", "Immortal", "Nebula", "Sovereign", "Apex", "Celestial"};
    static final int[] COLORS = {0xFFCFD3E0, 0xFF8FB4FF, 0xFFFF9A2E, 0xFF2EE06B, 0xFF2E8DFF, 0xFFB04DFF, 0xFFFF4DB8, 0xFFFFC82E,
            0xFFFF3B3B, 0xFF7B4DFF, 0xFF2ED8FF, 0xFFFF8A1F, 0xFF6A4DFF, 0xFFF2F2FF, 0xFFFF2E3E, 0xFFA97CFF};

    static int index(long level) {
        int r = -1;
        for (int i = 0; i < LEVELS.length; i++) if (level >= LEVELS[i]) r = i;
        return r;
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int idx;
    private String label = "";
    private boolean showLevel;
    private final float textSp;

    RankBadge(Context c, int idx, float textSp) {
        super(c);
        this.idx = idx;
        this.textSp = textSp;
        label = idx < 0 ? "Newbie" : NAMES[idx];
    }

    RankBadge withLevelLabel(String s) { label = s; return this; }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        p.setTextSize(Ui.dp(textSp));
        p.setFakeBoldText(true);
        int w = (int) (p.measureText(label) + Ui.dp(textSp * 2.4f)) + Ui.dp(10);
        setMeasuredDimension(w, Ui.dp(textSp * 1.9f + 2));
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), k = h * 0.32f;
        int col = idx < 0 ? 0xFF8B86A0 : COLORS[idx];
        path.reset();
        path.moveTo(k, 1); path.lineTo(w - k, 1); path.lineTo(w - 1, h / 2f); path.lineTo(w - k, h - 1);
        path.lineTo(k, h - 1); path.lineTo(1, h / 2f); path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, (col & 0x00FFFFFF) | 0x66000000, 0xCC0A0714, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(1.2f));
        p.setColor(col);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(idx < 0 ? 0xFFD8D4E6 : lighten(col));
        p.setTextSize(Ui.dp(textSp));
        p.setFakeBoldText(true);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(label.toUpperCase(java.util.Locale.ROOT), w / 2f, h / 2f + Ui.dp(textSp) * 0.35f, p);
    }

    private static int lighten(int c) {
        int r = (((c >> 16) & 255) + 255) / 2, g = (((c >> 8) & 255) + 255) / 2, b = ((c & 255) + 255) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
