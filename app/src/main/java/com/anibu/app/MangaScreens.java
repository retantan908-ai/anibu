package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Pembaca komik di dalam aplikasi, memakai API resmi MangaDex (daftar, detail, chapter, halaman gambar). */
final class MangaApi {
    private MangaApi() {}
    /** Everything goes through our own server (/mx/...) so networks that block or intercept MangaDex still work. */
    static String base() { return Net.base + "/mx/api"; }
    static String img(String u) { return Net.base + "/mx/img?u=" + android.net.Uri.encode(u); }
    static final String RATING = "&contentRating%5B%5D=safe&contentRating%5B%5D=suggestive";

    static String pick(JSONObject map, String... prefer) {
        if (map == null) return "";
        for (String k : prefer) { String v = map.optString(k, ""); if (!v.isEmpty()) return v; }
        java.util.Iterator<String> it = map.keys();
        while (it.hasNext()) { String v = map.optString(it.next(), ""); if (!v.isEmpty()) return v; }
        return "";
    }
    static final java.util.HashSet<String> hidden = new java.util.HashSet<>();
    /** Comics an admin removed from the app (kept on our server). */
    static void loadHidden(final Runnable done) {
        Net.get("/manga/hidden", (r, e) -> {
            hidden.clear();
            JSONArray a = r == null ? null : r.optJSONArray("ids");
            for (int i = 0; a != null && i < a.length(); i++) hidden.add(a.optString(i));
            done.run();
        });
    }
    static String title(JSONObject m) { JSONObject a = m.optJSONObject("attributes"); return a == null ? "" : pick(a.optJSONObject("title"), "en", "ja-ro", "id"); }
    static String desc(JSONObject m) { JSONObject a = m.optJSONObject("attributes"); return a == null ? "" : pick(a.optJSONObject("description"), "id", "en"); }
    static String cover(JSONObject m) {
        JSONArray rel = m.optJSONArray("relationships");
        for (int i = 0; rel != null && i < rel.length(); i++) {
            JSONObject r = rel.optJSONObject(i);
            if (r == null || !"cover_art".equals(r.optString("type"))) continue;
            JSONObject at = r.optJSONObject("attributes");
            if (at != null && !at.optString("fileName").isEmpty()) return img("https://uploads.mangadex.org/covers/" + m.optString("id") + "/" + at.optString("fileName") + ".256.jpg");
        }
        return "";
    }

    static final String KOMIKUP_PRIMARY = "https://api.komikup.com/api";
    static final String KOMIKUP_FALLBACK = "https://api2.komikup.com/api";
    static void komikUp(String path, long ttl, ApiClient.JsonCallback cb) {
        ApiClient.shared().getExternal(KOMIKUP_PRIMARY, path, ttl, (json, err) -> {
            if (json != null && err == null) { cb.onResult(json, null); return; }
            ApiClient.shared().getExternal(KOMIKUP_FALLBACK, path, ttl, (backup, backupErr) -> {
                if (backup != null && backupErr == null) cb.onResult(backup, null);
                else cb.onResult(null, backupErr != null ? backupErr : err);
            });
        });
    }

    static SharedPreferences sp() { return Net.appCtx.getSharedPreferences("manga", Context.MODE_PRIVATE); }
    static Set<String> read() { return new HashSet<>(sp().getStringSet("read", new HashSet<String>())); }
    static void markRead(String chapterId, String mangaId) {
        Set<String> s = read(); s.add(chapterId);
        sp().edit().putStringSet("read", s).putString("last_" + mangaId, chapterId).apply();
    }
}

final class MangaListScreen extends Screen {
    private String order = "followedCount", query = "";
    private boolean idOnly, komikUp;
    private int offset, req;
    private final HashSet<String> shownIds = new HashSet<>();
    private LinearLayout tabs, status, results, more;

    MangaListScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, Ui.dp(2), 0, Ui.dp(24));
        scroll.addView(page, new ViewGroup.LayoutParams(-1, -2));
        page.addView(Rows.topBar(act, "Komik", true));
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        page.addView(body);
        body.addView(Ui.text(act, "Baca manga, manhwa, dan manhua langsung di NexaStream (sumber: MangaDex).", 12.5f, Ui.MUTED, false));
        Rows.gap(body, 10);
        body.addView(Rows.searchBar(act, "Cari judul komik…", s -> { query = s == null ? "" : s.trim(); reload(); }));
        Rows.gap(body, 8);
        tabs = new LinearLayout(act);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(tabs);
        status = new LinearLayout(act); status.setOrientation(LinearLayout.VERTICAL); body.addView(status);
        results = new LinearLayout(act); results.setOrientation(LinearLayout.VERTICAL); body.addView(results);
        more = new LinearLayout(act); more.setOrientation(LinearLayout.VERTICAL); body.addView(more);
        drawTabs();
        MangaApi.loadHidden(this::reload);
        return scroll;
    }

    private void drawTabs() {
        tabs.removeAllViews();
        String[][] t = {{"followedCount", "Populer"}, {"latestUploadedChapter", "Terbaru"}, {"rating", "Rating"}};
        for (final String[] x : t) addChip(x[1], order.equals(x[0]), () -> { order = x[0]; drawTabs(); reload(); });
        if (!komikUp) addChip("🇮🇩 ID saja", idOnly, () -> { idOnly = !idOnly; drawTabs(); reload(); });
        addChip("KomikUp", komikUp, () -> { komikUp = !komikUp; idOnly = false; drawTabs(); reload(); });
    }
    private void addChip(String label, boolean on, final Runnable r) {
        TextView c = Rows.chip(act, label, on);
        c.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = Ui.dp(6);
        tabs.addView(c, lp);
    }

    private void reload() { offset = 0; shownIds.clear(); results.removeAllViews(); more.removeAllViews(); fetch(); }

    private void fetch() {
        final int id = ++req;
        status.removeAllViews();
        status.addView(Rows.note(act, "Memuat komik…"));
        String lang = idOnly ? "&availableTranslatedLanguage%5B%5D=id" : "&availableTranslatedLanguage%5B%5D=id&availableTranslatedLanguage%5B%5D=en";
        String path = "/manga?limit=100&offset=" + offset + "&includes%5B%5D=cover_art&hasAvailableChapters=true" + lang + MangaApi.RATING
                + (query.isEmpty() ? "&order%5B" + order + "%5D=desc" : "&title=" + Uri.encode(query) + "&order%5Brelevance%5D=desc");
        ApiClient.shared().getExternal(MangaApi.base(), path, 3 * 60 * 1000L, (json, err) -> {
            if (id != req) return;
            status.removeAllViews();
            if (err != null || json == null) {
                status.addView(Rows.note(act, "Komik belum bisa dimuat." + (err == null ? "" : "\n" + err.getMessage())));
                status.addView(Rows.button(act, "Coba lagi", this::fetch));
                return;
            }
            JSONArray arr = json.optJSONArray("data");
            if (arr == null || arr.length() == 0) { if (offset == 0) status.addView(Rows.note(act, "Tidak ada komik yang cocok.")); return; }
            for (int i = 0; i < arr.length(); i++) { JSONObject m = arr.optJSONObject(i); if (m != null) card(m); }
            more.removeAllViews();
            if (arr.length() >= 100) more.addView(Rows.button(act, "Muat lebih banyak", () -> { offset += 100; fetch(); }));
        });
    }


    private void fetchKomikUp(final int requestId) {
        int page = offset / 20 + 1;
        String path = query.isEmpty()
                ? (order.equals("followedCount") ? "/comic/top" : "/comic/newest/page/" + page)
                : "/comic/search/" + Uri.encode(query);
        MangaApi.komikUp(path, 3 * 60 * 1000L, (json, err) -> {
            if (requestId != req) return;
            status.removeAllViews();
            if (err != null || json == null) {
                status.addView(Rows.note(act, "Katalog KomikUp belum bisa dimuat." + (err == null ? "" : "\\n" + err.getMessage())));
                status.addView(Rows.button(act, "Coba lagi", () -> fetchKomikUp(requestId)));
                return;
            }
            JSONObject root = json.optJSONObject("data");
            JSONArray arr = json.optJSONArray("data");
            if (arr == null && root != null) arr = root.optJSONArray("data");
            if (arr == null) { status.addView(Rows.note(act, "Format katalog KomikUp tidak dikenali.")); return; }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item != null) komikUpCard(item);
            }
            more.removeAllViews();
            if (arr.length() >= 20 && query.isEmpty())
                more.addView(Rows.button(act, "Muat lebih banyak", () -> { offset += 20; fetch(); }));
            if (arr.length() == 0 && offset == 0) status.addView(Rows.note(act, "Tidak ada komik yang cocok."));
        });
    }

    private void komikUpCard(final JSONObject item) {
        final String name = item.optString("title", "").trim();
        final String endpoint = item.optString("endpoint", "").trim();
        final String cover = item.optString("image", item.optString("thumbnail", ""));
        final String desc = item.optString("desc", item.optString("description", ""));
        if (name.isEmpty() || endpoint.isEmpty()) return;
        String key = "ku:" + endpoint.toLowerCase(java.util.Locale.ROOT);
        if (!shownIds.add(key)) return;
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        card.setBackground(Ui.glass(17, false));
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF242424, 8, 0, 0));
        card.addView(poster, new LinearLayout.LayoutParams(Ui.dp(76), Ui.dp(106)));
        Ui.clip(poster, 8);
        if (!cover.isEmpty()) ApiClient.shared().loadImage(cover, 200, bmp -> { if (bmp != null) poster.setImageBitmap(bmp); });
        LinearLayout text = new LinearLayout(act);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(Ui.dp(12), 0, 0, 0);
        text.addView(Ui.text(act, name, 14, Color.WHITE, true));
        String type = item.optString("type", "KomikUp");
        text.addView(Ui.text(act, type + " · KomikUp", 11, Ui.MUTED, false));
        TextView d = Ui.text(act, desc.isEmpty() ? "Sinopsis belum tersedia." : desc, 11.5f, 0xFFCECECE, false);
        d.setMaxLines(3);
        d.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(d);
        card.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        card.setOnClickListener(v -> act.push(new KomikUpDetailScreen(act, endpoint, name, cover, desc)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(9);
        results.addView(card, lp);
    }

    private void card(final JSONObject m) {
        final String name = MangaApi.title(m);
        if (name.isEmpty() || MangaApi.hidden.contains(m.optString("id"))) return;
        final String cover = MangaApi.cover(m), desc = MangaApi.desc(m), mid = m.optString("id");
        if (mid.isEmpty() || !shownIds.add(mid)) return; // API pages can overlap; render each title only once.
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        card.setBackground(Ui.glass(17, false));
        final ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF242424, 8, 0, 0));
        card.addView(poster, new LinearLayout.LayoutParams(Ui.dp(76), Ui.dp(106)));
        Ui.clip(poster, 8);
        if (!cover.isEmpty()) ApiClient.shared().loadImage(cover, 200, bmp -> { if (bmp != null) poster.setImageBitmap(bmp); });
        LinearLayout text = new LinearLayout(act);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(Ui.dp(12), 0, 0, 0);
        text.addView(Ui.text(act, name, 14, Color.WHITE, true));
        JSONObject at = m.optJSONObject("attributes");
        String meta = at == null ? "" : (at.optString("status") + (at.optInt("year") > 0 ? " · " + at.optInt("year") : ""));
        TextView mt = Ui.text(act, meta, 11, Ui.MUTED, false);
        mt.setPadding(0, Ui.dp(3), 0, Ui.dp(4));
        text.addView(mt);
        TextView d = Ui.text(act, desc.isEmpty() ? "Sinopsis belum tersedia." : desc, 11.5f, 0xFFCECECE, false);
        d.setMaxLines(3);
        d.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(d);
        card.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        card.setOnClickListener(v -> act.push(new MangaDetailScreen(act, mid, name, cover, desc)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(9);
        results.addView(card, lp);
    }
}

