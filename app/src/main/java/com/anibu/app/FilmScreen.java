package com.anibu.app;

import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Films (data from Watchmode through our server): popular list, search, and a detail page that links to where each film can be watched. */
final class FilmScreen extends Screen {
    private LinearLayout list, status;
    private String query = "";
    private static final String[] SEEDS = {"Marvel", "Batman", "Star Wars", "Harry Potter", "Fast", "Horror", "Disney", "Ghibli", "Love", "War"};
    private boolean loading;
    private int token;

    FilmScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Film", true));
        LinearLayout pad = new LinearLayout(act);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        col.addView(pad, new LinearLayout.LayoutParams(-1, -2));
        pad.addView(Rows.searchBar(act, "Cari judul film…", s -> { query = s.trim(); reload(); }), new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(pad, 10);
        FlowLayout chips = new FlowLayout(act);
        for (final String sd : SEEDS) {
            TextView c = Rows.chip(act, sd, false);
            c.setOnClickListener(v -> { query = sd; reload(); });
            chips.addView(c);
        }
        pad.addView(chips, new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(pad, 12);
        query = SEEDS[0];
        status = new LinearLayout(act);
        status.setOrientation(LinearLayout.VERTICAL);
        pad.addView(status);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        pad.addView(list);
        reload();
        return sv;
    }

    private void reload() {
        token++;
        list.removeAllViews();
        loadPage();
    }

    private void loadPage() {
        if (loading) return;
        loading = true;
        final int my = token;
        status.removeAllViews();
        status.addView(Rows.note(act, "Memuat film…"));
        if (query.isEmpty()) { loading = false; status.removeAllViews(); status.addView(Rows.note(act, "Ketik judul film atau pilih kategori di atas.")); return; }
        String path = "/films?q=" + android.net.Uri.encode(query);
        Net.get(path, (res, err) -> {
            loading = false;
            if (my != token) return;
            status.removeAllViews();
            if (err != null || res == null) {
                status.addView(Rows.note(act, err == null ? "Film gagal dimuat." : err));
                status.addView(Rows.button(act, "Coba lagi", this::loadPage));
                return;
            }
            JSONArray items = res.optJSONArray("items");
            if (items == null || items.length() == 0) { status.addView(Rows.note(act, "Film tidak ditemukan.")); return; }
            append(items);
        });
    }

    private void append(JSONArray items) {
        int width = act.getResources().getConfiguration().screenWidthDp;
        int columns = Math.max(2, Math.min(6, width / 115));
        int height = Math.min(266, (width - 32) / columns * 3 / 2 + 38);
        for (int i = 0; items != null && i < items.length(); i += columns) {
            LinearLayout row = new LinearLayout(act);
            for (int k = 0; k < columns; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(height), 1);
                lp.setMargins(Ui.dp(4), 0, Ui.dp(4), 0);
                JSONObject f = i + k < items.length() ? items.optJSONObject(i + k) : null;
                row.addView(f == null ? new View(act) : card(f), lp);
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.bottomMargin = Ui.dp(10);
            list.addView(row, rp);
        }
    }

    private View card(final JSONObject f) {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF252525, 14, 0, 0));
        c.addView(poster, new LinearLayout.LayoutParams(-1, 0, 1));
        Ui.clip(poster, 14);
        Ui.poster(poster, new Anime(f.optString("title"), f.optString("poster"), "film-" + f.optString("id"), "", ""), Ui.dp(140));
        String y = f.optInt("year") > 0 ? "  (" + f.optInt("year") + ")" : "";
        TextView t = Ui.text(act, f.optString("title") + y, 11.5f, Color.WHITE, true);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(Ui.dp(2), Ui.dp(5), Ui.dp(2), 0);
        c.addView(t, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> act.push(new FilmDetailScreen(act, f.optString("id"), f.optString("title"))));
        return c;
    }
}
