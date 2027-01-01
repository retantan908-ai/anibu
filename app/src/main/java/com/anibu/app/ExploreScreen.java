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
    private static final int PAGE = 60;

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

        col.addView(Rows.topBar(act, "Jelajahi", false));
        LinearLayout pad = new LinearLayout(act);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        col.addView(pad, new LinearLayout.LayoutParams(-1, -2));

        Rows.gap(pad, 6);
        pad.addView(Rows.searchBar(act, "Cari judul anime…", new Rows.OnText() {
            @Override public void on(String s) { query = s.trim(); renderMode(); }
        }), new LinearLayout.LayoutParams(-1, -2));
        Rows.gap(pad, 10);
        LinearLayout mediaButtons = new LinearLayout(act);
        TextView filmButton = Rows.chip(act, "Film", false);
        filmButton.setOnClickListener(v -> act.push(new FilmScreen(act)));
        mediaButtons.addView(filmButton, new LinearLayout.LayoutParams(0, -2, 1));
        mediaButtons.addView(new View(act), new LinearLayout.LayoutParams(Ui.dp(8), 1));
        TextView comicButton = Rows.chip(act, "Komik", false);
        comicButton.setOnClickListener(v -> act.push(new MangaListScreen(act)));
        mediaButtons.addView(comicButton, new LinearLayout.LayoutParams(0, -2, 1));
        mediaButtons.addView(new View(act), new LinearLayout.LayoutParams(Ui.dp(8), 1));
        TextView dramaButton = Rows.chip(act, "Drama", false);
        dramaButton.setOnClickListener(v -> act.push(new ShortDramaScreen(act)));
        mediaButtons.addView(dramaButton, new LinearLayout.LayoutParams(0, -2, 1));
        pad.addView(mediaButtons);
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
            final String qNow = query;
            Catalog.searchRemote(query, new Catalog.Results() {
                @Override public void on(ArrayList<Anime> list) {
                    if (!qNow.equals(query) || list.isEmpty()) return;
                    searchBox.removeAllViews();
                    for (Anime a : list) searchBox.addView(Rows.animeRow(act, a));
                }
            });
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
        for (int i = shown; i < end; i += 3) {
            LinearLayout row = new LinearLayout(act);
            for (int k = 0; k < 3; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(190), 1);
                lp.setMargins(Ui.dp(4), 0, Ui.dp(4), 0);
                if (i + k < end) row.addView(Rows.posterCard(act, Catalog.all.get(i + k)), lp);
                else row.addView(new View(act), lp);
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.bottomMargin = Ui.dp(10);
            listHost.addView(row, rp);
        }
        shown = end;
        if (shown < Catalog.all.size()) {
            TextView more = Rows.softButton(act, "Muat lebih banyak (" + (Catalog.all.size() - shown) + " lagi)",
                    new Runnable() { @Override public void run() { appendPage(); } });
            more.setTag("more");
            listHost.addView(more);
        } else if (!Catalog.moreExhausted) {
            final TextView more = Rows.softButton(act, Catalog.moreLoading ? "Mengambil anime lainnya…" : "Cari anime lainnya", null);
            more.setTag("more");
            more.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    more.setText("Mengambil anime lainnya…");
                    Catalog.loadMore(new Runnable() { @Override public void run() { if (listHost != null) appendPage(); } });
                }
            });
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
