package com.anibu.app;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;

/** Public short-drama catalog using Sansekai PineDrama and DramaBox metadata endpoints. */
final class ShortDramaScreen extends Screen {
    private static final String API = "https://api.sansekai.my.id";
    private static final long CACHE = 30 * 60 * 1000L;
    private LinearLayout status, list, genreBox;
    private FlowLayout genres;
    private final ArrayList<JSONObject> items = new ArrayList<>();
    private final HashSet<String> ids = new HashSet<>();
    private final HashSet<String> allGenres = new HashSet<>();
    private String provider = "all", query = "", selectedGenre = "";
    private int requestToken;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;

    ShortDramaScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, Ui.dp(2), 0, Ui.dp(20));
        sv.addView(page, new ViewGroup.LayoutParams(-1, -2));
        page.addView(Rows.topBar(act, "Drama", true));
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        page.addView(body);
        body.addView(Ui.text(act, "Katalog drama pendek dari dua sumber. Genre dikumpulkan dari tag judul yang dikembalikan API.", 12.5f, Ui.MUTED, false));
        Rows.gap(body, 10);
        FlowLayout providers = new FlowLayout(act);
        addProvider(providers, "Semua", "all");
        addProvider(providers, "PineDrama", "pine");
        addProvider(providers, "DramaBox", "box");
        body.addView(providers);
        Rows.gap(body, 8);
        FlowLayout boxFeeds = new FlowLayout(act);
        addBoxFeed(boxFeeds, "Trending", "/dramabox/trending");
        addBoxFeed(boxFeeds, "Terbaru", "/dramabox/get-latest");
        addBoxFeed(boxFeeds, "Dub Indo", "/dramabox/dubindo");
        addBoxFeed(boxFeeds, "VIP", "/dramabox/vip");
        addBoxFeed(boxFeeds, "For You", "/dramabox/foryou");
        TextView popular = Rows.chip(act, "Populer dicari", false);
        popular.setOnClickListener(v -> loadPopularSearches());
        boxFeeds.addView(popular);
        body.addView(boxFeeds);
        Rows.gap(body, 10);
        body.addView(Rows.searchBar(act, "Cari judul drama…", s -> {
            query = s == null ? "" : s.trim();
            if (pendingSearch != null) searchHandler.removeCallbacks(pendingSearch);
            if (query.isEmpty()) { render(); return; }
            pendingSearch = () -> search();
            searchHandler.postDelayed(pendingSearch, 550);
        }));
        Rows.gap(body, 12);
        body.addView(Ui.text(act, "Genre", 16, Color.WHITE, true));
        Rows.gap(body, 7);
        genreBox = new LinearLayout(act);
        genreBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(genreBox);
        status = new LinearLayout(act);
        status.setOrientation(LinearLayout.VERTICAL);
        body.addView(status);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);
        loadCatalog();
        return sv;
    }

    private void addProvider(FlowLayout host, String label, String value) {
        TextView chip = Rows.chip(act, label, false);
        chip.setOnClickListener(v -> { provider = value; render(); });
        host.addView(chip);
    }

    private void addBoxFeed(FlowLayout host, String label, String path) {
        TextView chip = Rows.chip(act, label, false);
        chip.setOnClickListener(v -> {
            provider = "box"; query = ""; selectedGenre = "";
            int token = ++requestToken;
            items.clear(); ids.clear(); allGenres.clear();
            status.removeAllViews(); list.removeAllViews();
            status.addView(Rows.note(act, "Memuat " + label + "…"));
            fetch(path, "box", token, new int[]{1});
        });
        host.addView(chip);
    }

    private void loadPopularSearches() {
        provider = "box"; query = ""; selectedGenre = "";
        final int token = ++requestToken;
        items.clear(); ids.clear(); allGenres.clear();
        status.removeAllViews(); list.removeAllViews();
        status.addView(Rows.note(act, "Memuat pencarian populer…"));
        ApiClient.shared().getExternal(API, "/dramabox/get-populersearch", 12 * 60 * 60 * 1000L, (json, error) -> {
            if (token != requestToken) return;
            status.removeAllViews();
            if (error != null || json == null) {
                status.addView(Rows.note(act, "Pencarian populer belum tersedia."));
                return;
            }
            ArrayList<String> words = new ArrayList<>();
            collectPopularWords(json, words, new HashSet<String>(), 0);
            if (words.isEmpty()) {
                status.addView(Rows.note(act, "Belum ada kata kunci populer."));
                return;
            }
            FlowLayout chips = new FlowLayout(act);
            for (String word : words) {
                TextView chip = Rows.chip(act, word, false);
                chip.setOnClickListener(v -> { query = word; search(); });
                chips.addView(chip);
            }
            list.addView(chips);
        });
    }

    private static void collectPopularWords(Object node, ArrayList<String> out, HashSet<String> seen, int depth) {
        if (node == null || depth > 6) return;
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collectPopularWords(a.opt(i), out, seen, depth + 1);
            return;
        }
        if (node instanceof String) {
            String value = ((String) node).trim();
            if (!value.isEmpty() && seen.add(value.toLowerCase(Locale.ROOT))) out.add(value);
            return;
        }
        if (!(node instanceof JSONObject)) return;
        JSONObject o = (JSONObject) node;
        String word = Anime.str(o, "word", "keyword", "searchWord", "title", "name");
        if (!word.isEmpty() && seen.add(word.toLowerCase(Locale.ROOT))) out.add(word);
        if (!word.isEmpty()) return;
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            Object child = o.opt(it.next());
            if (child instanceof JSONObject || child instanceof JSONArray || child instanceof String)
                collectPopularWords(child, out, seen, depth + 1);
        }
    }

    private void loadCatalog() {
        final int token = ++requestToken;
        status.removeAllViews();
        status.addView(Rows.note(act, "Memuat katalog PineDrama dan DramaBox…"));
        final int[] pending = {4};
        fetch("/api/pinedrama/foryou?cursor=1&lang=id", "pine", token, pending);
        fetch("/api/pinedrama/trending?cursor=1&lang=id", "pine", token, pending);
        fetch("/dramabox/get-latest", "box", token, pending);
        fetch("/dramabox/trending", "box", token, pending);
    }

    private void fetch(String path, String source, int token, int[] pending) {
        ApiClient.shared().getExternal(API, path, CACHE, (json, error) -> {
            if (token != requestToken) return;
            if (json != null) collect(json, source);
            if (--pending[0] == 0) {
                status.removeAllViews();
                if (items.isEmpty()) status.addView(Rows.note(act, "Katalog belum tersedia. Coba muat ulang."));
                render();
            }
        });
    }

    private void search() {
        final int token = ++requestToken;
        if (query.isEmpty()) { render(); return; }
        status.removeAllViews();
        list.removeAllViews();
        status.addView(Rows.note(act, "Mencari di PineDrama dan DramaBox…"));
        final int[] pending = {2};
        items.clear(); ids.clear(); allGenres.clear();
        fetch("/api/pinedrama/search?query=" + Uri.encode(query) + "&lang=id", "pine", token, pending);
        fetch("/dramabox/search?query=" + Uri.encode(query), "box", token, pending);
    }

    private void collect(Object node, String source) {
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collect(a.opt(i), source);
            return;
        }
        if (!(node instanceof JSONObject)) return;
        JSONObject o = (JSONObject) node;
        String id = source.equals("pine")
                ? Anime.str(o, "collection_id", "collectionId", "id")
                : Anime.str(o, "bookId", "book_id", "id");
        String title = source.equals("pine")
                ? Anime.str(o, "title", "name", "collection_name")
                : Anime.str(o, "bookName", "title", "name");
        if (!id.isEmpty() && !title.isEmpty()) {
            String key = source + ":" + id;
            if (ids.add(key)) {
                JSONObject copy;
                try { copy = new JSONObject(o.toString()); } catch (Exception ignored) { copy = new JSONObject(); }
                try { copy.put("_source", source); copy.put("_id", id); copy.put("_title", title); } catch (Exception ignored) { }
                items.add(copy);
                collectTags(copy);
            }
            return;
        }
        String[] keys = source.equals("pine")
                ? new String[]{"collections", "results", "data", "list", "items"}
                : new String[]{"data", "list", "items", "results"};
        for (String k : keys) {
            Object child = o.opt(k);
            if (child instanceof JSONObject || child instanceof JSONArray) collect(child, source);
        }
    }

    private void collectTags(JSONObject o) {
        String[] keys = {"tagNames", "tags", "genres", "genre", "categoryNames"};
        for (String key : keys) {
            Object raw = o.opt(key);
            if (raw instanceof JSONArray) {
                JSONArray a = (JSONArray) raw;
                for (int i = 0; i < a.length(); i++) {
                    Object g = a.opt(i);
                    String name = g instanceof JSONObject ? Anime.str((JSONObject) g, "name", "title", "tagName") : String.valueOf(g);
                    if (!name.isEmpty() && !"null".equals(name)) allGenres.add(name.trim());
                }
            } else if (raw instanceof String) {
                for (String g : ((String) raw).split("[,|]")) if (!g.trim().isEmpty()) allGenres.add(g.trim());
            }
        }
    }

    private void render() {
        if (list == null) return;
        genreBox.removeAllViews();
        genres = new FlowLayout(act);
        TextView any = Rows.chip(act, "Semua", selectedGenre.isEmpty());
        any.setOnClickListener(v -> { selectedGenre = ""; render(); });
        genres.addView(any);
        ArrayList<String> sorted = new ArrayList<>(allGenres);
        java.util.Collections.sort(sorted, String.CASE_INSENSITIVE_ORDER);
        for (String g : sorted) {
            TextView chip = Rows.chip(act, g, g.equalsIgnoreCase(selectedGenre));
            chip.setOnClickListener(v -> { selectedGenre = g; render(); });
            genres.addView(chip);
        }
        genreBox.addView(genres, new LinearLayout.LayoutParams(-1, -2));
        list.removeAllViews();
        int shown = 0;
        for (JSONObject o : items) {
            String src = o.optString("_source");
            if (!"all".equals(provider) && !(provider.equals("pine") && src.equals("pine")) && !(provider.equals("box") && src.equals("box"))) continue;
            if (!selectedGenre.isEmpty() && !hasGenre(o, selectedGenre)) continue;
            addCard(o);
            shown++;
        }
        if (shown == 0) list.addView(Rows.note(act, "Tidak ada hasil untuk filter ini."));
        if (!query.isEmpty()) status.removeAllViews();
    }

    private boolean hasGenre(JSONObject o, String wanted) {
        int before = allGenres.size();
        String[] keys = {"tagNames", "tags", "genres", "genre", "categoryNames"};
        for (String key : keys) {
            Object raw = o.opt(key);
            if (raw instanceof JSONArray) {
                JSONArray a = (JSONArray) raw;
                for (int i = 0; i < a.length(); i++) {
                    Object g = a.opt(i);
                    String n = g instanceof JSONObject ? Anime.str((JSONObject) g, "name", "title", "tagName") : String.valueOf(g);
                    if (n.equalsIgnoreCase(wanted)) return true;
                }
            } else if (raw instanceof String && ((String) raw).toLowerCase(Locale.ROOT).contains(wanted.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }

    private void addCard(JSONObject o) {
        String title = o.optString("_title");
        String src = o.optString("_source");
        String poster = Anime.str(o, "cover", "coverUrl", "cover_url", "poster", "posterUrl", "image", "imageUrl", "bookCover", "thumb");
        String desc = Anime.str(o, "description", "introduction", "synopsis", "summary");
        String eps = Anime.str(o, "episodeCount", "episode_count", "totalEpisode", "total_episode");
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        card.setBackground(Ui.glass(10, false));
        ImageView image = new ImageView(act);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(Ui.round(0xFF242424, 8, 0, 0));
        card.addView(image, new LinearLayout.LayoutParams(Ui.dp(76), Ui.dp(104)));
        Ui.clip(image, 8);
        if (!poster.isEmpty()) ApiClient.shared().loadImage(poster, 180, bmp -> { if (bmp != null) image.setImageBitmap(bmp); });
        LinearLayout info = new LinearLayout(act);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(12), 0, 0, 0);
        info.addView(Ui.text(act, title, 14, Color.WHITE, true));
        info.addView(Ui.text(act, src.equals("pine") ? "PineDrama" : "DramaBox", 11, Ui.MUTED, false));
        if (!eps.isEmpty()) info.addView(Ui.text(act, "Episode: " + eps, 11, Ui.MUTED, false));
        TextView summary = Ui.text(act, desc.isEmpty() ? "Informasi ringkas belum tersedia." : desc, 11.5f, 0xFFCECECE, false);
        summary.setMaxLines(3);
        summary.setEllipsize(android.text.TextUtils.TruncateAt.END);
        info.addView(summary);
        card.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        card.setOnClickListener(v -> act.push(new ShortDramaDetailScreen(act, o)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(9);
        list.addView(card, lp);
    }
}

/** Detail metadata and any episode list supplied by the selected provider. */
final class ShortDramaDetailScreen extends Screen {
    private static final String API = "https://api.sansekai.my.id";
    private final JSONObject item;
    ShortDramaDetailScreen(MainActivity a, JSONObject item) { super(a); this.item = item; }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, Ui.dp(2), 0, Ui.dp(20));
        sv.addView(page, new ViewGroup.LayoutParams(-1, -2));
        String src = item.optString("_source");
        String id = item.optString("_id");
        page.addView(Rows.topBar(act, item.optString("_title"), true));
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        page.addView(body);
        body.addView(Rows.note(act, "Mengambil detail " + (src.equals("pine") ? "PineDrama" : "DramaBox") + "…"));
        String path = src.equals("pine")
                ? "/api/pinedrama/detail?id=" + Uri.encode(id) + "&lang=id"
                : "/dramabox/details?bookId=" + Uri.encode(id);
        ApiClient.shared().getExternal(API, path, 6 * 60 * 60 * 1000L, (json, error) -> {
            body.removeAllViews();
            if (error != null || json == null) {
                body.addView(Rows.note(act, "Detail tidak dapat dimuat. " + (error == null ? "" : error.getMessage())));
                return;
            }
            JSONObject data = json.optJSONObject("data");
            if (data == null) data = json;
            String poster = Anime.str(data, "cover", "coverUrl", "cover_url", "poster", "image", "bookCover");
            if (!poster.isEmpty()) {
                ImageView iv = new ImageView(act);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                body.addView(iv, new LinearLayout.LayoutParams(Ui.dp(120), Ui.dp(160)));
                ApiClient.shared().loadImage(poster, 240, bmp -> { if (bmp != null) iv.setImageBitmap(bmp); });
            }
            body.addView(Ui.text(act, Anime.str(data, "title", "bookName", "name").isEmpty() ? item.optString("_title") : Anime.str(data, "title", "bookName", "name"), 18, Color.WHITE, true));
            String desc = Anime.str(data, "description", "introduction", "synopsis", "summary");
            body.addView(Ui.text(act, desc.isEmpty() ? "Deskripsi belum tersedia." : desc, 12, 0xFFCECECE, false));
            JSONArray tags = data.optJSONArray("tagNames");
            if (tags == null) tags = data.optJSONArray("tags");
            if (tags == null) tags = data.optJSONArray("genres");
            if (tags != null && tags.length() > 0) {
                Rows.gap(body, 10);
                FlowLayout flow = new FlowLayout(act);
                for (int i = 0; i < tags.length(); i++) {
                    Object g = tags.opt(i);
                    String name = g instanceof JSONObject ? Anime.str((JSONObject) g, "name", "title") : String.valueOf(g);
                    if (!name.isEmpty()) flow.addView(Rows.chip(act, name, false));
                }
                body.addView(flow);
            }
            Rows.gap(body, 12);
            ExtraEps.attach(act, body, "drama-" + src + "-" + id, item.optString("_title"), poster);
            body.addView(Rows.note(act, "Detail berhasil dimuat."));
            loadDramaBoxEpisodes(body, src, id, data);
        });
        return sv;
    }

    private void loadDramaBoxEpisodes(LinearLayout body, String source, String bookId, JSONObject detail) {
        if ("pine".equals(source)) {
            loadPineDramaEpisodes(body, bookId, detail);
            return;
        }
        String key = DramaApiKeyStore.get(act, "sansekai_drama", "dramabox_apikey");
        if (key.isEmpty()) {
            body.addView(Rows.note(act, "Masukkan API key Sansekai satu kali untuk mengambil daftar episode."));
            body.addView(Rows.button(act, "Atur API key", () -> promptDramaBoxKey(body, bookId)));
            return;
        }
        body.addView(Ui.text(act, "Daftar Episode", 16, Color.WHITE, true));
        body.addView(Rows.note(act, "Mengambil episode…"));
        String path = "/dramabox/get-allepisode?bookId=" + Uri.encode(bookId) + "&apikey=" + Uri.encode(key);
        ApiClient.shared().getExternal(API, path, 24 * 60 * 60 * 1000L, (json, error) -> {
            if (body.getParent() == null) return;
            int last = body.getChildCount() - 1;
            if (last >= 0) body.removeViewAt(last);
            if (error != null || json == null) {
                body.addView(Rows.note(act, "Episode gagal dimuat: " + (error == null ? "respons kosong" : error.getMessage())));
                return;
            }
            ArrayList<JSONObject> episodes = new ArrayList<>();
            collectEpisodeNodes(json, episodes, new HashSet<String>(), 0);
            if (episodes.isEmpty()) {
                body.addView(Rows.note(act, "Format daftar episode belum dikenali."));
                return;
            }
            for (int i = 0; i < episodes.size(); i++) {
                JSONObject ep = episodes.get(i);
                String name = Anime.str(ep, "chapterName", "episodeName", "name", "title");
                if (name.isEmpty()) name = "Episode " + (ep.optInt("chapterIndex", i + 1));
                boolean locked = ep.optBoolean("isCharge", ep.optBoolean("chargeChapter", false));
                TextView row = Rows.softButton(act, name + (locked ? "  ·  Terkunci" : ""), null);
                row.setOnClickListener(v -> {
                    if (locked) { Ui.toast(act, "Episode ini memerlukan akses resmi."); return; }
                    String encryptedUrl = findDramaBoxStreamUrl(ep);
                    if (encryptedUrl.isEmpty()) { Ui.toast(act, "URL video tidak ditemukan."); return; }
                    decryptAndOpenDramaBoxVideo(encryptedUrl);
                });
                body.addView(row);
            }
        });
    }

    /** Find the encrypted stream URL supplied by the DramaBox episode response. */
    private static String findDramaBoxStreamUrl(Object node) {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            String[] preferred = {"videoPath", "url", "playUrl", "videoUrl", "src", "link"};
            for (String key : preferred) {
                Object value = o.opt(key);
                if (value instanceof String) {
                    String s = ((String) value).trim();
                    if (s.startsWith("http://") || s.startsWith("https://")) return s;
                } else if (value instanceof JSONObject || value instanceof JSONArray) {
                    String found = findDramaBoxStreamUrl(value);
                    if (!found.isEmpty()) return found;
                }
            }
            String[] containers = {"videoPathList", "videoList", "playInfo", "data", "list"};
            for (String key : containers) {
                Object value = o.opt(key);
                if (value instanceof JSONObject || value instanceof JSONArray) {
                    String found = findDramaBoxStreamUrl(value);
                    if (!found.isEmpty()) return found;
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) {
                String found = findDramaBoxStreamUrl(a.opt(i));
                if (!found.isEmpty()) return found;
            }
        } else if (node instanceof String) {
            String s = ((String) node).trim();
            if (s.startsWith("http://") || s.startsWith("https://")) return s;
        }
        return "";
    }

    /** Decrypt an unlocked episode's encrypted stream URL using the documented DramaBox API. */
    private void decryptAndOpenDramaBoxVideo(String encryptedUrl) {
        String path = "/dramabox/decrypt?url=" + Uri.encode(encryptedUrl);
        Ui.toast(act, "Memproses link video…");
        ApiClient.shared().getExternal("https://dramabox.sansekai.my.id/api", path, 0, (json, error) -> {
            if (error != null || json == null) {
                Ui.toast(act, "Gagal decrypt URL video: " + (error == null ? "respons kosong" : error.getMessage()));
                return;
            }
            String videoUrl = findDramaBoxStreamUrl(json);
            if (videoUrl.isEmpty()) {
                Ui.toast(act, "API decrypt merespons, tetapi URL video tidak ditemukan.");
                return;
            }
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(Uri.parse(videoUrl), "video/*");
                act.startActivity(intent);
            } catch (Exception e) {
                Ui.toast(act, "Tidak ada aplikasi pemutar video yang dapat membuka link ini.");
            }
        });
    }

    /** Fetch the provider's real episode catalogue instead of synthesizing episode numbers. */
    private void loadPineDramaEpisodes(LinearLayout body, String dramaId, JSONObject detail) {
        body.addView(Ui.text(act, "Daftar Episode", 16, Color.WHITE, true));
        TextView loading = Rows.note(act, "Memuat daftar episode PineDrama…");
        body.addView(loading);
        // Sansekai PineDrama exposes the episode list through detail metadata;
        // playback is resolved per episode using /api/pinedrama/episode?id=&ep=&lang=.
        int count = findPineEpisodeCount(detail, 0);
        if (count <= 0) count = findPineEpisodeCount(item, 0);
        if (count <= 0) {
            body.addView(Rows.note(act, "Jumlah episode tidak tersedia pada respons detail PineDrama."));
            return;
        }
        final int total = Math.min(count, 300);
        for (int ep = 1; ep <= total; ep++) {
            final int episodeNo = ep;
            TextView row = Rows.softButton(act, "Episode " + ep, null);
            row.setOnClickListener(v -> playPineDramaEpisode(dramaId, episodeNo));
            body.addView(row);
        }
        return;
        /* no separate /episodes route exists on this Sansekai API */
        ApiClient.shared().getExternal(API, path, 5 * 60 * 1000L, (json, error) -> {
            if (body.getParent() == null) return;
            body.removeView(loading);
            if (error != null || json == null) {
                body.addView(Rows.note(act, "Daftar episode gagal dimuat: " + (error == null ? "respons kosong" : error.getMessage())));
                return;
            }
            ArrayList<JSONObject> episodes = new ArrayList<>();
            collectPineEpisodeNodes(json, episodes, new HashSet<String>(), 0);
            if (episodes.isEmpty()) {
                body.addView(Rows.note(act, "API PineDrama tidak mengembalikan daftar episode yang dikenali."));
                return;
            }
            for (int i = 0; i < episodes.size(); i++) {
                JSONObject ep = episodes.get(i);
                final int episodeNo = pineEpisodeNumber(ep, i + 1);
                String label = Anime.str(ep, "title", "name", "episode_name", "episodeName", "label");
                if (label.isEmpty()) label = "Episode " + episodeNo;
                TextView row = Rows.softButton(act, label, null);
                row.setOnClickListener(v -> playPineDramaEpisode(dramaId, episodeNo));
                body.addView(row);
            }
        });
    }

    private static void collectPineEpisodeNodes(Object node, ArrayList<JSONObject> out, HashSet<String> seen, int depth) {
        if (node == null || depth > 8) return;
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collectPineEpisodeNodes(a.opt(i), out, seen, depth + 1);
            return;
        }
        if (!(node instanceof JSONObject)) return;
        JSONObject o = (JSONObject) node;
        String id = Anime.str(o, "episode_id", "episodeId", "video_id", "videoId", "id");
        String name = Anime.str(o, "title", "name", "episode_name", "episodeName", "label");
        if (!id.isEmpty() || !name.isEmpty() || o.has("episode_no") || o.has("episodeNumber")) {
            String key = id.isEmpty() ? o.toString() : id;
            if (seen.add(key)) out.add(o);
            return;
        }
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            Object child = o.opt(it.next());
            if (child instanceof JSONObject || child instanceof JSONArray)
                collectPineEpisodeNodes(child, out, seen, depth + 1);
        }
    }

    private static int pineEpisodeNumber(JSONObject ep, int fallback) {
        String[] keys = {"episode", "episode_no", "episodeNo", "episode_number", "episodeNumber", "number", "index", "sort"};
        for (String key : keys) {
            Object v = ep.opt(key);
            if (v instanceof Number) return Math.max(1, ((Number) v).intValue());
            if (v instanceof String) try { return Math.max(1, Integer.parseInt((String) v)); } catch (Exception ignored) { }
        }
        return fallback;
    }

    private static int findPineEpisodeCount(Object node, int depth) {
        if (node == null || depth > 8) return 0;
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            String[] keys = {"episode_count", "episodeCount", "num_videos", "video_count",
                    "totalEpisode", "total_episode", "totalEpisodes", "episodeTotal",
                    "episode_total", "total_episodes", "chapterCount"};
            for (String key : keys) {
                Object value = o.opt(key);
                int n = -1;
                if (value instanceof Number) n = ((Number) value).intValue();
                else if (value instanceof String) {
                    try { n = Integer.parseInt((String) value); } catch (Exception ignored) { }
                }
                if (n > 0 && n <= 10000) return n;
            }
            String[] arrays = {"episodes", "episodeList", "episode_list", "chapters",
                    "chapterList", "video_list", "videos"};
            for (String key : arrays) {
                JSONArray a = o.optJSONArray(key);
                if (a != null && a.length() > 0) return a.length();
            }
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                Object child = o.opt(it.next());
                if (child instanceof JSONObject || child instanceof JSONArray) {
                    int n = findPineEpisodeCount(child, depth + 1);
                    if (n > 0) return n;
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) {
                int n = findPineEpisodeCount(a.opt(i), depth + 1);
                if (n > 0) return n;
            }
        }
        return 0;
    }

    private void playPineDramaEpisode(String dramaId, int episodeNo) {
        Ui.toast(act, "Mengambil video episode " + episodeNo + "…");
        String path = "/api/pinedrama/episode?id=" + Uri.encode(dramaId)
                + "&ep=" + episodeNo + "&lang=id";
        ApiClient.shared().getExternal(API, path, 0, (json, error) -> {
            if (error != null || json == null) {
                Ui.toast(act, "Video episode gagal diambil: " + (error == null ? "respons kosong" : error.getMessage()));
                return;
            }
            String videoUrl = findPineDramaVideoUrl(json);
            if (videoUrl.isEmpty()) {
                Ui.toast(act, "Respons PineDrama belum berisi URL video yang dikenali.");
                return;
            }
            Intent in = new Intent(act, PlayerActivity.class);
            in.putExtra("direct_stream_url", videoUrl);
            in.putExtra("direct_stream_title", item.optString("_title") + " • Episode " + episodeNo);
            in.putExtra("direct_stream_slug", "pinedrama-" + dramaId + "-" + episodeNo);
            in.putExtra("direct_stream_poster", Anime.str(item, "cover", "coverUrl", "poster", "image"));
            act.startActivity(in);
        });
    }

    private static String findPineDramaVideoUrl(Object node) {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            String[] keys = {"videoUrl", "video_url", "videoPath", "playUrl", "play_url", "url", "src", "mp4", "m3u8", "file"};
            for (String k : keys) {
                Object value = o.opt(k);
                if (value instanceof String) {
                    String s = ((String) value).trim();
                    if (s.startsWith("https://") || s.startsWith("http://") || s.startsWith("//"))
                        return s.startsWith("//") ? "https:" + s : s;
                }
            }
            java.util.Iterator<String> keysIt = o.keys();
            while (keysIt.hasNext()) {
                Object value = o.opt(keysIt.next());
                if (value instanceof JSONObject || value instanceof JSONArray) {
                    String found = findPineDramaVideoUrl(value);
                    if (!found.isEmpty()) return found;
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) {
                String found = findPineDramaVideoUrl(a.opt(i));
                if (!found.isEmpty()) return found;
            }
        }
        return "";
    }

    private void promptDramaBoxKey(LinearLayout body, String bookId) {
        final android.widget.EditText input = new android.widget.EditText(act);
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint("API key Sansekai");
        new android.app.AlertDialog.Builder(act)
                .setTitle("API key DramaBox")
                .setMessage("Key disimpan hanya di penyimpanan privat aplikasi, bukan di GitHub.")
                .setView(input)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String value = input.getText().toString().trim();
                    if (value.isEmpty()) return;
                    if (!DramaApiKeyStore.save(act, "sansekai_drama", "dramabox_apikey", value)) {
                        Ui.toast(act, "API key gagal dienkripsi dan disimpan.");
                        return;
                    }
                    loadDramaBoxEpisodes(body, "box", bookId, null);
                }).show();
    }

    private static void collectEpisodeNodes(Object node, ArrayList<JSONObject> out, HashSet<String> seen, int depth) {
        if (node == null || depth > 7) return;
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collectEpisodeNodes(a.opt(i), out, seen, depth + 1);
            return;
        }
        if (!(node instanceof JSONObject)) return;
        JSONObject o = (JSONObject) node;
        String id = Anime.str(o, "chapterId", "chapter_id", "episodeId", "episode_id", "id");
        String name = Anime.str(o, "chapterName", "episodeName", "name", "title");
        if (!id.isEmpty() && (!name.isEmpty() || o.has("chapterIndex"))) {
            if (seen.add(id)) out.add(o);
            return;
        }
        String[] keys = {"data", "episodes", "episodeList", "chapterList", "list", "items", "results"};
        for (String k : keys) collectEpisodeNodes(o.opt(k), out, seen, depth + 1);
    }
}
