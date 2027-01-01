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

/** Inbox: the people you have private messages with. */
final class DmListScreen extends Screen {
    private LinearLayout box;

    DmListScreen(MainActivity a) { super(a); }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Pesan", true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(14), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    @Override void onShow() {
        if (!Session.loggedIn()) { box.removeAllViews(); box.addView(Rows.note(act, "Masuk dulu untuk melihat pesan.")); return; }
        Net.get("/dm", (res, err) -> {
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, "Gagal memuat: " + err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) {
                box.addView(Rows.note(act, "Belum ada pesan. Buka profil seseorang lalu tekan Kirim pesan."));
                return;
            }
            for (int i = 0; i < a.length(); i++) {
                final JSONObject it = a.optJSONObject(i), u = it.optJSONObject("user");
                LinearLayout r = new LinearLayout(act);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(Ui.dp(14), Ui.dp(15), Ui.dp(14), Ui.dp(15));
                r.setBackground(Ui.glass(16, false));
                r.addView(new AvatarView(act, 42).bind(u.optString("username"), u.optString("photo"), u.optString("border"), u.optString("bf")),
                        new LinearLayout.LayoutParams(Ui.dp(42), Ui.dp(42)));
                LinearLayout tx = new LinearLayout(act);
                tx.setOrientation(LinearLayout.VERTICAL);
                tx.setPadding(Ui.dp(10), 0, 0, 0);
                tx.addView(Ui.text(act, u.optString("username"), 14, Color.WHITE, true));
                TextView last = Ui.text(act, (it.optBoolean("mine") ? "Kamu: " : "") + it.optString("last"), 12, Ui.MUTED, false);
                last.setMaxLines(2);
                last.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tx.addView(last);
                r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
                int un = it.optInt("unread");
                if (un > 0) {
                    TextView b = Ui.text(act, String.valueOf(un), 11, Color.WHITE, true);
                    b.setGravity(Gravity.CENTER);
                    b.setPadding(Ui.dp(7), Ui.dp(2), Ui.dp(7), Ui.dp(2));
                    b.setBackground(Ui.round(0xFFCF305B, 10, 0, 0));
                    r.addView(b);
                }
                r.setOnClickListener(v -> act.push(new DmScreen(act, u.optLong("numId"))));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = Ui.dp(7);
                box.addView(r, lp);
            }
        });
    }
}
