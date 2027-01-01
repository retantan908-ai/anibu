package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** All 16 ranks, how many levels are left to each, and where you are now. */
final class RankScreen extends Screen {
    RankScreen(MainActivity a) { super(a); }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Pangkat", true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(2), Ui.dp(16), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        long lv = Session.me == null ? 1 : Session.me.level();
        int cur = RankBadge.index(lv);
        TextView now = Ui.text(act, "Pangkat sekarang: " + (cur < 0 ? "belum ada" : RankBadge.NAMES[cur]) + "  •  Level " + lv, 13, 0xFFCCCCCC, false);
        now.setPadding(0, 0, 0, Ui.dp(12));
        box.addView(now);
        for (int i = 0; i < RankBadge.NAMES.length; i++) {
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(12), Ui.dp(12), Ui.dp(12), Ui.dp(12));
            if (i == cur) row.setBackground(Ui.round(Ui.PANEL_2, 14, 1, Ui.PURPLE));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
            row.addView(new RankBadge(act, i, 12), bp);
            View sp = new View(act);
            row.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
            long need = RankBadge.LEVELS[i] - lv;
            TextView t = Ui.text(act, need <= 0 ? "Tercapai" : need + " level lagi", 12.5f, need <= 0 ? 0xFFB7B7B7 : 0xFFA5A5A5, false);
            row.addView(t);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(6);
            box.addView(row, lp);
        }
        TextView foot = Ui.text(act, "Level naik tiap 300 EXP. EXP didapat dari nonton, misi, dan absen harian.", 11.5f, Ui.MUTED, false);
        foot.setPadding(0, Ui.dp(8), 0, 0);
        box.addView(foot);
        return col;
    }
}
