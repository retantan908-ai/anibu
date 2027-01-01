package com.anibu.app;

import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Anime detail: poster, genres, synopsis and the episode list that opens the player. */
final class DetailScreen extends Screen {
    private final Anime anime;
    private LinearLayout col;
    private final ArrayList<String> epSlugs = new ArrayList<>();
    private final ArrayList<String> epTitles = new ArrayList<>();
    private LinearLayout episodeListBox;
    private int episodeShown = 60;
    private String detailSlug;
    private boolean slugFallbackTried;

    private TextView saveBtn;

    private void libDialog() {
        if (!Session.loggedIn()) { act.openLogin(); return; }
        Lib.load(err -> {
            org.json.JSONObject cur = Lib.item(anime.slug);
            final int[] sel = {-1};
            if (cur != null) for (int i = 0; i < Lib.ST.length; i++) if (Lib.ST[i].equals(cur.optString("st"))) sel[0] = i;
            final boolean[] fav = {cur != null && cur.optBoolean("fav")};
            LinearLayout w = new LinearLayout(act);
            w.setOrientation(LinearLayout.VERTICAL);
            w.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
            final android.widget.EditText note = new android.widget.EditText(act);
            note.setHint("Catatan pribadi");
            note.setText(cur == null ? "" : cur.optString("note"));
            w.addView(note);
            final android.widget.RadioGroup rg = new android.widget.RadioGroup(act);
            String[] names = new String[Lib.ST_NAME.length + 1];
            names[0] = "Tanpa status";
            System.arraycopy(Lib.ST_NAME, 0, names, 1, Lib.ST_NAME.length);
            for (int i = 0; i < names.length; i++) {
                android.widget.RadioButton rb = new android.widget.RadioButton(act);
                rb.setText(names[i]);
                rb.setId(100 + i);
                rg.addView(rb);
            }
            rg.check(100 + sel[0] + 1);
            rg.setOnCheckedChangeListener((g, id) -> sel[0] = id - 101);
            w.addView(rg, 0);
            new android.app.AlertDialog.Builder(act).setTitle(anime.title).setView(w)
                    .setNeutralButton(fav[0] ? "Hapus favorit" : "★ Jadikan favorit", (d, i) -> Lib.setItem(anime, sel[0] < 0 ? "" : Lib.ST[sel[0]], note.getText().toString(), !fav[0], e2 -> Ui.toast(act, e2 == null ? "Tersimpan." : e2)))
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Simpan", (d, i) -> Lib.setItem(anime, sel[0] < 0 ? "" : Lib.ST[sel[0]], note.getText().toString(), fav[0], e2 -> Ui.toast(act, e2 == null ? "Tersimpan." : e2))).show();
        });
    }

    private void setSaved(boolean on) {
        if (saveBtn != null) saveBtn.setText(on ? "Tersimpan (tekan untuk menghapus)" : "Simpan anime");
    }

    DetailScreen(MainActivity a, Anime anime) { super(a); this.anime = anime; this.detailSlug = anime.slug; }

