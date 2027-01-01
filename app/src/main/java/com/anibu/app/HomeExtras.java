package com.anibu.app;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extra Home sections: Genre/Katalog chips, Lanjutkan Nonton, Tayang hari ini, Anime Terbaru. */
final class HomeExtras {
    private static int accent() { return Ui.PURPLE; }
    private static final String[] DAYS = {"Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};

    private final MainActivity act;
    private final LinearLayout host;
    private boolean genreMode = true;

    HomeExtras(MainActivity act, LinearLayout parent) {
        this.act = act;
        host = new LinearLayout(act);
        host.setOrientation(LinearLayout.VERTICAL);
        parent.addView(host, new LinearLayout.LayoutParams(-1, -2));
        refresh();
    }

    private int dp(float v) { return Ui.dp(v); }

    void refresh() {
        // Catalog/session callbacks can refresh these sections while the user is scrolling.
        // Keep the parent vertical ScrollView at its current offset instead of jumping to top.
        final android.widget.ScrollView parentScroll = findParentScroll(host);
        final int oldY = parentScroll == null ? 0 : parentScroll.getScrollY();
        host.removeAllViews();
        tabsAndChips();
        continueWatching();
        schedule();
        latest();
        popularComics();
        popularFilms();
        popularDramas();
        if (parentScroll != null) {
            host.post(() -> {
                parentScroll.post(() -> parentScroll.scrollTo(0, oldY));
            });
        }
    }

    private static android.widget.ScrollView findParentScroll(View view) {
        android.view.ViewParent p = view.getParent();
        while (p instanceof View) {
            if (p instanceof android.widget.ScrollView) return (android.widget.ScrollView) p;
            p = p.getParent();
        }
        return null;
    }

    // ------------------------------------------------------------- helpers

    private View sectionHead(String title, String sub, final Runnable more) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View bar = new View(act);
        bar.setBackground(Ui.round(accent(), 3, 0, 0));
        row.addView(bar, new LinearLayout.LayoutParams(dp(4), dp(36)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(12), 0, 0, 0);
        tx.addView(Ui.text(act, title, 20, Color.WHITE, true));
        if (!sub.isEmpty()) tx.addView(Ui.text(act, sub, 13, Ui.MUTED, false));
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        if (more != null) {
            TextView all = Ui.text(act, "Lihat semua", 14, 0xFFD1D1D1, false);
            row.addView(all);
            row.addView(new IconView(act, IconView.CHEVRON, 0xFFD1D1D1), new LinearLayout.LayoutParams(dp(18), dp(18)));
            row.setOnClickListener(v -> more.run());
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(22);
        lp.bottomMargin = dp(12);
        row.setLayoutParams(lp);
        return row;
    }

    private HorizontalScrollView hscroll(LinearLayout inner) {
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        inner.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(inner, new ViewGroup.LayoutParams(-2, -2));
        return hs;
    }

    private ImageView posterView(Anime a, int widthPx) {
        ImageView iv = new ImageView(act);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Ui.grad(new int[]{0xFF303030, 0xFF121212}, GradientDrawable.Orientation.TL_BR, 0, 0, 0));
        Ui.poster(iv, a, widthPx);
        return iv;
    }

    private View shade(float radiusDp) {
        View v = new View(act);
        v.setBackground(Ui.grad(new int[]{0x00000000, 0x00000000, 0xE60A0613}, GradientDrawable.Orientation.TOP_BOTTOM, radiusDp, 0, 0));
        return v;
    }

    private static String epNum(String text) {
        Matcher m = Pattern.compile("(\\d+)").matcher(text == null ? "" : text);
        String last = "";
        while (m.find()) last = m.group(1);
        return last;
    }

    // ------------------------------------------------------ genre / katalog

    private void tabsAndChips() {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout seg = new LinearLayout(act);
        seg.setBackground(Ui.glass(22, false));
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.addView(segItem("Genre", genreMode, true));
        seg.addView(segItem("Katalog", !genreMode, false));
        row.addView(seg);
        View sp = new View(act);
        row.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        TextView all = Ui.text(act, "Lihat semua", 14, 0xFFD1D1D1, false);
        row.addView(all);
        row.addView(new IconView(act, IconView.CHEVRON, 0xFFD1D1D1), new LinearLayout.LayoutParams(dp(18), dp(18)));
        row.setOnClickListener(v -> act.showTab("explore"));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = dp(18);
        host.addView(row, rp);

        LinearLayout chips = new LinearLayout(act);
        ArrayList<Genre> items = new ArrayList<>();
        if (genreMode) {
            items.addAll(Catalog.genres);
        } else {
            LinkedHashSet<String> types = new LinkedHashSet<>(), status = new LinkedHashSet<>();
            for (Anime a : Catalog.all) {
                if (!a.type.isEmpty()) types.add(a.type);
                if (!a.status.isEmpty()) status.add(a.status);
            }
            for (String s : status) items.add(new Genre(s, "status:" + Genre.normalize(s)));
            for (String s : types) items.add(new Genre(s, "type:" + Genre.normalize(s)));
        }
        if (items.isEmpty()) {
            chips.addView(Ui.text(act, Catalog.failed ? "Katalog belum bisa dimuat." : "Memuat…", 13, Ui.MUTED, false));
        }
        for (final Genre g : items) {
            TextView c = Ui.text(act, "# " + g.title, 17, Color.WHITE, false);
            c.setPadding(dp(16), dp(12), dp(16), dp(12));
            c.setBackground(Ui.glass(18, false));
            c.setOnClickListener(v -> act.push(new GenreScreen(act, g)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(10);
            chips.addView(c, lp);
        }
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(14);
        host.addView(hscroll(chips), cp);
    }

    private View segItem(String label, boolean on, final boolean genre) {
        TextView t = Ui.text(act, label, 15, on ? accent() : 0xFFD1D1D1, on);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(22), dp(9), dp(22), dp(9));
        if (on) t.setBackground(Ui.round(0x33FFFFFF, 19, 1, 0x66FFFFFF));
        t.setOnClickListener(v -> { genreMode = genre; refresh(); });
        return t;
    }

    // ---------------------------------------------------- continue watching

    private void continueWatching() {
        final ArrayList<History.Item> hist = History.load(act);
        if (hist.isEmpty()) return;
        host.addView(sectionHead("Lanjutkan Nonton", "Lanjut dari terakhir ditonton", null));
        LinearLayout row = new LinearLayout(act);
        for (final History.Item it : hist) {
            final Anime a = new Anime(it.title, it.poster, it.slug, "", "");
            FrameLayout card = new FrameLayout(act);
            ImageView iv = posterView(a, dp(280));
            card.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            card.addView(shade(22), new FrameLayout.LayoutParams(-1, -1));
            LinearLayout tx = new LinearLayout(act);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(14), 0, dp(14), dp(12));
            TextView t = Ui.text(act, it.title, 17, Color.WHITE, true);
            t.setMaxLines(1);
            t.setEllipsize(TextUtils.TruncateAt.END);
            tx.addView(t);
            tx.addView(Ui.text(act, Ui.ago(it.at), 12, 0xFFCECECE, false));
            card.addView(tx, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            String n = epNum(it.episode);
            if (!n.isEmpty()) {
                TextView b = Ui.text(act, "EP " + n, 12, Color.WHITE, true);
                b.setPadding(dp(9), dp(4), dp(9), dp(4));
                b.setBackground(Ui.round(accent(), 8, 0, 0));
                FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
                bp.setMargins(0, 0, dp(12), dp(12));
                card.addView(b, bp);
            }
            Ui.clip(card, 22);
            card.setOnClickListener(v -> act.openDetail(a));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(250), dp(150));
            lp.rightMargin = dp(12);
            row.addView(card, lp);
        }
        host.addView(hscroll(row));
    }

    // ------------------------------------------------------------ schedule

    private void schedule() {
        String day = DAYS[Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1];
        ArrayList<Anime> list = new ArrayList<>(Catalog.ongoing);
        host.addView(sectionHead(day, "Tayang hari ini", () -> act.push(new GenreScreen(act, new Genre("Ongoing", "status:ongoing")))));
        if (list.isEmpty()) {
            host.addView(Rows.note(act, Catalog.failed ? "Jadwal belum bisa dimuat." : "Memuat jadwal…"));
            return;
        }
        LinearLayout row = new LinearLayout(act);
        int n = 0;
        for (final Anime a : list) {
            if (n++ >= 14) break;
            FrameLayout card = new FrameLayout(act);
            card.addView(posterView(a, dp(230)), new FrameLayout.LayoutParams(-1, -1));
            card.addView(shade(22), new FrameLayout.LayoutParams(-1, -1));
            TextView top = Ui.text(act, "Baru Update", 15, Color.WHITE, true);
            top.setGravity(Gravity.CENTER);
            top.setPadding(0, dp(8), 0, dp(14));
            top.setBackground(Ui.grad(new int[]{0xB0000000, 0x00000000}, GradientDrawable.Orientation.TOP_BOTTOM, 0, 0, 0));
            card.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
            LinearLayout tx = new LinearLayout(act);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(12), 0, dp(12), dp(10));
            TextView t = Ui.text(act, a.title, 14.5f, Color.WHITE, true);
            t.setMaxLines(2);
            t.setEllipsize(TextUtils.TruncateAt.END);
            tx.addView(t);
            LinearLayout meta = new LinearLayout(act);
            meta.setPadding(0, dp(4), 0, 0);
            meta.addView(Ui.text(act, a.type.isEmpty() ? "TV" : a.type, 12, 0xFFCECECE, false), new LinearLayout.LayoutParams(0, -2, 1));
            if (a.eps > 0) meta.addView(Ui.text(act, "EP " + a.eps, 12, 0xFFCECECE, true));
            tx.addView(meta);
            card.addView(tx, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            Ui.clip(card, 22);
            card.setOnClickListener(v -> act.openDetail(a));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(150), dp(225));
            lp.rightMargin = dp(12);
            row.addView(card, lp);
        }
        host.addView(hscroll(row));
    }

