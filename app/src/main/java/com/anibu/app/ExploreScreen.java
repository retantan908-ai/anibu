package com.anibu.app;

import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

/** Explore tab: live title search, genre chips and the A–Z list (30 at a time). */
final class ExploreScreen extends Screen {
    private static final int PAGE = 30;

    private LinearLayout defaultBox, searchBox, genreHost, listHost, status;
    private FlowLayout flow;
    private int shown;
    private String query = "";

    ExploreScreen(MainActivity a) { super(a); }

    private final Runnable onCatalog = new Runnable() {
        @Override public void run() { renderAll(); }
    };

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(12));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));

        col.addView(Rows.topBar(act, "Explore", false));
        LinearLayout pad = new LinearLayout(act);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        col.addView(pad, new LinearLayout.LayoutParams(-1, -2));

        pad.addView(Ui.text(act, "Cari anime atau pilih genre.", 13, Ui.MUTED, false));
        Rows.gap(pad, 12);
        pad.addView(Rows.searchBar(act, "Cari judul anime…", new Rows.OnText() {
            @Override public void on(String s) { query = s.trim(); renderMode(); }
        }), new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(pad, 14);

        status = new LinearLayout(act);
        status.setOrientation(LinearLayout.VERTICAL);
        pad.addView(status);

        defaultBox = new LinearLayout(act);
        defaultBox.setOrientation(LinearLayout.VERTICAL);
        pad.addView(defaultBox);
        defaultBox.addView(Ui.text(act, "Genre", 17, Color.WHITE, true));
        Rows.gap(defaultBox, 8);
        genreHost = new LinearLayout(act);
        genreHost.setOrientation(LinearLayout.VERTICAL);
        defaultBox.addView(genreHost);
        Rows.gap(defaultBox, 18);
        defaultBox.addView(Ui.text(act, "Semua anime A–Z", 17, Color.WHITE, true));
        Rows.gap(defaultBox, 8);
        listHost = new LinearLayout(act);
        listHost.setOrientation(LinearLayout.VERTICAL);
        defaultBox.addView(listHost);

        searchBox = new LinearLayout(act);
        searchBox.setOrientation(LinearLayout.VERTICAL);
        searchBox.setVisibility(View.GONE);
        pad.addView(searchBox);
        return sv;
    }

    private void renderMode() {
        boolean searching = query.length() >= 2;
        defaultBox.setVisibility(searching ? View.GONE : View.VISIBLE);
        searchBox.setVisibility(searching ? View.VISIBLE : View.GONE);
        if (searching) {
            searchBox.removeAllViews();
            ArrayList<Anime> res = Catalog.search(query, 60);
            if (res.isEmpty()) searchBox.addView(Rows.note(act, Catalog.loaded
                    ? "Tidak ada anime dengan judul itu." : "Katalog masih dimuat…"));
            else for (Anime a : res) searchBox.addView(Rows.animeRow(act, a));
        }
    }

    private void renderAll() {
        status.removeAllViews();
        if (Catalog.failed) {
            status.addView(Rows.note(act, "Katalog belum bisa dimuat.\n" + Catalog.error));
            status.addView(Rows.button(act, "Coba lagi", new Runnable() {
                @Override public void run() { Catalog.load(true); renderAll(); }
            }));
        } else if (!Catalog.loaded) {
            status.addView(Rows.note(act, "Memuat katalog anime…"));
        }
        genreHost.removeAllViews();
        if (!Catalog.genres.isEmpty()) {
            flow = new FlowLayout(act);
            for (final Genre g : Catalog.genres) {
                TextView c = Rows.chip(act, g.title, false);
                c.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { act.push(new GenreScreen(act, g)); }
                });
                flow.addView(c);
            }
            genreHost.addView(flow, new LinearLayout.LayoutParams(-1, -2));
        } else {
            genreHost.addView(Rows.note(act, "Daftar genre sedang dimuat…"));
        }
        listHost.removeAllViews();
        shown = 0;
        appendPage();
        renderMode();
    }

    private void appendPage() {
        // drop the old "load more" button before adding the next page
        if (listHost.getChildCount() > 0 && listHost.getChildAt(listHost.getChildCount() - 1).getTag() != null) {
            listHost.removeViewAt(listHost.getChildCount() - 1);
        }
        int end = Math.min(Catalog.all.size(), shown + PAGE);
        for (int i = shown; i < end; i++) listHost.addView(Rows.animeRow(act, Catalog.all.get(i)));
        shown = end;
        if (shown < Catalog.all.size()) {
            TextView more = Rows.softButton(act, "Muat lebih banyak (" + (Catalog.all.size() - shown) + " lagi)",
                    new Runnable() { @Override public void run() { appendPage(); } });
            more.setTag("more");
            listHost.addView(more);
        }
    }

    @Override void onShow() {
        Catalog.listen(onCatalog);
        Catalog.load(false);
        renderAll();
    }

    @Override void onHide() { Catalog.unlisten(onCatalog); }
}