    @Override View create() {
        if (Catalog.isHidden(anime.slug) && !Session.isStaff()) { Ui.toast(act, "Anime ini sudah dihapus."); act.getWindow().getDecorView().post(act::onBackPressed); }
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(20));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, anime.title, true));
        saveBtn = Rows.softButton(act, "Simpan anime", new Runnable() {
            @Override public void run() {
                if (!Session.loggedIn()) { act.openLogin(); return; }
                Saved.toggle(anime, on -> setSaved(on));
            }
        });
        LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(-1, -2);
        sbp.setMargins(Ui.dp(16), Ui.dp(2), Ui.dp(16), Ui.dp(4));
        col.addView(saveBtn, sbp);
        Saved.check(anime.slug, on -> setSaved(on));
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-1, -2);
        lbp.setMargins(Ui.dp(16), 0, Ui.dp(16), Ui.dp(4));
        col.addView(Rows.softButton(act, "Status & catatan pribadi", this::libDialog), lbp);
        if (Session.isStaff() && (Session.role.equals("admin") || Session.role.equals("superadmin"))) {
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
            hp.setMargins(Ui.dp(16), 0, Ui.dp(16), Ui.dp(4));
            col.addView(Rows.softButton(act, "Hapus anime ini dari aplikasi (admin)", new Runnable() {
                @Override public void run() {
                    new android.app.AlertDialog.Builder(act).setTitle("Sembunyikan anime?")
                            .setMessage(anime.title + " tidak akan tampil lagi untuk semua pengguna. Bisa dikembalikan dari Admin Panel > Anime.")
                            .setNegativeButton("Batal", null)
                            .setPositiveButton("Hapus", (dlg, w) -> {
                                try {
                                    Net.post("/admin/hidden", new org.json.JSONObject().put("id", anime.slug).put("title", anime.title), (res, err) -> {
                                        if (err != null) { Ui.toast(act, err); return; }
                                        Catalog.hidden.add(anime.slug);
                                        Catalog.loadHidden();
                                        Ui.toast(act, "Anime disembunyikan.");
                                        act.pop();
                                    });
                                } catch (Exception ignored) { }
                            }).show();
                }
            }), hp);
        }
        load();
        return sv;
    }

    private LinearLayout body() {
        LinearLayout b = new LinearLayout(act);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        return b;
    }

    private void load() {
        final LinearLayout b = body();
        col.addView(b);
        fetchDetail(b);
    }

    private void fetchDetail(final LinearLayout b) {
        b.removeAllViews();
        b.addView(Rows.note(act, "Mengambil detail anime…"));
        String safe = detailSlug.replaceAll("[^A-Za-z0-9._~-]", "");
        ApiClient.shared().get("/api/series/" + safe, 10 * 60 * 1000L, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception e) {
                b.removeAllViews();
                if (e != null || json == null) {
                    b.addView(Rows.note(act, "Detail gagal dimuat: " + (e == null ? "respons kosong" : e.getMessage())));
                    b.addView(Rows.button(act, "Coba lagi", new Runnable() {
                        @Override public void run() { fetchDetail(b); }
                    }));
                    return;
                }
                JSONObject data = json.optJSONObject("data");
                if (data == null) data = json;
                if (!slugFallbackTried && findEpisodes(data, 0) == null) {
                    slugFallbackTried = true;
                    Catalog.searchRemote(anime.title, results -> {
                        Anime match = null;
                        for (Anime candidate : results) {
                            if (candidate.title.equalsIgnoreCase(anime.title) && !candidate.slug.equals(detailSlug)) {
                                match = candidate;
                                break;
                            }
                        }
                        if (match != null) {
                            detailSlug = match.slug;
                            fetchDetail(b);
                        } else {
                            render(b, json);
                        }
                    });
                    return;
                }
                render(b, json);
            }
        });
    }

    private static String textOf(Object o) {
        if (o instanceof String) return ((String) o).trim();
        StringBuilder sb = new StringBuilder();
        if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) {
                String s = textOf(a.opt(i));
                if (!s.isEmpty()) { if (sb.length() > 0) sb.append("\n\n"); sb.append(s); }
            }
        } else if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            String s = textOf(j.opt("paragraphs"));
            if (s.isEmpty()) s = Anime.str(j, "text", "content");
            return s;
        }
        return sb.toString();
    }

    private void render(LinearLayout b, JSONObject json) {
        JSONObject data = json.optJSONObject("data");
        if (data == null) data = json;

        String posterUrl = Anime.str(data, "poster", "image", "thumbnail", "cover");
        if (!posterUrl.isEmpty() && anime.poster.isEmpty()) anime.poster = posterUrl;
        String synopsis = textOf(data.opt("synopsis"));
        if (synopsis.isEmpty()) synopsis = textOf(data.opt("description"));
        if (synopsis.isEmpty()) synopsis = textOf(data.opt("sinopsis"));

        // genres can be plain strings or {title, slug} objects
        ArrayList<String> names = new ArrayList<>();
        boolean restricted = false;
        JSONArray ga = data.optJSONArray("genres");
        if (ga == null) ga = data.optJSONArray("genre");
        if (ga != null) {
            for (int i = 0; i < ga.length(); i++) {
                Object g = ga.opt(i);
                String name = g instanceof JSONObject ? Anime.str((JSONObject) g, "title", "name") : String.valueOf(g);
                String slug = g instanceof JSONObject ? Anime.str((JSONObject) g, "slug", "title", "name") : name;
                if (name.isEmpty() || "null".equals(name)) continue;
                if (!Genre.allowed(slug) || !Genre.allowed(name)) restricted = true;
                else names.add(name);
            }
        }

        LinearLayout head = new LinearLayout(act);
        head.setBackground(Ui.glass(20, false));
        head.setPadding(Ui.dp(12), Ui.dp(14), Ui.dp(12), Ui.dp(14));
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF252525, 14, 0, 0));
        head.addView(poster, new LinearLayout.LayoutParams(Ui.dp(112), Ui.dp(158)));
        Ui.clip(poster, 14);
        Ui.poster(poster, anime, Ui.dp(180), false);

        LinearLayout info = new LinearLayout(act);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(14), 0, 0, 0);
        String title = Anime.str(data, "title", "name");
        TextView t = Ui.text(act, title.isEmpty() ? anime.title : title, 19, Color.WHITE, true);
        info.addView(t);
        String[][] facts = {{"type", "Tipe"}, {"status", "Status"}, {"score", "Skor"}, {"rating", "Rating"},
                {"studio", "Studio"}, {"duration", "Durasi"}, {"aired", "Tayang"}, {"released", "Rilis"},
                {"total_episode", "Episode"}};
        for (String[] f : facts) {
            Object v = data.opt(f[0]);
            if (v == null || v == JSONObject.NULL) continue;
            String s = String.valueOf(v).trim();
            if (s.isEmpty() || s.startsWith("{") || s.startsWith("[")) continue;
            TextView r = Ui.text(act, f[1] + ": " + s, 12, Ui.MUTED, false);
            r.setPadding(0, Ui.dp(4), 0, 0);
            info.addView(r);
        }
        head.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        b.addView(head);
        Rows.gap(b, 14);

        if (!names.isEmpty()) {
            FlowLayout flow = new FlowLayout(act);
            for (String n : names) flow.addView(Rows.chip(act, n, false));
            b.addView(flow, new LinearLayout.LayoutParams(-1, -2));
            Rows.gap(b, 14);
        }
        b.addView(Ui.text(act, "Sinopsis", 17, Color.WHITE, true));
        Rows.gap(b, 6);
        TextView syn = Ui.text(act, synopsis.isEmpty() ? "Sinopsis belum tersedia." : synopsis, 13, 0xFFCECECE, false);
        syn.setLineSpacing(Ui.dp(3), 1f);
        b.addView(syn);
        final String origSyn = synopsis;
        Net.get("/anime/over/" + android.net.Uri.encode(anime.slug), (r, e) -> {
            if (r != null && !r.optString("synopsis").isEmpty()) syn.setText(r.optString("synopsis"));
        });
        if (Session.isStaff() && (Session.role.equals("admin") || Session.role.equals("superadmin"))) {
            b.addView(Rows.softButton(act, "Ubah sinopsis (admin)", () -> {
                final android.widget.EditText ed = new android.widget.EditText(act);
                ed.setText(syn.getText());
                ed.setMinLines(5);
                ed.setGravity(android.view.Gravity.TOP);
                new android.app.AlertDialog.Builder(act).setTitle("Ubah sinopsis").setView(ed).setNegativeButton("Batal", null)
                        .setNeutralButton("Kembalikan asli", (d, w) -> {
                            try { Net.put("/admin/synopsis", new JSONObject().put("slug", anime.slug).put("text", ""), (r, e) -> { syn.setText(origSyn.isEmpty() ? "Sinopsis belum tersedia." : origSyn); Ui.toast(act, e == null ? "Dikembalikan." : e); }); } catch (Exception ignored) { }
                        })
                        .setPositiveButton("Simpan", (d, w) -> {
                            try { Net.put("/admin/synopsis", new JSONObject().put("slug", anime.slug).put("text", ed.getText().toString()), (r, e) -> { if (e == null) syn.setText(ed.getText().toString()); Ui.toast(act, e == null ? "Sinopsis disimpan." : e); }); } catch (Exception ignored) { }
                        }).show();
            }));
        }
        Rows.gap(b, 18);

        b.addView(Ui.text(act, "Daftar episode", 17, Color.WHITE, true));
        Rows.gap(b, 8);
        if (restricted) {
            b.addView(Rows.note(act, "Daftar episode disembunyikan karena anime ini memuat kategori yang dibatasi untuk pengalaman remaja."));
            return;
        }
        collectEpisodes(data);
        final LinearLayout fb = b;
        View emptyNote = null;
        if (epSlugs.isEmpty()) {
            emptyNote = Rows.note(act, "Daftar episode belum tersedia. Kunci respons: " + Catalog.keys(data));
            b.addView(emptyNote);
        } else buildEpisodeUi(b);
        final View en = emptyNote;
        // episode tambahan dari admin (untuk anime dari API luar)
        Net.get("/anime/extra/" + android.net.Uri.encode(detailSlug), (r, e) -> {
            if (r == null) return;
            JSONArray a = r.optJSONArray("eps");
            if (a == null || a.length() == 0) return;
            for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) { epSlugs.add(o.optString("eps_slug")); epTitles.add(o.optString("eps_title")); } }
            if (episodeListBox != null) renderEpisodeRows();
            else { if (en != null) fb.removeView(en); buildEpisodeUi(fb); }
        });
        if (Session.isStaff() && (Session.role.equals("admin") || Session.role.equals("superadmin")))
            b.addView(Rows.softButton(act, "Episode tambahan (admin)", this::extraDialog));
    }

    private void buildEpisodeUi(LinearLayout b) {
        b.addView(Rows.button(act, "▶  Mulai nonton", new Runnable() {
            @Override public void run() { play(firstEpisode()); }
        }));
        episodeListBox = new LinearLayout(act);
        episodeListBox.setOrientation(LinearLayout.VERTICAL);
        b.addView(episodeListBox);
        renderEpisodeRows();
    }

    /** Admin: attach extra episodes (video links) to an anime that comes from the outside API. */
    private void extraDialog() {
        Net.get("/admin/extra/" + android.net.Uri.encode(detailSlug), (r, e) -> {
            if (e != null || r == null) { Ui.toast(act, e == null ? "Gagal memuat." : e); return; }
            final JSONArray a = r.optJSONArray("eps");
            String[] names = new String[a == null ? 0 : a.length()];
            for (int i = 0; i < names.length; i++) names[i] = a.optJSONObject(i).optString("title");
            new android.app.AlertDialog.Builder(act).setTitle("Episode tambahan (" + names.length + ")")
                    .setItems(names, (d, i) -> {
                        final JSONObject x = a.optJSONObject(i);
                        new android.app.AlertDialog.Builder(act).setTitle(x.optString("title")).setItems(new String[]{"Hapus episode ini"}, (d2, k) ->
                                Net.delete("/admin/extra/" + android.net.Uri.encode(detailSlug) + "/" + x.optLong("id"), (rr, ee) -> Ui.toast(act, ee == null ? "Dihapus. Buka ulang halaman untuk melihat." : ee))).show();
                    })
                    .setNegativeButton("Tutup", null)
                    .setPositiveButton("+ Tambah (link video)", (d, w) -> addExtra()).show();
        });
    }

    private void addExtra() {
        final android.widget.EditText t = new android.widget.EditText(act); t.setHint("Judul episode (mis. Episode 13)");
        final android.widget.EditText u = new android.widget.EditText(act); u.setHint("Link video (https://…mp4 / m3u8)");
        u.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        final android.widget.CheckBox nf = new android.widget.CheckBox(act); nf.setText("Kirim notifikasi episode baru"); nf.setChecked(true);
        LinearLayout w = new LinearLayout(act); w.setOrientation(LinearLayout.VERTICAL); w.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), 0);
        w.addView(t); w.addView(u); w.addView(nf);
        new android.app.AlertDialog.Builder(act).setTitle("Tambah episode").setView(w).setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (d, x) -> {
                    try {
                        Net.post("/admin/extra/" + android.net.Uri.encode(detailSlug), new JSONObject().put("title", t.getText().toString().trim()).put("url", u.getText().toString().trim())
                                .put("notify", nf.isChecked()).put("animeTitle", anime.title).put("poster", anime.poster),
                                (r, e) -> Ui.toast(act, e == null ? "Episode ditambahkan. Buka ulang halaman." : e));
                    } catch (Exception ignored) { }
                }).show();
    }

    private void renderEpisodeRows() {
        if (episodeListBox == null) return;
        episodeListBox.removeAllViews();
        int end = Math.min(epSlugs.size(), episodeShown);
        for (int i = 0; i < end; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
            row.setBackground(Ui.round(Ui.PANEL_2, 16, 0, 0));
            row.addView(new IconView(act, IconView.PLAY, Ui.PURPLE), new LinearLayout.LayoutParams(Ui.dp(14), Ui.dp(14)));
            TextView et = Ui.text(act, epTitles.get(i), 13.5f, Color.WHITE, true);
            et.setPadding(Ui.dp(12), 0, 0, 0);
            row.addView(et, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(6);
            episodeListBox.addView(row, lp);
            row.setOnClickListener(v -> play(idx));
        }
        if (end < epSlugs.size()) {
            TextView more = Rows.softButton(act, "Muat lebih banyak  •  " + end + "/" + epSlugs.size(), () -> {
                episodeShown = Math.min(epSlugs.size(), episodeShown + 60);
                renderEpisodeRows();
            });
            episodeListBox.addView(more, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    /** Finds the episode list wherever the API put it: first array of objects that carry an id/slug/url. */
    private static JSONArray findEpisodes(Object node, int depth) {
        if (node == null || depth > 4) return null;
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            for (String k : new String[]{"episodes", "episode_list", "episodeList", "eps", "chapters"}) {
                JSONArray a = o.optJSONArray(k);
                if (a != null && a.length() > 0) return a;
            }
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                JSONArray r = findEpisodes(o.opt(it.next()), depth + 1);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void collectEpisodes(JSONObject data) {
        JSONArray eps = findEpisodes(data, 0);
        if (eps == null) return;
        for (int i = 0; i < eps.length(); i++) {
            JSONObject o = eps.optJSONObject(i);
            if (o == null) continue;
            String slug = Anime.str(o, "eps_slug", "episodeSlug", "episode_slug", "slug", "episodeId", "episode_id", "id");
            if (slug.isEmpty()) {
                String href = Anime.str(o, "href", "url", "link");
                while (href.endsWith("/")) href = href.substring(0, href.length() - 1);
                if (!href.isEmpty()) slug = href.substring(href.lastIndexOf('/') + 1);
            }
            if (slug.isEmpty() && o.opt("id") != null && !o.isNull("id")) slug = String.valueOf(o.opt("id"));
            if (slug.isEmpty()) continue;
            String t = Anime.str(o, "eps_title", "title", "name", "episode", "number").replaceAll("\\s+", " ");
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("-episode-(\\d+)$").matcher(slug);
            if (m.find()) t = "Episode " + Integer.parseInt(m.group(1));
            else if (t.matches("\\d+(\\.\\d+)?")) t = "Episode " + t;
            epSlugs.add(slug);
            epTitles.add(t.isEmpty() ? "Episode " + (i + 1) : t);
        }
    }

    /** The API usually lists newest first, so pick the episode with the lowest number in its title. */
    private int firstEpisode() {
        int best = 0;
        long bestNum = Long.MAX_VALUE;
        for (int i = 0; i < epTitles.size(); i++) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(epTitles.get(i));
            long last = -1;
            while (m.find()) {
                try { last = Long.parseLong(m.group(1)); } catch (NumberFormatException ignored) { }
            }
            if (last >= 0 && last < bestNum) { bestNum = last; best = i; }
        }
        return best;
    }

    private void play(int index) {
        Intent i = new Intent(act, PlayerActivity.class);
        i.putExtra("slugs", epSlugs.toArray(new String[0]));
        i.putExtra("titles", epTitles.toArray(new String[0]));
        i.putExtra("index", index);
        i.putExtra("animeSlug", detailSlug);
        i.putExtra("animeTitle", anime.title);
        i.putExtra("animePoster", anime.poster);
        act.startActivity(i);
    }
}