    // -------------------------------------------------------------- latest


    /** One horizontal row of poster cards: [title, imageUrl, click]. */
    private void posterRow(LinearLayout box, java.util.List<Object[]> items) {
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(act);
        for (Object[] it : items) {
            LinearLayout card = new LinearLayout(act);
            card.setOrientation(LinearLayout.VERTICAL);
            ImageView iv = new ImageView(act);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(Ui.round(0xFF252525, 14, 0, 0));
            card.addView(iv, new LinearLayout.LayoutParams(dp(112), dp(158)));
            Ui.clip(iv, 14);
            final String url = (String) it[1];
            if (url != null && !url.isEmpty()) ApiClient.shared().loadImage(url, dp(240), bmp -> { if (bmp != null) iv.setImageBitmap(bmp); });
            TextView t = Ui.text(act, (String) it[0], 12, Color.WHITE, true);
            t.setMaxLines(2);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setPadding(dp(2), dp(6), dp(2), 0);
            card.addView(t, new LinearLayout.LayoutParams(dp(112), -2));
            final Runnable go = (Runnable) it[2];
            card.setOnClickListener(v -> go.run());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(12);
            row.addView(card, lp);
        }
        hs.addView(row);
        box.addView(hs, new LinearLayout.LayoutParams(-1, -2));
    }

