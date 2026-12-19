package com.anibu.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

abstract class ListScreen extends Screen {
    protected LinearLayout box;
    protected LinearLayout col;

    ListScreen(MainActivity a) { super(a); }

    abstract String title();

    @Override View create() {
        col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, title(), true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(14), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    TextView head(String t) {
        TextView h = Ui.text(act, t, 12, Ui.MUTED, true);
        h.setLetterSpacing(0.1f);
        h.setPadding(Ui.dp(2), Ui.dp(14), 0, Ui.dp(8));
        box.addView(h);
        return h;
    }

    static Anime asAnime(String slug, String title, String poster) {
        Anime c = Lib.find(slug);
        if (c != null) { if (c.poster.isEmpty()) c.poster = poster; return c; }
        return new Anime(title, poster, slug, "", "");
    }
}

/** Status lists, favourites, history with dates, filters and a random pick. */
final class LibraryScreen extends ListScreen {
    private int tab; // 0 all, 1-4 statuses, 5 favourites, 6 history
    private String fGenre = "", fStatus = "", fYear = "";
    private LinearLayout list;
    private LinearLayout tabs;
    private static final String[] TAB = {"Semua", "Sedang Ditonton", "Selesai", "Ditunda", "Ditinggalkan", "Favorit", "Riwayat"};

    LibraryScreen(MainActivity a) { super(a); }
    @Override String title() { return "Pustaka Saya"; }

    @Override View create() {
        View v = super.create();
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        tabs = new LinearLayout(act);
        tabs.setPadding(Ui.dp(14), 0, Ui.dp(14), Ui.dp(6));
        hs.addView(tabs);
        col.addView(hs, 1);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        box.addView(list);
        return v;
    }

    @Override void onShow() {
        if (!Session.loggedIn()) { list.removeAllViews(); list.addView(Rows.note(act, "Masuk dulu untuk memakai pustaka.")); return; }
        list.removeAllViews();
        list.addView(Rows.note(act, "Memuat…"));
        Lib.load(err -> { if (err != null) { list.removeAllViews(); list.addView(Rows.note(act, err)); } else render(); });
    }

    private void renderTabs() {
        tabs.removeAllViews();
        for (int i = 0; i < TAB.length; i++) {
            final int k = i;
            TextView c = Rows.chip(act, TAB[i], i == tab);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = Ui.dp(6);
            c.setOnClickListener(x -> { tab = k; render(); });
            tabs.addView(c, lp);
        }
    }

    private boolean passes(Anime c) {
        if (fGenre.isEmpty() && fStatus.isEmpty() && fYear.isEmpty()) return true;
        if (c == null) return false;
        if (!fGenre.isEmpty() && !c.genres.contains(fGenre)) return false;
        if (!fStatus.isEmpty() && !c.status.toLowerCase().contains(fStatus)) return false;
        if (!fYear.isEmpty()) { String u = String.valueOf(c.updated); if (!u.startsWith(fYear)) return false; }
        return true;
    }