final class MangaChapter {
    String id, num, title, lang; int pages;
    String label() { return (num.isEmpty() ? "Oneshot" : "Ch. " + num) + (title.isEmpty() ? "" : " — " + title); }
}

final class MangaDetailScreen extends Screen {
    private final String mid, name, cover, desc;
    private String lang = "all";
    private boolean newestFirst = false;
    private int offset, req;
    private final ArrayList<MangaChapter> chapters = new ArrayList<>();
    private LinearLayout tags, chips, status, list, more;

    MangaDetailScreen(MainActivity a, String id, String name, String cover, String desc) { super(a); this.mid = id; this.name = name; this.cover = cover; this.desc = desc; }

    @Override View create() {
        ScrollView scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, Ui.dp(2), 0, Ui.dp(28));
        scroll.addView(page, new ViewGroup.LayoutParams(-1, -2));
        page.addView(Rows.topBar(act, "Detail komik", true));
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        page.addView(body);
        LinearLayout head = new LinearLayout(act);
        head.setOrientation(LinearLayout.HORIZONTAL);
        final ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF242424, 8, 0, 0));
        head.addView(poster, new LinearLayout.LayoutParams(Ui.dp(110), Ui.dp(155)));
        Ui.clip(poster, 8);
        if (!cover.isEmpty()) ApiClient.shared().loadImage(cover.replace(".256.jpg", ".512.jpg"), 320, bmp -> { if (bmp != null) poster.setImageBitmap(bmp); });
        LinearLayout side = new LinearLayout(act);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(Ui.dp(12), 0, 0, 0);
        side.addView(Ui.text(act, name, 17, Color.WHITE, true));
        tags = new LinearLayout(act); tags.setOrientation(LinearLayout.VERTICAL);
        side.addView(tags);
        head.addView(side, new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(head);
        Rows.gap(body, 10);
        final TextView syn = Ui.text(act, desc.isEmpty() ? "Sinopsis belum tersedia." : desc, 12.5f, 0xFFD6D6D6, false);
        syn.setMaxLines(5);
        syn.setEllipsize(android.text.TextUtils.TruncateAt.END);
        final boolean[] open = {false};
        syn.setOnClickListener(v -> { open[0] = !open[0]; syn.setMaxLines(open[0] ? 100 : 5); });
        body.addView(syn);
        Rows.gap(body, 12);
        String last = MangaApi.sp().getString("last_" + mid, "");
        body.addView(Ui.text(act, "Chapter", 15, Color.WHITE, true));
        Rows.gap(body, 6);
        chips = new LinearLayout(act); chips.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(chips);
        status = new LinearLayout(act); status.setOrientation(LinearLayout.VERTICAL); body.addView(status);
        list = new LinearLayout(act); list.setOrientation(LinearLayout.VERTICAL); body.addView(list);
        more = new LinearLayout(act); more.setOrientation(LinearLayout.VERTICAL); body.addView(more);
        drawChips();
        loadTags();
        reload();
        if (Session.isAdmin()) {
            Rows.gap(body, 14);
            body.addView(Rows.softButton(act, "Hapus komik ini dari aplikasi (admin)", () -> new android.app.AlertDialog.Builder(act).setTitle("Hapus komik?")
                    .setMessage("Komik ini disembunyikan untuk semua pengguna. Bisa dikembalikan lewat server.").setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus", (d, w) -> {
                        try {
                            Net.post("/admin/manga/hide", new JSONObject().put("id", mid).put("title", name), (r, e) -> {
                                if (e != null) { Ui.toast(act, e); return; }
                                MangaApi.hidden.add(mid);
                                Ui.toast(act, "Komik dihapus dari aplikasi.");
                                act.pop();
                            });
                        } catch (Exception ignored) { }
                    }).show()));
        }
        return scroll;
    }

    private void loadTags() {
        ApiClient.shared().getExternal(MangaApi.base(), "/manga/" + mid, 10 * 60 * 1000L, (json, err) -> {
            if (json == null) return;
            JSONObject d = json.optJSONObject("data"), a = d == null ? null : d.optJSONObject("attributes");
            if (a == null) return;
            StringBuilder sb = new StringBuilder();
            JSONArray t = a.optJSONArray("tags");
            for (int i = 0; t != null && i < t.length() && i < 6; i++) {
                JSONObject at = t.optJSONObject(i) == null ? null : t.optJSONObject(i).optJSONObject("attributes");
                String n = at == null ? "" : MangaApi.pick(at.optJSONObject("name"), "en");
                if (!n.isEmpty()) sb.append(sb.length() > 0 ? " · " : "").append(n);
            }
            tags.removeAllViews();
            TextView st = Ui.text(act, a.optString("status") + (a.optInt("year") > 0 ? " · " + a.optInt("year") : ""), 11.5f, Ui.MUTED, false);
            st.setPadding(0, Ui.dp(4), 0, Ui.dp(4));
            tags.addView(st);
            if (sb.length() > 0) tags.addView(Ui.text(act, sb.toString(), 11.5f, 0xFFBFD4FF, false));
        });
    }

    private void drawChips() {
        chips.removeAllViews();
        chip("Semua", lang.equals("all"), () -> { lang = "all"; drawChips(); reload(); });
        chip("Indonesia", lang.equals("id"), () -> { lang = "id"; drawChips(); reload(); });
        chip("English", lang.equals("en"), () -> { lang = "en"; drawChips(); reload(); });
        chip(newestFirst ? "Terbaru ↓" : "Terlama ↑", false, () -> { newestFirst = !newestFirst; drawChips(); reload(); });
    }
    private void chip(String label, boolean on, final Runnable r) {
        TextView c = Rows.chip(act, label, on);
        c.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = Ui.dp(6);
        chips.addView(c, lp);
    }

    private void reload() { offset = 0; chapters.clear(); list.removeAllViews(); more.removeAllViews(); fetch(); }

    private void fetch() {
        final int id = ++req;
        status.removeAllViews();
        status.addView(Rows.note(act, "Memuat chapter…"));
        String lg = lang.equals("id") ? "&translatedLanguage%5B%5D=id" : lang.equals("en") ? "&translatedLanguage%5B%5D=en" : "&translatedLanguage%5B%5D=id&translatedLanguage%5B%5D=en";
        String path = "/manga/" + mid + "/feed?limit=100&offset=" + offset + lg + "&order%5Bchapter%5D=" + (newestFirst ? "desc" : "asc") + "&includeExternalUrl=0&includeEmptyPages=0" + MangaApi.RATING;
        ApiClient.shared().getExternal(MangaApi.base(), path, 2 * 60 * 1000L, (json, err) -> {
            if (id != req) return;
            status.removeAllViews();
            if (err != null || json == null) {
                status.addView(Rows.note(act, "Chapter belum bisa dimuat." + (err == null ? "" : "\n" + err.getMessage())));
                status.addView(Rows.button(act, "Coba lagi", this::fetch));
                return;
            }
            JSONArray arr = json.optJSONArray("data");
            int got = arr == null ? 0 : arr.length();
            for (int i = 0; i < got; i++) {
                JSONObject o = arr.optJSONObject(i), a = o == null ? null : o.optJSONObject("attributes");
                if (a == null || a.optInt("pages") <= 0 || !a.isNull("externalUrl") && !a.optString("externalUrl").isEmpty()) continue;
                MangaChapter c = new MangaChapter();
                c.id = o.optString("id"); c.num = a.optString("chapter", ""); c.title = a.isNull("title") ? "" : a.optString("title", "").replace("null", "").trim(); c.lang = a.optString("translatedLanguage"); c.pages = a.optInt("pages");
                // one entry per chapter number: Indonesian wins over English, extra scanlation groups are dropped
                int at = -1;
                if (!c.num.isEmpty()) for (int k = 0; k < chapters.size(); k++) if (chapters.get(k).num.equals(c.num)) { at = k; break; }
                if (at < 0) chapters.add(c);
                else if (c.lang.equals("id") && !chapters.get(at).lang.equals("id")) chapters.set(at, c);
            }
            drawList();
            more.removeAllViews();
            if (got >= 100) more.addView(Rows.button(act, "Muat chapter lainnya", () -> { offset += 100; fetch(); }));
            else if (chapters.isEmpty()) status.addView(Rows.note(act, "Belum ada chapter yang bisa dibaca di sini untuk bahasa ini."));
        });
    }

    private void drawList() {
        list.removeAllViews();
        final Set<String> done = MangaApi.read();
        for (int i = 0; i < chapters.size(); i++) {
            final int idx = i;
            MangaChapter c = chapters.get(i);
            TextView row = Ui.text(act, (done.contains(c.id) ? "✓  " : "") + c.label() + "\n" + c.lang.toUpperCase() + " · " + c.pages + " halaman", 13, done.contains(c.id) ? 0xFF8C8C8C : Color.WHITE, true);
            row.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
            row.setBackground(Ui.glass(17, false));
            row.setOnClickListener(v -> act.push(new MangaReaderScreen(act, mid, name, chapters, idx, newestFirst)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(6);
            list.addView(row, lp);
        }
    }

    @Override void onShow() { if (list != null && !chapters.isEmpty()) drawList(); }
}

final class MangaReaderScreen extends Screen {
    private static final class Pg { String url; LinearLayout slot; boolean on, busy; int h; }
    private final String mid, name;
    private final ArrayList<MangaChapter> chapters;
    private final boolean desc;
    private int idx, gen;
    private boolean dead;
    private ScrollView scroll;
    private LinearLayout content;
    private final ArrayList<Pg> pages = new ArrayList<>();
    private int sw;
    private boolean trOn;

    private void toggleTranslate(final MangaChapter c) {
        if (trOn) { MangaApi.sp().edit().putBoolean("translate", false).apply(); openChapter(idx); return; }
        new android.app.AlertDialog.Builder(act).setTitle("Terjemah otomatis")
                .setMessage("Teks bahasa Inggris di halaman komik dibaca dan diterjemahkan ke Indonesia langsung di HP kamu. Pertama kali perlu mengunduh model sekitar 30 MB. Hasilnya otomatis dan bisa kurang sempurna.")
                .setNegativeButton("Batal", null).setPositiveButton("Aktifkan", (d, w) -> {
                    Ui.toast(act, "Menyiapkan terjemahan…");
                    MangaTranslate.ensure(err -> {
                        if (err != null) { Ui.toast(act, err); return; }
                        MangaApi.sp().edit().putBoolean("translate", true).apply();
                        openChapter(idx);
                    });
                }).show();
    }

    MangaReaderScreen(MainActivity a, String mid, String name, ArrayList<MangaChapter> list, int idx, boolean desc) {
        super(a); this.mid = mid; this.name = name; this.chapters = new ArrayList<>(list); this.idx = idx; this.desc = desc;
    }

    @Override View create() {
        sw = act.getResources().getDisplayMetrics().widthPixels;
        FrameLayout root = new FrameLayout(act);
        root.setBackgroundColor(Color.BLACK);
        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(act);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ViewGroup.LayoutParams(-1, -2));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        scroll.getViewTreeObserver().addOnScrollChangedListener(this::refresh);
        openChapter(idx);
        return root;
    }

    private void openChapter(int i) {
        idx = i;
        final int g = ++gen;
        final MangaChapter c = chapters.get(i);
        MangaApi.markRead(c.id, mid);
        pages.clear();
        content.removeAllViews();
        content.addView(Rows.topBar(act, c.label(), true));
        trOn = MangaApi.sp().getBoolean("translate", false);
        if (c.lang.equals("en")) {
            final TextView tg = Rows.chip(act, trOn ? "🌐 Terjemah Indonesia: ON" : "🌐 Terjemah ke Indonesia: OFF", trOn);
            tg.setOnClickListener(v -> toggleTranslate(c));
            LinearLayout.LayoutParams tgp = new LinearLayout.LayoutParams(-2, -2);
            tgp.leftMargin = Ui.dp(12); tgp.bottomMargin = Ui.dp(8);
            content.addView(tg, tgp);
        }
        final TextView st = Rows.note(act, "Memuat halaman…");
        content.addView(st);
        scroll.scrollTo(0, 0);
        ApiClient.shared().getExternal(MangaApi.base(), "/at-home/server/" + c.id, 0, (json, err) -> {
            if (g != gen || dead) return;
            content.removeView(st);
            if (err != null || json == null) {
                content.addView(Rows.note(act, "Halaman belum bisa dimuat." + (err == null ? "" : "\n" + err.getMessage())));
                content.addView(Rows.button(act, "Coba lagi", () -> openChapter(idx)));
                return;
            }
            JSONObject ch = json.optJSONObject("chapter");
            String base = json.optString("baseUrl"), hash = ch == null ? "" : ch.optString("hash");
            JSONArray files = ch == null ? null : ch.optJSONArray("dataSaver");
            String dir = "/data-saver/";
            if (files == null || files.length() == 0) { files = ch == null ? null : ch.optJSONArray("data"); dir = "/data/"; }
            if (files == null || files.length() == 0 || base.isEmpty()) { content.addView(Rows.note(act, "Chapter ini tidak punya halaman yang bisa dibaca.")); nav(); return; }
            for (int k = 0; k < files.length(); k++) {
                Pg p = new Pg();
                p.url = MangaApi.img(base + dir + hash + "/" + files.optString(k));
                p.slot = new LinearLayout(act);
                p.slot.setOrientation(LinearLayout.VERTICAL);
                p.slot.setBackgroundColor(Ui.PANEL);
                p.slot.setMinimumHeight((int) (sw * 1.4f));
                content.addView(p.slot, new LinearLayout.LayoutParams(-1, -2));
                pages.add(p);
            }
            nav();
            scroll.post(this::refresh);
        });
    }

    private void nav() {
        LinearLayout bar = new LinearLayout(act);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Ui.PANEL);
        bar.setPadding(Ui.dp(12), Ui.dp(14), Ui.dp(12), Ui.dp(22));
        final int older = desc ? idx + 1 : idx - 1, newer = desc ? idx - 1 : idx + 1;
        TextView a = Rows.button(act, "◀ Sebelumnya", () -> { if (older >= 0 && older < chapters.size()) openChapter(older); else Ui.toast(act, "Ini chapter paling awal."); });
        TextView b = Rows.button(act, "Berikutnya ▶", () -> { if (newer >= 0 && newer < chapters.size()) openChapter(newer); else Ui.toast(act, "Sudah chapter terbaru."); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.rightMargin = Ui.dp(6);
        bar.addView(a, lp);
        bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(bar);
    }

    private void refresh() {
        if (dead || pages.isEmpty()) return;
        int top = scroll.getScrollY(), vh = Math.max(scroll.getHeight(), 800);
        for (Pg p : pages) {
            int t = p.slot.getTop(), b = p.slot.getBottom();
            boolean near = b > top - vh && t < top + vh * 2;
            boolean far = b < top - vh * 3 || t > top + vh * 4;
            if (near && !p.on && !p.busy) load(p);
            else if (far && p.on) { p.slot.removeAllViews(); p.slot.setMinimumHeight(p.h > 0 ? p.h : (int) (sw * 1.4f)); p.on = false; }
        }
    }

    private void load(final Pg p) {
        p.busy = true;
        final int g = gen;
        ApiClient.shared().loadImage(p.url, sw, bmp -> {
            p.busy = false;
            if (dead || g != gen) return;
            p.slot.removeAllViews();
            if (bmp == null) {
                TextView t = Ui.text(act, "Gagal memuat halaman — ketuk untuk coba lagi", 12, 0xFFB0B0B0, false);
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, Ui.dp(60), 0, Ui.dp(60));
                t.setOnClickListener(v -> { p.slot.removeAllViews(); load(p); });
                p.slot.addView(t);
                return;
            }
            p.on = true;
            Bitmap hit = trOn ? MangaTranslate.cached(p.url) : null;
            fill(p, hit != null ? hit : bmp);
            if (trOn && hit == null) MangaTranslate.ensure(err -> {
                if (err != null) return;
                MangaTranslate.page(p.url, bmp, out -> {
                    if (out == null || dead || g != gen || !p.on) return;
                    p.slot.removeAllViews();
                    fill(p, out);
                });
            });
        });
    }

    private void fill(Pg p, Bitmap bmp) {
        float k = sw / (float) bmp.getWidth();
        int w = bmp.getWidth(), h = bmp.getHeight();
        p.h = (int) (h * k);
        p.slot.setMinimumHeight(0);
        for (int y = 0; y < h; y += 2800) {
            int seg = Math.min(2800, h - y);
            Bitmap part = (y == 0 && seg == h) ? bmp : Bitmap.createBitmap(bmp, 0, y, w, seg);
            ImageView iv = new ImageView(act);
            iv.setScaleType(ImageView.ScaleType.FIT_XY);
            iv.setImageBitmap(part);
            p.slot.addView(iv, new LinearLayout.LayoutParams(-1, Math.max(1, (int) (seg * k))));
        }
    }

    @Override void onDestroy() { dead = true; }
}


