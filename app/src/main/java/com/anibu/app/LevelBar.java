package com.anibu.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Level card piece: "Lv. n" to "Lv. n+1" with a rainbow bar showing EXP progress (300 EXP per level). */
final class LevelBar {
    static final int PER_LEVEL = 300;

    private LevelBar() {}

    static View make(Context c, long exp) {
        long into = exp % PER_LEVEL;
        long lv = 1 + exp / PER_LEVEL;
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(12));
        box.setBackground(Ui.round(0x55201838, 16, 1, 0x554F3C70));

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView l = Ui.text(c, "Level " + lv, 14, Color.WHITE, true);
        head.addView(l, new LinearLayout.LayoutParams(0, -2, 1));
        TextView r = Ui.text(c, into + " / " + PER_LEVEL + " EXP", 12, 0xFFE3D5FF, false);
        head.addView(r);
        box.addView(head);

        LinearLayout track = new LinearLayout(c);
        track.setBackground(Ui.round(0x33FFFFFF, 5, 0, 0));
        float pct = Math.max(0.03f, Math.min(1f, into / (float) PER_LEVEL));
        View fill = new View(c);
        fill.setBackground(Ui.grad(new int[]{0xFFFF5C7A, 0xFFFFB347, 0xFFFFE66D, 0xFF5CE08B, 0xFF4FC3FF, 0xFFA77BFF},
                GradientDrawable.Orientation.LEFT_RIGHT, 5, 0, 0));
        track.addView(fill, new LinearLayout.LayoutParams(0, -1, pct));
        track.addView(new View(c), new LinearLayout.LayoutParams(0, -1, 1f - pct));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, Ui.dp(10));
        tp.topMargin = Ui.dp(8);
        box.addView(track, tp);

        TextView foot = Ui.text(c, (PER_LEVEL - into) + " EXP lagi menuju Level " + (lv + 1), 11, Ui.MUTED, false);
        foot.setPadding(0, Ui.dp(6), 0, 0);
        box.addView(foot);
        return box;
    }
}
