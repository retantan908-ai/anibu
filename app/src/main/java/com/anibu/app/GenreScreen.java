package com.anibu.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;

/** Anime of one genre; "next page" now really appends instead of replacing page 1. */
final class GenreScreen extends Screen {
    private final Genre genre;
    private LinearLayout list;
    private int page = 0;
    private boolean loading;
    private final HashSet<String> seen = new HashSet<>();
    private View moreBtn;

    GenreScreen(MainActivity a, Genre g) { super(a); genre = g; }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, genre.title, true));
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        loadNext();
        return sv;
    }

    private void loadNext() {
        if (loading) return;
        loading = true;
        if (moreBtn != null) { list.removeView(moreBtn); moreBtn = null; }
        final TextView wait = Rows.note(act, "Memuat anime…");
        list.addView(wait);
        final int p = page + 1;
        String slug = genre.slug.replaceAll("[^A-Za-z0-9._~-]", "");
        ApiClient.shared().get("/anime/stream/genres/" + slug + "/" + p, 5 * 60 * 1000L, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception e) {
                loading = false;
                list.removeView(wait);
                if (e != null || json == null) {
                    list.addView(Rows.note(act, "Genre gagal dimuat: " + (e == null ? "respons kosong" : e.getMessage())));
                    moreBtn = Rows.button(act, "Coba lagi", new Runnable() {
                        @Override public void run() { list.removeView(moreBtn); moreBtn = null; loadNext(); }
                    });
                    list.addView(moreBtn);
                    return;
                }
                page = p;
                ArrayList<Anime> res = new ArrayList<>();
                Anime.collect(json.opt("data") != null ? json.opt("data") : json, res, seen, 0);
                for (Anime a : res) list.addView(Rows.animeRow(act, a));
                if (res.isEmpty()) {
                    list.addView(Rows.note(act, p == 1 ? "Belum ada anime di genre ini." : "Sudah sampai halaman terakhir."));
                } else {
                    moreBtn = Rows.softButton(act, "Muat halaman berikutnya", new Runnable() {
                        @Override public void run() { loadNext(); }
                    });
                    list.addView(moreBtn);
                }
            }
        });
    }
}