/** Detail and reader for KomikUp; kept inside the existing Komik section. */
final class KomikUpDetailScreen extends Screen {
    private final String endpoint, initialName, initialCover, initialDesc;
    private LinearLayout status, chapterList;
    private final ArrayList<KomikUpChapter> chapters = new ArrayList<>();
    KomikUpDetailScreen(MainActivity a, String ep, String name, String cover, String desc) {
        super(a); endpoint = ep; initialName = name; initialCover = cover; initialDesc = desc;
    }
    @Override View create() {
        ScrollView scroll = new ScrollView(act);
        LinearLayout page = new LinearLayout(act); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, Ui.dp(2), 0, Ui.dp(24)); scroll.addView(page);
        page.addView(Rows.topBar(act, "Detail komik", true));
        LinearLayout body = new LinearLayout(act); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), 0, Ui.dp(16), 0); page.addView(body);
        LinearLayout head = new LinearLayout(act); head.setOrientation(LinearLayout.HORIZONTAL);
        ImageView poster = new ImageView(act); poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        head.addView(poster, new LinearLayout.LayoutParams(Ui.dp(110), Ui.dp(155)));
        Ui.clip(poster, 8);
        if (!initialCover.isEmpty()) ApiClient.shared().loadImage(initialCover, 320, bmp -> { if (bmp != null) poster.setImageBitmap(bmp); });
        LinearLayout side = new LinearLayout(act); side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(Ui.dp(12), 0, 0, 0);
        side.addView(Ui.text(act, initialName, 17, Color.WHITE, true));
        side.addView(Ui.text(act, "KomikUp", 11, Ui.MUTED, false));
        head.addView(side, new LinearLayout.LayoutParams(0, -2, 1)); body.addView(head);
        Rows.gap(body, 10);
        TextView desc = Ui.text(act, initialDesc.isEmpty() ? "Sinopsis belum tersedia." : initialDesc, 12.5f, 0xFFD6D6D6, false);
        desc.setMaxLines(8); body.addView(desc);
        Rows.gap(body, 12);
        body.addView(Ui.text(act, "Daftar chapter", 15, Color.WHITE, true));
        status = new LinearLayout(act); status.setOrientation(LinearLayout.VERTICAL); body.addView(status);
        chapterList = new LinearLayout(act); chapterList.setOrientation(LinearLayout.VERTICAL); body.addView(chapterList);
        load(); return scroll;
    }
    private void load() {
        status.removeAllViews(); status.addView(Rows.note(act, "Memuat chapter KomikUp…"));
        String ep = endpoint.startsWith("/") ? endpoint : "/" + endpoint;
        MangaApi.komikUp("/comic/info" + ep, 3 * 60 * 1000L, (json, err) -> {
            status.removeAllViews();
            if (json == null || err != null) {
                status.addView(Rows.note(act, "Detail KomikUp gagal dimuat." + (err == null ? "" : "\\n" + err.getMessage())));
                status.addView(Rows.button(act, "Coba lagi", this::load)); return;
            }
            JSONObject data = json.optJSONObject("data");
            JSONArray arr = data == null ? null : data.optJSONArray("chapter_list");
            if (arr == null && data != null) arr = data.optJSONArray("chapters");
            chapters.clear(); chapterList.removeAllViews();
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i); if (o == null) continue;
                String epc = o.optString("endpoint", "").trim();
                if (epc.isEmpty()) continue;
                KomikUpChapter c = new KomikUpChapter();
                c.endpoint = epc; c.name = o.optString("name", o.optString("title", "Chapter " + (i + 1)));
                boolean duplicate = false;
                for (KomikUpChapter old : chapters) if (old.endpoint.equalsIgnoreCase(c.endpoint)) { duplicate = true; break; }
                if (duplicate) continue;
                chapters.add(c);
            }
            if (chapters.isEmpty()) { status.addView(Rows.note(act, "Daftar chapter belum tersedia.")); return; }
            for (int i = 0; i < chapters.size(); i++) {
                final int index = i; KomikUpChapter c = chapters.get(i);
                TextView row = Ui.text(act, c.name + "\\nKomikUp", 13, Color.WHITE, true);
                row.setPadding(Ui.dp(12), Ui.dp(11), Ui.dp(12), Ui.dp(11));
                row.setBackground(Ui.glass(17, false));
                row.setOnClickListener(v -> act.push(new KomikUpReaderScreen(act, initialName, chapters, index)));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = Ui.dp(6); chapterList.addView(row, lp);
            }
        });
    }
}

