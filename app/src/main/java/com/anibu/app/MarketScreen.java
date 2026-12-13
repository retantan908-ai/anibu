package com.anibu.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Market: borders, badges, name effects and stickers. Buy with Anicoin, equip, and (staff) upload new items. */
final class MarketScreen extends Screen {
    private int tabIx;
    private LinearLayout tabRow, grid, head;
    private JSONArray items = new JSONArray();
    private boolean loaded;

    MarketScreen(MainActivity a) { super(a); }

    private final Runnable onSession = new Runnable() { @Override public void run() { renderHead(); } };

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Market", false));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout in = new LinearLayout(act);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(14), Ui.dp(24));
        sv.addView(in, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        head = new LinearLayout(act);
        head.setOrientation(LinearLayout.VERTICAL);
        in.addView(head);
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        tabRow = new LinearLayout(act);
        hs.addView(tabRow);
        in.addView(hs);
        Rows.gap(in, 10);
        grid = new LinearLayout(act);
        grid.setOrientation(LinearLayout.VERTICAL);
        in.addView(grid);
        renderTabs();
        renderHead();
        return col;
    }

    @Override void onShow() { Session.listen(onSession); load(); }
    @Override void onHide() { Session.unlisten(onSession); }
    @Override void onDestroy() { Session.unlisten(onSession); }

