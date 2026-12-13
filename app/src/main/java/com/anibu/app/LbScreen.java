package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Leaderboard of the highest EXP (staff are not listed). */
final class LbScreen extends Screen {
    private LinearLayout box;

    LbScreen(MainActivity a) { super(a); }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Top EXP", true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(14), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        box.addView(Rows.note(act, "Memuat…"));
        return col;
    }

    @Override void onShow() {
        Net.get("/lb/exp", (res, err) -> {
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, "Gagal memuat: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) { box.addView(Rows.note(act, "Belum ada data.")); return; }
            for (int i = 0; i < a.length(); i++) {
                final JSONObject u = a.optJSONObject(i);
                LinearLayout r = new LinearLayout(act);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(Ui.dp(12), Ui.dp(9), Ui.dp(14), Ui.dp(9));
                r.setBackground(Ui.glass(16, false));
                TextView no = Ui.text(act, String.valueOf(i + 1), 16, i == 0 ? 0xFFFFD36B : i == 1 ? 0xFFD8DCE6 : i == 2 ? 0xFFE0A070 : 0xFFABA4BC, true);
                no.setGravity(Gravity.CENTER);
                r.addView(no, new LinearLayout.LayoutParams(Ui.dp(28), -2));
                r.addView(new AvatarView(act, 38).bind(u.optString("username"), u.optString("photo"), u.optString("border"), u.optString("bf")),
                        new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(38)));
                LinearLayout tx = new LinearLayout(act);
                tx.setOrientation(LinearLayout.VERTICAL);
                tx.setPadding(Ui.dp(10), 0, 0, 0);
                tx.addView(NameTag.make(act, u));
                tx.addView(Ui.text(act, "Level " + u.optInt("level"), 11, Ui.MUTED, false));
                r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
                r.addView(Ui.text(act, Ui.compact(u.optLong("exp")) + " EXP", 13, 0xFFB99BFF, true));
                r.setOnClickListener(v -> act.push(new UserProfileScreen(act, u.optLong("numId"))));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = Ui.dp(7);
                box.addView(r, lp);
            }
        });
    }
}