final class KomikUpChapter {
    String endpoint, name;
}

final class KomikUpReaderScreen extends Screen {
    private final String comicName;
    private final ArrayList<KomikUpChapter> chapters;
    private int index, request;
    private LinearLayout content;
    KomikUpReaderScreen(MainActivity a, String name, ArrayList<KomikUpChapter> list, int i) {
        super(a); comicName = name; chapters = new ArrayList<>(list); index = i;
    }
    @Override View create() {
        ScrollView scroll = new ScrollView(act); scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(act); content.setOrientation(LinearLayout.VERTICAL);
        content.setBackgroundColor(Color.BLACK); scroll.addView(content);
        open(index); return scroll;
    }
    private void open(int i) {
        index = i; final int req = ++request;
        KomikUpChapter c = chapters.get(i);
        content.removeAllViews();
        content.addView(Rows.topBar(act, comicName + " · " + c.name, true));
        content.addView(Rows.note(act, "Memuat halaman…"));
        String ep = c.endpoint.startsWith("/") ? c.endpoint : "/" + c.endpoint;
        MangaApi.komikUp("/comic/chapter" + ep, 5 * 60 * 1000L, (json, err) -> {
            if (req != request) return;
            content.removeAllViews(); content.addView(Rows.topBar(act, c.name, true));
            if (json == null || err != null) {
                content.addView(Rows.note(act, "Halaman chapter gagal dimuat." + (err == null ? "" : "\\n" + err.getMessage())));
                content.addView(Rows.button(act, "Coba lagi", () -> open(index))); nav(); return;
            }
            JSONObject data = json.optJSONObject("data");
            JSONArray images = data == null ? null : data.optJSONArray("image");
            if (images == null && data != null) images = data.optJSONArray("images");
            int count = 0;
            for (int p = 0; images != null && p < images.length(); p++) {
                String url = images.optString(p, "");
                if (url.isEmpty()) continue;
                if (!url.startsWith("http")) url = "https://www.komikup.com" + (url.startsWith("/") ? "" : "/") + url;
                final String imageUrl = url;
                ImageView image = new ImageView(act); image.setAdjustViewBounds(true);
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                content.addView(image, new LinearLayout.LayoutParams(-1, -2));
                ApiClient.shared().loadImage(imageUrl, act.getResources().getDisplayMetrics().widthPixels, bmp -> {
                    if (bmp != null) image.setImageBitmap(bmp);
                    else image.setContentDescription("Gambar gagal dimuat");
                });
                count++;
            }
            if (count == 0) content.addView(Rows.note(act, "Belum ada gambar halaman pada chapter ini."));
            nav();
        });
    }
    private void nav() {
        LinearLayout bar = new LinearLayout(act); bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Ui.PANEL);
        bar.setPadding(Ui.dp(12), Ui.dp(12), Ui.dp(12), Ui.dp(22));
        TextView prev = Rows.button(act, "◀ Sebelumnya", () -> { if (index + 1 < chapters.size()) open(index + 1); else Ui.toast(act, "Tidak ada chapter sebelumnya."); });
        TextView next = Rows.button(act, "Berikutnya ▶", () -> { if (index > 0) open(index - 1); else Ui.toast(act, "Tidak ada chapter berikutnya."); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.rightMargin = Ui.dp(6);
        bar.addView(prev, lp); bar.addView(next, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(bar);
    }
}