    private void popularComics() {
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        host.addView(box);
        String path = "/manga?limit=12&order%5BfollowedCount%5D=desc&includes%5B%5D=cover_art&hasAvailableChapters=true" + MangaApi.RATING;
        ApiClient.shared().getExternal(MangaApi.base(), path, 30 * 60 * 1000L, (json, err) -> {
            if (json == null) return;
            org.json.JSONArray a = json.optJSONArray("data");
            if (a == null || a.length() == 0) return;
            ArrayList<Object[]> items = new ArrayList<>();
            for (int i = 0; i < a.length(); i++) {
                final org.json.JSONObject m = a.optJSONObject(i);
                if (m == null || MangaApi.hidden.contains(m.optString("id"))) continue;
                final String id = m.optString("id"), name = MangaApi.title(m), cover = MangaApi.cover(m), desc = MangaApi.desc(m);
                items.add(new Object[]{name, cover, (Runnable) () -> act.push(new MangaDetailScreen(act, id, name, cover, desc))});
            }
            if (items.isEmpty()) return;
            box.addView(sectionHead("Komik Populer", "Paling banyak diikuti", () -> act.push(new MangaListScreen(act))));
            Rows.gap(box, 10);
            posterRow(box, items);
            Rows.gap(box, 14);
        });
    }

