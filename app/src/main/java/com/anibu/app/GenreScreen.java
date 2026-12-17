package com.anibu.app;

import android.widget.TextView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Anime of one genre, type or status, filtered from the loaded catalog.
 * Genre slugs may be prefixed "type:" or "status:".
 */
final class GenreScreen extends Screen {
    private final Genre genre;

    GenreScreen(MainActivity a, Genre g) { super(a); genre = g; }

    static ArrayList<Anime> filter(Genre g) {
        ArrayList<Anime> out = new ArrayList<>();
        String key = g.title.toLowerCase(Locale.ROOT);
        for (Anime a : Catalog.all) {
            boolean hit;
            if (g.slug.startsWith("type:")) hit = a.type.toLowerCase(Locale.ROOT).equals(key);
            else if (g.slug.startsWith("status:")) hit = a.status.toLowerCase(Locale.ROOT).equals(key);
            else {
                hit = false;
                for (String n : a.genres) if (n.toLowerCase(Locale.ROOT).equals(key)) { hit = true; break; }
            }
            if (hit) out.add(a);
        }
        return out;
    }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, genre.title, true));
        LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        host = list;
        fill();
        return sv;
    }

    private LinearLayout host;
    private int lastCount = -1;
    private final Runnable onCat = new Runnable() {
        @Override public void run() { if (host != null && filter(genre).size() != lastCount) { keepShown = shownRef == null ? 0 : shownRef[0]; fill(); } }
    };
    @Override void onShow() { Catalog.listen(onCat); Catalog.enrich(); }
    @Override void onHide() { Catalog.unlisten(onCat); }

    private void fill() {
        final LinearLayout list = host;
        list.removeAllViews();
        final ArrayList<Anime> res = filter(genre);
        lastCount = res.size();
        if (res.isEmpty()) list.addView(Rows.note(act, Catalog.loaded && !Catalog.expanded ? "Memuat lebih banyak anime…" : "Belum ada anime di kategori ini."));
        final int[] shown = {0};
        final int keep = keepShown;
        final LinearLayout moreHost = new LinearLayout(act);
        moreHost.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout rows = new LinearLayout(act);
        rows.setOrientation(LinearLayout.VERTICAL);
        list.addView(rows);
        list.addView(moreHost);
        final Runnable[] showMore = new Runnable[1];
        showMore[0] = new Runnable() {
            @Override public void run() {
                int end = Math.min(res.size(), shown[0] + 60);
                for (int i = shown[0]; i < end; i += 3) {
                    LinearLayout row = new LinearLayout(act);
                    for (int k = 0; k < 3; k++) {
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(190), 1);
                        lp.setMargins(Ui.dp(4), 0, Ui.dp(4), 0);
                        if (i + k < end) row.addView(Rows.posterCard(act, res.get(i + k)), lp);
                        else row.addView(new View(act), lp);
                    }
                    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                    rp.bottomMargin = Ui.dp(10);
                    rows.addView(row, rp);
                }
                shown[0] = end;
                moreHost.removeAllViews();
                if (end < res.size()) moreHost.addView(Rows.softButton(act, "Tampilkan lebih (" + (res.size() - end) + " lagi)", showMore[0]));
                else if (!Catalog.moreExhausted) {
                    final TextView more = Rows.softButton(act, "Cari anime lain di kategori ini", null);
                    more.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) { more.setText("Mengambil anime lainnya…"); Catalog.loadMore(null); }
                    });
                    moreHost.addView(more);
                }
            }
        };
        showMore[0].run();
        while (shown[0] < keep && shown[0] < res.size()) showMore[0].run();
        shownRef = shown;
    }
    private int keepShown;
    private int[] shownRef;
}
