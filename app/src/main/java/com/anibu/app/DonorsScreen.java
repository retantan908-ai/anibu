package com.anibu.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.widget.EditText;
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
            hero.setBackground(Ui.grad(new int[]{Ui.PURPLE_DEEP, Ui.PANEL}, GradientDrawable.Orientation.TL_BR, 22, 1, Ui.STROKE));
            LinearLayout t = new LinearLayout(act);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.addView(new IconView(act, IconView.HEART, 0xFFA7A7A7), new LinearLayout.LayoutParams(Ui.dp(24), Ui.dp(24)));
            TextView tt = Ui.text(act, "Dukung NexaStream", 17, Color.WHITE, true);
            tt.setPadding(Ui.dp(8), 0, 0, 0);
            t.addView(tt);
            hero.addView(t);
            TextView d = Ui.text(act, "Donasi lewat Trakteer. Tulis \"ID " + (Session.me == null ? "kamu" : String.valueOf(Session.me.numId))
                    + "\" di pesan donasi supaya donasimu tercatat di akunmu dan dapat Premium (centang biru + stiker) bila memenuhi syarat.", 12, 0xFFEBEBEB, false);
            d.setPadding(0, Ui.dp(8), 0, Ui.dp(12));
            hero.addView(d);
            hero.addView(Rows.button(act, "Donasi di Trakteer", new Runnable() {
                @Override public void run() {
                    try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); } catch (Exception e) { Ui.toast(act, "Tidak bisa membuka link."); }
                }
            }));
            box.addView(hero);
            Rows.gap(box, 14);
            addQris();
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
                TextView no = Ui.text(act, String.valueOf(i + 1), 16, i == 0 ? 0xFFD4D4D4 : i == 1 ? 0xFFDCDCDC : i == 2 ? 0xFFAEAEAE : 0xFFA9A9A9, true);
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
                r.addView(Ui.text(act, "Rp" + String.format(java.util.Locale.US, "%,d", o.optLong("total")).replace(',', '.'), 13, 0xFFD4D4D4, true));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = Ui.dp(7);
                box.addView(r, lp);
            }
        });
    }

    private long qrisAmount = 10000;
    private EditText customField;

    private void addQris() {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(16));
        c.setBackground(Ui.glass(22, false));
        c.addView(Ui.text(act, "Donasi lewat QRIS", 16, Color.WHITE, true));
        TextView d = Ui.text(act, "1) Pilih nominal  2) Scan QR dengan e-wallet / m-banking  3) Tekan \"Saya sudah bayar\". Admin akan mengecek lalu meng-ACC, dan namamu masuk Top Donatur.", 12, 0xFFCCCCCC, false);
        d.setPadding(0, Ui.dp(6), 0, Ui.dp(10));
        c.addView(d);
        final long[] amounts = {5000, 10000, 25000, 50000, 100000};
        FlowLayout flow = new FlowLayout(act);
        final TextView[] chips = new TextView[amounts.length];
        for (int i = 0; i < amounts.length; i++) {
            final long v = amounts[i];
            final int idx = i;
            TextView t = Ui.text(act, "Rp" + String.format(java.util.Locale.US, "%,d", v).replace(',', '.'), 13, Color.WHITE, true);
            t.setPadding(Ui.dp(14), Ui.dp(8), Ui.dp(14), Ui.dp(8));
            chips[i] = t;
            t.setOnClickListener(x -> {
                qrisAmount = v;
                for (int k = 0; k < chips.length; k++) chips[k].setBackground(Ui.round(k == idx ? 0xFF565656 : 0x66383838, 14, 1, 0x886F6F6F));
            });
            t.setBackground(Ui.round(v == qrisAmount ? 0xFF565656 : 0x66383838, 14, 1, 0x886F6F6F));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, Ui.dp(8), Ui.dp(8));
            flow.addView(t, lp);
        }
        c.addView(flow);
        final EditText custom = new EditText(act);
        custom.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        custom.setHint("Atau ketik nominal sendiri (min 1000)");
        custom.setHintTextColor(Ui.MUTED);
        custom.setTextColor(Color.WHITE);
        custom.setTextSize(14);
        custom.setBackground(Ui.round(Ui.PANEL_2, 14, 1, 0x507AACD8));
        custom.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
        customField = custom;
        c.addView(custom, new LinearLayout.LayoutParams(-1, -2));
        final android.widget.ImageView qr = new android.widget.ImageView(act);
        qr.setBackgroundColor(Color.WHITE);
        qr.setAdjustViewBounds(true);
        qr.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(-1, Ui.dp(360));
        qp.topMargin = Ui.dp(4);
        c.addView(qr, qp);
        ApiClient.shared().loadImage(Net.base + "/qris.jpg", 900, b -> { if (b != null) qr.setImageBitmap(b); });
        c.addView(Rows.softButton(act, "Buka gambar QR (untuk disimpan)", new Runnable() {
            @Override public void run() {
                try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Net.base + "/qris.jpg"))); } catch (Exception e) { Ui.toast(act, "Tidak bisa membuka."); }
            }
        }));
        Rows.gap(c, 8);
        c.addView(Rows.button(act, "Saya sudah bayar", new Runnable() {
            @Override public void run() {
                if (!Session.loggedIn()) { act.openLogin(); return; }
                long amt = qrisAmount;
                String typed = customField == null ? "" : customField.getText().toString().replaceAll("[^0-9]", "");
                if (!typed.isEmpty()) { try { amt = Long.parseLong(typed); } catch (Exception e) { amt = 0; } }
                if (amt < 1000 || amt > 10000000L) { Ui.toast(act, "Nominal 1.000 - 10.000.000."); return; }
                try {
                    Net.post("/donate/qris", new JSONObject().put("amount", amt), (res, err) -> {
                        Ui.toast(act, err != null ? err : "Terkirim. Tunggu admin meng-ACC ya.");
                        if (err == null) onShow();
                    });
                } catch (Exception ignored) { }
            }
        }));
        final LinearLayout mine = new LinearLayout(act);
        mine.setOrientation(LinearLayout.VERTICAL);
        c.addView(mine);
        if (Session.loggedIn()) Net.get("/donate/qris", (res, err) -> {
            if (err != null) return;
            JSONArray a = res.optJSONArray("items");
            for (int i = 0; a != null && i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                String st = o.optString("status");
                TextView t = Ui.text(act, "Rp" + o.optLong("amount") + "  -  " + ("approved".equals(st) ? "di-ACC" : "rejected".equals(st) ? "ditolak" : "menunggu"), 11.5f,
                        "approved".equals(st) ? 0xFFBBBBBB : "rejected".equals(st) ? 0xFFAFAFAF : 0xFFCCCCCC, false);
                t.setPadding(0, Ui.dp(4), 0, 0);
                mine.addView(t);
            }
        });
        box.addView(c);
        Rows.gap(box, 14);
    }
}