    private void popularFilms() {
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        host.addView(box);
        String[] seeds = {"Marvel", "Disney", "Star Wars", "Batman", "Ghibli", "Harry Potter"};
        Net.get("/films?q=" + android.net.Uri.encode(seeds[(int) ((System.currentTimeMillis() / 86400000L) % seeds.length)]), (res, err) -> {
            if (res == null) return;
            org.json.JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) return;
            ArrayList<Object[]> items = new ArrayList<>();
            for (int i = 0; i < a.length() && items.size() < 12; i++) {
                final org.json.JSONObject f = a.optJSONObject(i);
                if (f == null) continue;
                final String id = f.optString("id"), title = f.optString("title");
                items.add(new Object[]{title, f.optString("poster"), (Runnable) () -> act.push(new FilmDetailScreen(act, id, title))});
            }
            if (items.isEmpty()) return;
            box.addView(sectionHead("Film Populer", "Pilihan untuk ditonton", () -> act.push(new FilmScreen(act))));
            Rows.gap(box, 10);
            posterRow(box, items);
            Rows.gap(box, 14);
        });
    }


    private static void dramaNodes(Object n, ArrayList<org.json.JSONObject> out, int depth) {
        if (n == null || depth > 6 || out.size() >= 12) return;
        if (n instanceof org.json.JSONArray) { org.json.JSONArray a = (org.json.JSONArray) n; for (int i = 0; i < a.length(); i++) dramaNodes(a.opt(i), out, depth + 1); return; }
        if (!(n instanceof org.json.JSONObject)) return;
        org.json.JSONObject o = (org.json.JSONObject) n;
        String id = Anime.str(o, "bookId", "book_id"), title = Anime.str(o, "bookName", "title", "name");
        if (!id.isEmpty() && !title.isEmpty()) { out.add(o); return; }
        for (String k : new String[]{"data", "list", "items", "results", "records"}) dramaNodes(o.opt(k), out, depth + 1);
    }

    /** Metadata only (title + poster) of the DramaBox trending feed; opens the normal drama detail page. */
    private void popularDramas() {
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        host.addView(box);
        ApiClient.shared().getExternal("https://api.sansekai.my.id", "/dramabox/trending", 30 * 60 * 1000L, (json, err) -> {
            if (json == null) return;
            ArrayList<org.json.JSONObject> nodes = new ArrayList<>();
            dramaNodes(json, nodes, 0);
            if (nodes.isEmpty()) return;
            ArrayList<Object[]> items = new ArrayList<>();
            for (final org.json.JSONObject o : nodes) {
                final String id = Anime.str(o, "bookId", "book_id"), title = Anime.str(o, "bookName", "title", "name");
                String cover = Anime.str(o, "cover", "coverUrl", "cover_url", "bookCover", "poster", "image");
                org.json.JSONObject copy;
                try { copy = new org.json.JSONObject(o.toString()); copy.put("_source", "box"); copy.put("_id", id); copy.put("_title", title); } catch (Exception e) { continue; }
                final org.json.JSONObject item = copy;
                items.add(new Object[]{title, cover, (Runnable) () -> act.push(new ShortDramaDetailScreen(act, item))});
            }
            box.addView(sectionHead("Drama Populer", "Sedang ramai dibicarakan", () -> act.push(new ShortDramaScreen(act))));
            Rows.gap(box, 10);
            posterRow(box, items);
            Rows.gap(box, 14);
        });
    }

    private void latest() {
        ArrayList<Anime> list = new ArrayList<>(Catalog.ongoing);
        if (list.isEmpty()) list.addAll(Catalog.all);
        if (list.isEmpty()) return;
        Collections.sort(list, new Comparator<Anime>() {
            @Override public int compare(Anime a, Anime b) { return Long.compare(b.updated, a.updated); }
        });
        host.addView(sectionHead("Anime Terbaru", "Update paling baru", () -> act.showTab("explore")));
        LinearLayout row = new LinearLayout(act);
        int n = 0;
        for (final Anime a : list) {
            if (n++ >= 10) break;
            LinearLayout card = new LinearLayout(act);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(12), dp(12), dp(14), dp(12));
            card.setBackground(Ui.glass(24, false));
            ImageView iv = posterView(a, dp(130));
            card.addView(iv, new LinearLayout.LayoutParams(dp(105), dp(150)));
            Ui.clip(iv, 16);
            LinearLayout tx = new LinearLayout(act);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(14), 0, 0, 0);
            if (a.eps > 0) {
                TextView chip = Ui.text(act, a.eps + " Eps", 12, 0xFFCECECE, false);
                chip.setPadding(dp(10), dp(4), dp(10), dp(4));
                chip.setBackground(Ui.round(0x33FFFFFF, 10, 0, 0));
                tx.addView(chip, new LinearLayout.LayoutParams(-2, -2));
            }
            TextView t = Ui.text(act, a.title, 18, Color.WHITE, true);
            t.setMaxLines(3);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setPadding(0, dp(8), 0, dp(4));
            tx.addView(t);
            if (!a.synopsis.isEmpty()) {
                TextView s = Ui.text(act, a.synopsis, 12.5f, Ui.MUTED, false);
                s.setMaxLines(3);
                s.setEllipsize(TextUtils.TruncateAt.END);
                tx.addView(s);
            }
            card.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            card.setOnClickListener(v -> act.openDetail(a));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(330), -2);
            lp.rightMargin = dp(12);
            row.addView(card, lp);
        }
        host.addView(hscroll(row));
        host.addView(new View(act), new LinearLayout.LayoutParams(1, dp(18)));
    }
}
