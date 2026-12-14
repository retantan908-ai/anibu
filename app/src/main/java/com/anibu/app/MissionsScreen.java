package com.anibu.app;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Daily and weekly missions plus the daily check-in. */
final class MissionsScreen extends Screen {
    private LinearLayout box;

    MissionsScreen(MainActivity a) { super(a); }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Misi", true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(14), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    @Override void onShow() { load(); }

    private void load() {
        if (!Session.loggedIn()) { box.removeAllViews(); box.addView(Rows.note(act, "Masuk dulu untuk mengerjakan misi.")); return; }
        Net.get("/missions", (res, err) -> {
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, "Misi gagal dimuat: " + err)); return; }
            box.addView(checkin());
            Rows.gap(box, 10);
            section("Misi harian", "d", res.optJSONArray("missions"));
            section("Misi mingguan", "w", res.optJSONArray("missions"));
        });
    }

    private View checkin() {
        LinearLayout c = new LinearLayout(act);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
        c.setBackground(Ui.grad(new int[]{0xF0353535, 0xF0191919}, GradientDrawable.Orientation.LEFT_RIGHT, 20, 1, Ui.STROKE));
        c.addView(new IconView(act, IconView.GIFT, 0xFFD4D4D4), new LinearLayout.LayoutParams(Ui.dp(30), Ui.dp(30)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(12), 0, 0, 0);
        tx.addView(Ui.text(act, "Absen harian", 15, Color.WHITE, true));
        tx.addView(Ui.text(act, Session.me != null && Session.me.premium ? "Premium aktif" : "Klaim hadiah tiap hari", 11.5f, Ui.MUTED, false));
        c.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        TextView b = Ui.text(act, "Absen", 13, Color.WHITE, true);
        b.setPadding(Ui.dp(16), Ui.dp(9), Ui.dp(16), Ui.dp(9));
        b.setBackground(Ui.round(0xFF565656, 14, 1, 0xFFAFAFAF));
        b.setOnClickListener(v -> Net.post("/daily", null, (res, err) -> {
            if (err != null) { Ui.toast(act, err); return; }
            if (res.optJSONObject("user") != null) Session.apply(res.optJSONObject("user"), true);
            JSONObject rw = res.optJSONObject("reward");
            Ui.toast(act, rw == null ? "Absen berhasil." : "+" + rw.optLong("anicoin") + " Anicoin, +" + rw.optLong("exp") + " EXP");
            load();
        }));
        c.addView(b);
        return c;
    }

    private void section(String title, String period, JSONArray all) {
        TextView h = Ui.text(act, title, 15, Color.WHITE, true);
        h.setPadding(Ui.dp(2), Ui.dp(6), 0, Ui.dp(8));
        box.addView(h);
        for (int i = 0; i < all.length(); i++) {
            final JSONObject m = all.optJSONObject(i);
            if (!period.equals(m.optString("period"))) continue;
            LinearLayout c = new LinearLayout(act);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
            c.setBackground(Ui.glass(18, false));
            LinearLayout top = new LinearLayout(act);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(Ui.text(act, m.optString("title"), 13.5f, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
            final boolean done = m.optLong("progress") >= m.optLong("goal"), claimed = m.optBoolean("claimed");
            TextView b = Ui.text(act, claimed ? "Diambil" : done ? "Klaim" : m.optLong("progress") + "/" + m.optLong("goal"), 12, Color.WHITE, true);
            b.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(12), Ui.dp(6));
            b.setBackground(Ui.round(claimed ? 0x553D3D3D : done ? 0xFF767676 : 0x662C2C2C, 12, 1, 0x66FFFFFF));
            if (done && !claimed) b.setOnClickListener(v -> {
                try {
                    Net.post("/missions/claim", new JSONObject().put("id", m.optString("id")), (res, err) -> {
                        if (err != null) { Ui.toast(act, err); return; }
                        Session.apply(res.optJSONObject("user"), true);
                        JSONObject rw = res.optJSONObject("reward");
                        Ui.toast(act, "+" + rw.optLong("anicoin") + " Anicoin, +" + rw.optLong("exp") + " EXP");
                        load();
                    });
                } catch (Exception ignored) { }
            });
            top.addView(b);
            c.addView(top);
            LinearLayout track = new LinearLayout(act);
            track.setBackground(Ui.round(0x33FFFFFF, 4, 0, 0));
            float pct = Math.max(0.02f, Math.min(1f, m.optLong("progress") / (float) Math.max(1, m.optLong("goal"))));
            View fill = new View(act);
            fill.setBackground(Ui.grad(new int[]{0xFF636363, 0xFFA2A2A2, 0xFFD4D4D4}, GradientDrawable.Orientation.LEFT_RIGHT, 4, 0, 0));
            track.addView(fill, new LinearLayout.LayoutParams(0, -1, pct));
            track.addView(new View(act), new LinearLayout.LayoutParams(0, -1, 1f - pct));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, Ui.dp(7));
            tp.topMargin = Ui.dp(9);
            c.addView(track, tp);
            TextView rw = Ui.text(act, "Hadiah: " + m.optLong("coins") + " Anicoin + " + m.optLong("exp") + " EXP", 11, 0xFFD4D4D4, false);
            rw.setPadding(0, Ui.dp(6), 0, 0);
            c.addView(rw);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(8);
            box.addView(c, lp);
        }
    }
}