    private void renderHead() {
        if (head == null) return;
        head.removeAllViews();
        LinearLayout card = new LinearLayout(act);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        card.setBackground(Ui.grad(new int[]{0xE63A1D80, 0xE61A0F3A}, android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, 18, 1, Ui.STROKE));
        card.addView(new IconView(act, IconView.COIN, 0xFFFFD36B), new LinearLayout.LayoutParams(Ui.dp(26), Ui.dp(26)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(10), 0, 0, 0);
        tx.addView(Ui.text(act, Session.me == null ? "Masuk untuk belanja" : Ui.compact(Session.me.anicoin) + " Anicoin", 16, Color.WHITE, true));
        tx.addView(Ui.text(act, "Dapat koin dari nonton, misi, dan absen harian", 11, Ui.MUTED, false));
        card.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(card, new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(head, 10);
        if (Upload.allowed(Upload.TYPES[tabIx])) {
            head.addView(Rows.softButton(act, "Upload " + Upload.TYPE_LABEL[tabIx], new Runnable() {
                @Override public void run() { Upload.form(act, Upload.TYPES[tabIx], () -> load()); }
            }));
            Rows.gap(head, 6);
        }
    }

    private void renderTabs() {
        tabRow.removeAllViews();
        for (int i = 0; i < Upload.TYPES.length; i++) {
            final int ix = i;
            TextView c = Rows.chip(act, Upload.TYPE_LABEL[i], i == tabIx);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = Ui.dp(8);
            tabRow.addView(c, lp);
            c.setOnClickListener(v -> { tabIx = ix; renderTabs(); renderHead(); renderGrid(); });
        }
    }

    private void load() {
        Net.get("/market", (res, err) -> {
            if (grid == null) return;
            if (err != null || res == null) {
                grid.removeAllViews();
                grid.addView(Rows.note(act, "Market belum bisa dimuat: " + err));
                return;
            }
            items = res.optJSONArray("items");
            loaded = true;
            if (res.optJSONObject("user") != null) Session.apply(res.optJSONObject("user"), true);
            renderGrid();
        });
    }

    private void renderGrid() {
        grid.removeAllViews();
        if (!loaded) { grid.addView(Rows.note(act, "Memuat…")); return; }
        String type = Upload.TYPES[tabIx];
        LinearLayout row = null;
        int n = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (!type.equals(it.optString("type"))) continue;
            if (n % 2 == 0) {
                row = new LinearLayout(act);
                grid.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(n % 2 == 0 ? 0 : Ui.dp(5), 0, n % 2 == 0 ? Ui.dp(5) : 0, Ui.dp(10));
            row.addView(card(it), lp);
            n++;
        }
        if (n % 2 == 1) row.addView(new View(act), new LinearLayout.LayoutParams(0, 1, 1));
        if (n == 0) grid.addView(Rows.note(act, "Belum ada barang di kategori ini."));
    }

    private View card(final JSONObject it) {
        final String type = it.optString("type");
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(Ui.dp(10), Ui.dp(12), Ui.dp(10), Ui.dp(12));
        c.setBackground(Ui.glass(18, false));
        FrameLayout pv = new FrameLayout(act);
        if (type.equals("border")) {
            String nm = Session.me == null ? "A" : Session.me.username;
            pv.addView(new AvatarView(act, 84).bind(nm, Session.photo, "", it.optString("file")), new FrameLayout.LayoutParams(Ui.dp(84), Ui.dp(84), Gravity.CENTER));
        } else if (type.equals("nameFx")) {
            TextView t = Ui.text(act, Session.me == null ? "Namamu" : Session.me.username, 18, Color.WHITE, true);
            pv.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            Fx.apply(t, it.optString("fx"));
        } else {
            ImageView iv = new ImageView(act);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Remote.into(iv, it.optString("file"), 300);
            pv.addView(iv, new FrameLayout.LayoutParams(Ui.dp(type.equals("badge") ? 56 : 84), Ui.dp(type.equals("badge") ? 56 : 84), Gravity.CENTER));
        }
        c.addView(pv, new LinearLayout.LayoutParams(-1, Ui.dp(92)));
        TextView nm = Ui.text(act, it.optString("name"), 13, Color.WHITE, true);
        nm.setSingleLine(true);
        nm.setGravity(Gravity.CENTER);
        c.addView(nm);
        long price = it.optLong("price");
        TextView pr = Ui.text(act, price == 0 ? "Gratis" : Ui.compact(price) + " Anicoin", 11.5f, 0xFFFFD36B, true);
        pr.setPadding(0, Ui.dp(2), 0, Ui.dp(8));
        c.addView(pr);
        boolean owned = it.optBoolean("owned"), eq = it.optBoolean("equipped");
        final boolean usable = !type.equals("sticker");
        String label = !owned ? "Beli" : !usable ? "Dimiliki" : eq ? "Lepas" : "Pakai";
        TextView b = Ui.text(act, label, 12.5f, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        b.setBackground(Ui.round(!owned ? 0xFF6A32DD : eq ? 0xFF8A3A5A : 0xFF2F7D5B, 12, 1, 0x88FFFFFF));
        b.setOnClickListener(v -> {
            if (!Session.loggedIn()) { act.openLogin(); return; }
            if (!owned) buy(it);
            else if (usable) equip(type, eq ? 0 : it.optLong("id"));
        });
        c.addView(b, new LinearLayout.LayoutParams(-1, -2));
        if (Upload.allowed(type)) {
            c.setOnLongClickListener(v -> {
                new AlertDialog.Builder(act).setTitle("Hapus \"" + it.optString("name") + "\"?")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus", (d, w) -> Net.delete("/market/items/" + it.optLong("id"), (r, e) -> {
                            Ui.toast(act, e == null ? "Barang dihapus." : "Gagal: " + e);
                            load();
                        })).show();
                return true;
            });
        }
        return c;
    }

    private void buy(final JSONObject it) {
        try {
            Net.post("/market/buy", new JSONObject().put("id", it.optLong("id")), (res, err) -> {
                if (err != null) { Ui.toast(act, err); return; }
                Session.apply(res.optJSONObject("user"), true);
                Ui.toast(act, "Berhasil dibeli: " + it.optString("name"));
                load();
            });
        } catch (Exception ignored) { }
    }

    private void equip(String type, long id) {
        try {
            Net.post("/market/equip", new JSONObject().put("type", type).put("id", id), (res, err) -> {
                if (err != null) { Ui.toast(act, err); return; }
                Session.apply(res.optJSONObject("user"), true);
                Ui.toast(act, id == 0 ? "Dilepas." : "Dipakai.");
                load();
            });
        } catch (Exception ignored) { }
    }
}
