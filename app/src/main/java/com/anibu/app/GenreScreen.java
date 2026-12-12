package com.anibu.app;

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
        ArrayList<Anime> res = filter(genre);
        if (res.isEmpty()) list.addView(Rows.note(act, "Belum ada anime di kategori ini."));
        for (int i = 0; i < res.size(); i += 3) {
            LinearLayout row = new LinearLayout(act);
            for (int k = 0; k < 3; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(190), 1);
                lp.setMargins(Ui.dp(4), 0, Ui.dp(4), 0);
                if (i + k < res.size()) row.addView(Rows.posterCard(act, res.get(i + k)), lp);
                else row.addView(new View(act), lp);
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.bottomMargin = Ui.dp(10);
            list.addView(row, rp);
        }
        return sv;
    }
}
