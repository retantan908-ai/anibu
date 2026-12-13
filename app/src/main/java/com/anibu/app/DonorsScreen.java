package com.anibu.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Top donors (from Trakteer) and a button that opens the Trakteer page. */
final class DonorsScreen extends Screen {
    private LinearLayout box;

    DonorsScreen(MainActivity a) { super(a); }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Top Donatur", true));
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
        Net.get("/donors", (res, err) -> {
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, "Gagal memuat: " + err)); return; }
            final String link = res.optString("link");
            LinearLayout hero = new LinearLayout(act);
            hero.setOrientation(LinearLayout.VERTICAL);
            hero.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(16));
            hero.setBackground(Ui.grad(new int[]{0xF0B03A6A, 0xF03A1D80}, GradientDrawable.Orientation.TL_BR, 22, 1, Ui.STROKE));
            LinearLayout t = new LinearLayout(act);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.addView(new IconView(act, IconView.HEART, 0xFFFF7AA8), new LinearLayout.LayoutParams(Ui.dp(24), Ui.dp(24)));
            TextView tt = Ui.text(act, "Dukung Anibu", 17, Color.WHITE, true);
            tt.setPadding(Ui.dp(8), 0, 0, 0);
            t.addView(tt);
            hero.addView(t);
            TextView d = Ui.text(act, "Donasi lewat Trakteer. Tulis \"ID " + (Session.me == null ? "kamu" : String.valueOf(Session.me.numId))
                    + "\" di pesan donasi supaya donasimu tercatat di akunmu dan dapat Premium (centang biru + stiker) bila memenuhi syarat.", 12, 0xFFF0E4FF, false);
            d.setPadding(0, Ui.dp(8), 0, Ui.dp(12));
            hero.addView(d);
            hero.addView(Rows.button(act, "Donasi di Trakteer", new Runnable() {
                @Override public void run() {
                    try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); } catch (Exception e) { Ui.toast(act, "Tidak bisa membuka link."); }
                }
            }));
            box.addView(hero);
            Rows.gap(box, 14);
            TextView h = Ui.text(act, "Top 10 donatur", 15, Color.WHITE, true);
            h.setPadding(Ui.dp(2), 0, 0, Ui.dp(8));
            box.addView(h);
            JSONArray top = res.optJSONArray("top");
            if (top.length() == 0) box.addView(Rows.note(act, "Belum ada donatur. Jadilah yang pertama!"));
            for (int i = 0; i < top.length(); i++) {
                JSONObject o = top.optJSONObject(i);
                LinearLayout r = new LinearLayout(act);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(Ui.dp(12), Ui.dp(9), Ui.dp(14), Ui.dp(9));
                r.setBackground(Ui.glass(16, false));
                TextView no = Ui.text(act, String.valueOf(i + 1), 16, i == 0 ? 0xFFFFD36B : i == 1 ? 0xFFD8DCE6 : i == 2 ? 0xFFE0A070 : 0xFFABA4BC, true);
                no.setGravity(Gravity.CENTER);
                r.addView(no, new LinearLayout.LayoutParams(Ui.dp(26), -2));
                JSONObject us = o.optJSONObject("user");
                if (us != null) {
                    r.addView(new AvatarView(act, 36).bind(us.optString("username"), us.optString("photo"), us.optString("border"), us.optString("bf")),
                            new LinearLayout.LayoutParams(Ui.dp(36), Ui.dp(36)));
                }
                TextView nm = Ui.text(act, o.optString("name"), 14, Color.WHITE, true);
                nm.setPadding(Ui.dp(10), 0, 0, 0);
                r.addView(nm, new LinearLayout.LayoutParams(0, -2, 1));
                r.addView(Ui.text(act, "Rp" + String.format(java.util.Locale.US, "%,d", o.optLong("total")).replace(',', '.'), 13, 0xFFFFD36B, true));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = Ui.dp(7);
                box.addView(r, lp);
            }
        });
    }
}