    private void render() {
        renderTabs();
        list.removeAllViews();
        LinearLayout bar = new LinearLayout(act);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView rnd = Rows.chip(act, "🎲 Acak", false);
        rnd.setOnClickListener(x -> {
            ArrayList<Anime> pool = new ArrayList<>();
            for (Anime a : Catalog.all) if (!Catalog.isHidden(a.slug)) pool.add(a);
            if (pool.isEmpty()) { Ui.toast(act, "Katalog belum dimuat."); return; }
            act.openDetail(pool.get((int) (Math.random() * pool.size())));
        });
        TextView g = Rows.chip(act, "Genre: " + (fGenre.isEmpty() ? "Semua" : fGenre), !fGenre.isEmpty());
        g.setOnClickListener(x -> {
            final ArrayList<String> names = new ArrayList<>();
            names.add("Semua");
            for (Genre ge : Catalog.genres) names.add(ge.title);
            new AlertDialog.Builder(act).setTitle("Genre").setItems(names.toArray(new String[0]), (d, i) -> { fGenre = i == 0 ? "" : names.get(i); render(); }).show();
        });
        TextView s = Rows.chip(act, "Status: " + (fStatus.isEmpty() ? "Semua" : fStatus.equals("ongoing") ? "Tayang" : "Tamat"), !fStatus.isEmpty());
        s.setOnClickListener(x -> { fStatus = fStatus.isEmpty() ? "ongoing" : fStatus.equals("ongoing") ? "complete" : ""; render(); });
        TextView y = Rows.chip(act, "Tahun: " + (fYear.isEmpty() ? "Semua" : fYear), !fYear.isEmpty());
        y.setOnClickListener(x -> {
            int now = Calendar.getInstance().get(Calendar.YEAR);
            final String[] ys = new String[12];
            ys[0] = "Semua";
            for (int i = 1; i < ys.length; i++) ys[i] = String.valueOf(now - i + 1);
            new AlertDialog.Builder(act).setTitle("Tahun").setItems(ys, (d, i) -> { fYear = i == 0 ? "" : ys[i]; render(); }).show();
        });
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout in = new LinearLayout(act);
        for (View v : new View[]{rnd, g, s, y}) { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = Ui.dp(6); in.addView(v, lp); }
        hs.addView(in);
        bar.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        list.addView(bar);
        Rows.gap(list, 8);

        if (tab == 6) { renderHistory(); return; }
        ArrayList<JSONObject> rows = new ArrayList<>();
        for (java.util.Iterator<String> it = Lib.items.keys(); it.hasNext(); ) {
            JSONObject o = Lib.items.optJSONObject(it.next());
            if (o == null) continue;
            boolean ok = tab == 0 || (tab == 5 ? o.optBoolean("fav") : Lib.ST[tab - 1].equals(o.optString("st")));
            if (ok && passes(Lib.find(o.optString("slug")))) rows.add(o);
        }
        java.util.Collections.sort(rows, (a, b) -> Long.compare(b.optLong("at"), a.optLong("at")));
        if (rows.isEmpty()) { list.addView(Rows.note(act, "Belum ada anime di sini. Buka detail anime lalu tekan \"Status & catatan\".")); return; }
        for (JSONObject o : rows) {
            Anime a = asAnime(o.optString("slug"), o.optString("title"), o.optString("poster"));
            list.addView(Rows.animeRow(act, a));
            String sub = Lib.stName(o.optString("st")) + (o.optBoolean("fav") ? "  ★ Favorit" : "");
            if (!o.optString("note").isEmpty()) sub += "\nCatatan: " + o.optString("note");
            TextView t = Ui.text(act, sub.trim(), 11.5f, Ui.MUTED, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(Ui.dp(8), -Ui.dp(4), Ui.dp(8), Ui.dp(10));
            list.addView(t, lp);
        }
    }

    private void renderHistory() {
        JSONArray log = Lib.log;
        if (log.length() == 0) { list.addView(Rows.note(act, "Belum ada riwayat. Mulai nonton, nanti tercatat lengkap dengan tanggal.")); return; }
        String last = "";
        for (int i = 0; i < log.length() && i < 200; i++) {
            JSONObject o = log.optJSONObject(i);
            if (o == null) continue;
            Anime a = asAnime(o.optString("slug"), o.optString("title"), o.optString("poster"));
            if (!passes(Lib.find(a.slug))) continue;
            String day = new java.text.SimpleDateFormat("EEEE, d MMMM yyyy", new java.util.Locale("id")).format(new java.util.Date(o.optLong("at")));
            if (!day.equals(last)) { last = day; list.addView(dayHead(day.toUpperCase())); }
            list.addView(Rows.animeRow(act, a));
            TextView t = Ui.text(act, o.optString("ep") + " · " + new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(new java.util.Date(o.optLong("at")))
                    + (o.optLong("secs") > 0 ? " · " + Lib.dur(o.optLong("secs")) : ""), 11.5f, Ui.MUTED, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(Ui.dp(8), -Ui.dp(4), Ui.dp(8), Ui.dp(10));
            list.addView(t, lp);
        }
    }

    private TextView dayHead(String t) {
        TextView h = Ui.text(act, t, 12, Ui.MUTED, true);
        h.setPadding(Ui.dp(2), Ui.dp(10), 0, Ui.dp(8));
        return h;
    }
}

/** Totals, yearly Wrapped, recommendations and favourite characters. */
final class StatsScreen extends ListScreen {
    StatsScreen(MainActivity a) { super(a); }
    @Override String title() { return "Statistik & Wrapped"; }

    @Override void onShow() {
        box.removeAllViews();
        if (!Session.loggedIn()) { box.addView(Rows.note(act, "Masuk dulu.")); return; }
        box.addView(Rows.note(act, "Menghitung…"));
        Lib.load(err -> { if (err != null) { box.removeAllViews(); box.addView(Rows.note(act, err)); } else render(); });
    }

    private TextView card(String big, String small) {
        TextView t = Ui.text(act, big + "\n" + small, 13, Ui.MUTED, false);
        t.setText(big + "\n" + small);
        t.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        t.setBackground(Ui.glass(14, false));
        return t;
    }

    private void render() {
        box.removeAllViews();
        int year = Calendar.getInstance().get(Calendar.YEAR);
        HashMap<String, long[]> perAnime = new HashMap<>(); // slug -> {eps, secs}
        HashMap<String, String> names = new HashMap<>();
        long yEps = 0, ySecs = 0;
        int[] month = new int[12];
        HashMap<String, Integer> gen = new HashMap<>();
        Calendar cal = Calendar.getInstance();
        for (int i = 0; i < Lib.log.length(); i++) {
            JSONObject o = Lib.log.optJSONObject(i);
            if (o == null) continue;
            String sl = o.optString("slug");
            long[] v = perAnime.get(sl);
            if (v == null) { v = new long[2]; perAnime.put(sl, v); names.put(sl, o.optString("title")); }
            cal.setTimeInMillis(o.optLong("at"));
            if (cal.get(Calendar.YEAR) == year) { v[0]++; v[1] += o.optLong("secs"); yEps++; ySecs += o.optLong("secs"); month[cal.get(Calendar.MONTH)]++; }
        }
        long totalEps = Lib.log.length();
        int done = 0, watching = 0, fav = 0;
        for (java.util.Iterator<String> it = Lib.items.keys(); it.hasNext(); ) {
            JSONObject o = Lib.items.optJSONObject(it.next());
            if (o == null) continue;
            if ("done".equals(o.optString("st"))) done++;
            if ("watching".equals(o.optString("st"))) watching++;
            if (o.optBoolean("fav")) fav++;
        }
        head("TOTAL");
        LinearLayout r1 = new LinearLayout(act);
        r1.addView(card(String.valueOf(perAnime.size()), "anime ditonton"), new LinearLayout.LayoutParams(0, -2, 1));
        View sp = new View(act);
        r1.addView(sp, new LinearLayout.LayoutParams(Ui.dp(8), 1));
        r1.addView(card(String.valueOf(totalEps), "episode"), new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(r1);
        Rows.gap(box, 8);
        box.addView(card(Lib.dur(Lib.secs), "total waktu menonton (tercatat sejak fitur ini aktif)"));
        Rows.gap(box, 8);
        box.addView(card(done + " selesai · " + watching + " sedang ditonton", fav + " favorit"));

        head("WRAPPED " + year);
        if (yEps == 0) box.addView(Rows.note(act, "Belum ada tontonan tahun ini."));
        else {
            String topSlug = "";
            long best = -1;
            for (Map.Entry<String, long[]> e : perAnime.entrySet()) if (e.getValue()[0] > best) { best = e.getValue()[0]; topSlug = e.getKey(); }
            int bm = 0;
            for (int i = 1; i < 12; i++) if (month[i] > month[bm]) bm = i;
            String[] mn = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember"};
            StringBuilder bars = new StringBuilder();
            int mx = 1;
            for (int m : month) mx = Math.max(mx, m);
            for (int i = 0; i < 12; i++) { int n = Math.round(month[i] * 8f / mx); bars.append(mn[i], 0, 3).append(" ").append(new String(new char[n]).replace('\0', '█')).append(" ").append(month[i]).append("\n"); }
            box.addView(card("Tahun " + year + " kamu", yEps + " episode · " + Lib.dur(ySecs) + "\nAnime terbanyak: " + names.get(topSlug) + " (" + best + " ep)\nBulan tersibuk: " + mn[bm]));
            Rows.gap(box, 8);
            TextView ch = Ui.text(act, bars.toString().trim(), 12, Ui.MUTED, false);
            ch.setTypeface(android.graphics.Typeface.MONOSPACE);
            ch.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
            ch.setBackground(Ui.glass(14, false));
            box.addView(ch);
        }

        // genre taste from catalog
        for (String sl : perAnime.keySet()) {
            Anime c = Lib.find(sl);
            if (c != null) for (String g : c.genres) gen.put(g, (gen.containsKey(g) ? gen.get(g) : 0) + (int) perAnime.get(sl)[0]);
        }
        head("REKOMENDASI UNTUKMU");
        ArrayList<Map.Entry<String, Integer>> tg = new ArrayList<>(gen.entrySet());
        java.util.Collections.sort(tg, (a, b) -> b.getValue() - a.getValue());
        if (tg.isEmpty()) box.addView(Rows.note(act, "Nonton beberapa anime dulu, nanti rekomendasinya muncul berdasarkan genre favoritmu."));
        else {
            StringBuilder gs = new StringBuilder("Genre favoritmu: ");
            for (int i = 0; i < Math.min(3, tg.size()); i++) gs.append(i > 0 ? ", " : "").append(tg.get(i).getKey());
            box.addView(Rows.note(act, gs.toString()));
            ArrayList<Anime> rec = new ArrayList<>();
            for (Anime a : Catalog.all) {
                if (perAnime.containsKey(a.slug) || Lib.items.has(a.slug) || Catalog.isHidden(a.slug)) continue;
                int sc = 0;
                for (int i = 0; i < Math.min(3, tg.size()); i++) if (a.genres.contains(tg.get(i).getKey())) sc += 3 - i;
                if (sc > 0) rec.add(a);
            }
            final HashMap<String, Integer> topG = new HashMap<>();
            for (int i = 0; i < Math.min(3, tg.size()); i++) topG.put(tg.get(i).getKey(), 3 - i);
            java.util.Collections.sort(rec, (a, b) -> { int x = 0, y = 0; for (String g : a.genres) if (topG.containsKey(g)) x += topG.get(g); for (String g : b.genres) if (topG.containsKey(g)) y += topG.get(g); return y - x; });
            for (int i = 0; i < Math.min(8, rec.size()); i++) box.addView(Rows.animeRow(act, rec.get(i)));
            if (rec.isEmpty()) box.addView(Rows.note(act, "Belum ada yang cocok di katalog yang sudah dimuat."));
        }

        head("KARAKTER ANIME FAVORIT");
        box.addView(Rows.note(act, Lib.chars.isEmpty() ? "Belum diisi." : android.text.TextUtils.join(", ", Lib.chars)));
        box.addView(Rows.softButton(act, "Ubah karakter favorit", () -> {
            final EditText e = new EditText(act);
            e.setText(android.text.TextUtils.join(", ", Lib.chars));
            e.setHint("Luffy, Levi, Gojo…");
            new AlertDialog.Builder(act).setTitle("Karakter favorit (pisahkan koma, maks 12)").setView(e)
                    .setNegativeButton("Batal", null).setPositiveButton("Simpan", (d, w) -> {
                        Lib.chars.clear();
                        for (String s : e.getText().toString().split(",")) { s = s.trim(); if (!s.isEmpty() && Lib.chars.size() < 12) Lib.chars.add(s.length() > 40 ? s.substring(0, 40) : s); }
                        Lib.backup(act, err -> { Ui.toast(act, err == null ? "Tersimpan." : err); render(); });
                    }).show();
        }));
    }
}

/** Latest updates of airing titles. */
final class ScheduleScreen extends ListScreen {
    ScheduleScreen(MainActivity a) { super(a); }
    @Override String title() { return "Jadwal Rilis Terbaru"; }

    @Override void onShow() {
        box.removeAllViews();
        ArrayList<Anime> on = new ArrayList<>();
        for (Anime a : Catalog.ongoing) if (!Catalog.isHidden(a.slug)) on.add(a);
        for (Anime a : Catalog.custom) if (!on.contains(a)) on.add(0, a);
        if (on.isEmpty()) { box.addView(Rows.note(act, "Daftar anime tayang belum termuat. Buka beranda dulu lalu kembali.")); return; }
        box.addView(Rows.note(act, "Anime yang sedang tayang, yang paling baru diperbarui ada di atas."));
        java.util.Collections.sort(on, (a, b) -> Long.compare(b.updated, a.updated));
        for (Anime a : on) box.addView(Rows.animeRow(act, a));
    }
}

/** Backup & sync with the account, plus the cache cleaner. */
final class SyncScreen extends ListScreen {
    private TextView sizeT;
    SyncScreen(MainActivity a) { super(a); }
    @Override String title() { return "Backup & Performa"; }

    @Override void onShow() {
        box.removeAllViews();
        head("BACKUP & SINKRON ANTAR DEVICE");
        box.addView(Rows.note(act, "Posisi terakhir nonton, status pustaka, catatan, karakter favorit, dan pengaturan notifikasi disimpan di akunmu. Di HP baru, masuk lalu tekan Pulihkan."));
        box.addView(Rows.button(act, "Backup sekarang", () -> {
            Ui.toast(act, "Mengunggah…");
            Lib.backup(act, err -> Ui.toast(act, err == null ? "Backup selesai." : err));
        }));
        box.addView(Rows.softButton(act, "Pulihkan dari akun", () -> {
            Ui.toast(act, "Mengunduh…");
            Lib.restore(act, err -> Ui.toast(act, err == null ? "Data dipulihkan (" + Lib.items.length() + " anime di pustaka)." : err));
        }));
        head("PERFORMA & CACHE");
        sizeT = Rows.note(act, "");
        box.addView(sizeT);
        refreshSize();
        box.addView(Rows.button(act, "Bersihkan cache sekarang", () -> {
            Lib.wipe(act.getCacheDir(), true);
            refreshSize();
            Ui.toast(act, "Cache dibersihkan.");
        }));
        box.addView(Rows.note(act, "Cache otomatis dibersihkan saat aplikasi dibuka jika melewati 120 MB. Posisi nonton dan akun tidak terhapus."));
    }

    private void refreshSize() { sizeT.setText("Ukuran cache: " + String.format(java.util.Locale.US, "%.1f MB", Lib.dirSize(act.getCacheDir()) / 1048576.0)); }
}
