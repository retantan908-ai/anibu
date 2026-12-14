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

/** Clan ranking; members can found a clan, join one, or leave. */
final class ClansScreen extends Screen {
    ClansScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Clan Teratas", true));
        final LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(list);
        if (!Session.available) {
            list.addView(Rows.note(act, "Server belum diatur."));
            return sv;
        }
        if (Session.loggedIn() && Session.me != null) {
            if (Session.me.clanTag.isEmpty()) {
                list.addView(Rows.button(act, "+  Buat clan baru", new Runnable() {
                    @Override public void run() { act.push(new CreateClanScreen(act)); }
                }));
            } else {
                list.addView(Rows.button(act, "Clan saya [" + Session.me.clanTag + "]", new Runnable() {
                    @Override public void run() { act.push(new ClanDetailScreen(act, Session.me.clanTag)); }
                }));
                list.addView(Rows.softButton(act, "Keluar dari clan", new Runnable() {
                    @Override public void run() { setClan(""); }
                }));
            }
        }
        final LinearLayout items = new LinearLayout(act);
        items.setOrientation(LinearLayout.VERTICAL);
        list.addView(items);
        items.addView(Rows.note(act, "Memuat clan…"));
        Net.get("/clans", (res, err) -> {
            items.removeAllViews();
            if (err != null || res == null) {
                items.addView(Rows.note(act, "Clan gagal dimuat: " + err));
                return;
            }
            JSONArray arr = res.optJSONArray("clans");
            if (arr == null || arr.length() == 0) {
                items.addView(Rows.note(act, "Belum ada clan."));
                return;
            }
            for (int i = 0; i < arr.length(); i++) items.addView(row(i + 1, arr.optJSONObject(i)));
        });
        return sv;
    }

    private void setClan(final String tag) {
        if (Session.me == null) return;
        try {
            Net.post(tag.isEmpty() ? "/clans/leave" : "/clans/join", new JSONObject().put("tag", tag), (res, err) -> {
                if (err != null) { Ui.toast(act, "Gagal: " + err); return; }
                Session.apply(res.optJSONObject("user"), true);
                Ui.toast(act, tag.isEmpty() ? "Kamu keluar dari clan." : res.optBoolean("pending") ? "Permintaan gabung terkirim, tunggu persetujuan." : "Kamu bergabung ke clan [" + tag + "].");
                act.pop();
                act.push(new ClansScreen(act));
            });
        } catch (Exception e) { Ui.toast(act, "Gagal."); }
    }

    private View row(int rank, final JSONObject d) {
        LinearLayout r = new LinearLayout(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(12), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        r.setBackground(Ui.glass(18, false));
        int[] medal = rank == 1 ? new int[]{0xFFD4D4D4, 0xFF939393} : rank == 2 ? new int[]{0xFFE6E6F0, 0xFFA1A1A1}
                : rank == 3 ? new int[]{0xFFAFAFAF, 0xFF696969} : new int[]{0xFF373737, 0xFF222222};
        TextView m = Ui.text(act, String.valueOf(rank), 13, rank <= 3 ? 0xFF222222 : Color.WHITE, true);
        m.setGravity(Gravity.CENTER);
        m.setBackground(Ui.grad(medal, android.graphics.drawable.GradientDrawable.Orientation.TL_BR, 16, 1.5f, 0x88FFFFFF));
        r.addView(m, new LinearLayout.LayoutParams(Ui.dp(32), Ui.dp(32)));
        String photo = d.optString("photo");
        if (photo != null && !photo.isEmpty()) {
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(40));
            pp.leftMargin = Ui.dp(10);
            r.addView(new AvatarView(act, 40).bind(d.optString("name"), photo, ""), pp);
        }
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(12), 0, 0, 0);
        String name = d.optString("name", "Clan");
        String tag = d.optString("tag");
        tx.addView(Ui.text(act, tag.isEmpty() ? name : name + "  [" + tag + "]", 14.5f, Color.WHITE, true));
        long lv = d.optLong("level", 1), pts = d.optLong("points"), mem = d.optLong("members");
        tx.addView(Ui.text(act, "Lv. " + lv + "  •  " + Ui.compact(pts) + " poin  •  " + mem + " anggota",
                12, Ui.MUTED, false));
        String desc = d.optString("desc");
        if (!desc.isEmpty()) {
            TextView dt = Ui.text(act, desc, 11.5f, 0xFFCECECE, false);
            dt.setMaxLines(2);
            tx.addView(dt);
        }
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        final String clanTag = tag;
        if (Session.loggedIn() && Session.me != null && Session.me.clanTag.isEmpty() && !clanTag.isEmpty()) {
            TextView join = Ui.text(act, "Gabung", 12, Color.WHITE, true);
            join.setPadding(Ui.dp(12), Ui.dp(7), Ui.dp(12), Ui.dp(7));
            join.setBackground(Ui.round(0xFF565656, 14, 1, 0xFFAFAFAF));
            join.setOnClickListener(v -> setClan(clanTag));
            r.addView(join);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        r.setLayoutParams(lp);
        if (!clanTag.isEmpty()) r.setOnClickListener(v -> act.push(new ClanDetailScreen(act, clanTag)));
        return r;
    }
}
