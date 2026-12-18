package com.anibu.app;

import android.content.Intent;
import android.graphics.Color;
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
import java.util.Iterator;

/** DramaBox discovery using the documented public catalog endpoints. No VIP unlocking or stream decryption. */
final class DramaBoxScreen extends Screen {
    private static final String API = "https://dramabox.sansekai.my.id/api";
    private LinearLayout list, status;
    private String query = "";
    private int requestToken;
    private final Handler timeoutHandler = new Handler(Looper.getMainLooper());

    DramaBoxScreen(MainActivity a) { super(a); }

    @Override View create() {
        ScrollView scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, Ui.dp(2), 0, Ui.dp(24));
        scroll.addView(page, new ViewGroup.LayoutParams(-1, -2));
        page.addView(Rows.topBar(act, "DramaBox", true));
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        page.addView(body);
        body.addView(Ui.text(act, "Drama pendek • katalog publik", 13, Ui.MUTED, false));
        Rows.gap(body, 10);
        body.addView(Rows.searchBar(act, "Cari judul drama…", value -> {
            query = value == null ? "" : value.trim();
            load();
        }));
        Rows.gap(body, 12);
        status = new LinearLayout(act);
        status.setOrientation(LinearLayout.VERTICAL);
        body.addView(status);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);
        load();
        return scroll;
    }

    private void load() {
        final int token = ++requestToken;
        status.removeAllViews();
        list.removeAllViews();
        status.addView(Rows.note(act, "Memuat katalog DramaBox…"));
        String path = query.isEmpty() ? "/dramabox/latest" : "/dramabox/search?query=" + android.net.Uri.encode(query);
        final boolean[] finished = {false};
        Runnable timeout = () -> {
            if (token != requestToken || finished[0]) return;
            finished[0] = true;
            status.removeAllViews();
            status.addView(Rows.note(act, "Server DramaBox terlalu lama merespons. Periksa koneksi lalu coba lagi."));
            status.addView(Rows.button(act, "Coba lagi", this::load));
        };
        timeoutHandler.postDelayed(timeout, 15000);
        ApiClient.shared().getExternal(API, path, 5 * 60 * 1000L, (json, error) -> {
            if (token != requestToken || finished[0]) return;
            finished[0] = true;
            timeoutHandler.removeCallbacks(timeout);
            status.removeAllViews();
            if (error != null || json == null) {
                status.addView(Rows.note(act, "Katalog tidak dapat dimuat. " + (error == null ? "" : error.getMessage())));
                status.addView(Rows.button(act, "Coba lagi", this::load));
                return;
            }
            ArrayList<JSONObject> entries = new ArrayList<>();
            collect(json, entries, new HashSet<String>(), 0);
            if (entries.isEmpty()) {
                status.addView(Rows.note(act, "Belum ada hasil. Coba kata kunci lain."));
                return;
            }
            for (JSONObject item : entries) list.addView(card(item));
        });
    }

    private void collect(Object node, ArrayList<JSONObject> out, HashSet<String> seen, int depth) {
        if (node == null || depth > 7) return;
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collect(a.opt(i), out, seen, depth + 1);
        } else if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            String id = Anime.str(o, "bookId", "book_id", "id");
            String title = Anime.str(o, "bookName", "title", "name");
            if (!id.isEmpty() && !title.isEmpty()) {
                if (seen.add(id)) out.add(o);
                return;
            }
            Iterator<String> it = o.keys();
            while (it.hasNext()) collect(o.opt(it.next()), out, seen, depth + 1);
        }
    }

    private View card(JSONObject item) {
        LinearLayout row = new LinearLayout(act);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(7), 0, Ui.dp(7));
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF252525, 12, 0, 0));
        row.addView(poster, new LinearLayout.LayoutParams(Ui.dp(82), Ui.dp(112)));
        String title = Anime.str(item, "bookName", "title", "name");
        String image = Anime.str(item, "cover", "coverWap", "coverUrl", "poster", "image", "imageUrl");
        if (!image.isEmpty()) Ui.poster(poster, new Anime(title, image, "drama", "", ""), Ui.dp(120));
        LinearLayout text = new LinearLayout(act);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(Ui.dp(12), 0, 0, 0);
        text.addView(Ui.text(act, title, 14, Color.WHITE, true));
        String desc = Anime.str(item, " introduction", "description", "intro", "chapterCount");
        if (!desc.isEmpty()) text.addView(Ui.text(act, desc, 11, Ui.MUTED, false));
        text.addView(Ui.text(act, "Ketuk untuk melihat detail", 11, Ui.MUTED, false));
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        row.setOnClickListener(v -> showDetail(item));
        return row;
    }

    private void showDetail(JSONObject item) {
        String id = Anime.str(item, "bookId", "book_id", "id");
        String title = Anime.str(item, "bookName", "title", "name");
        status.removeAllViews();
        status.addView(Rows.note(act, "Memuat detail " + title + "…"));
        ApiClient.shared().getExternal(API, "/dramabox/detail?bookId=" + android.net.Uri.encode(id),
                10 * 60 * 1000L, (json, error) -> {
                    status.removeAllViews();
                    if (error != null || json == null) {
                        status.addView(Rows.note(act, "Detail belum tersedia."));
                        return;
                    }
                    JSONObject detail = json.optJSONObject("data");
                    if (detail == null) detail = json;
                    status.addView(Ui.text(act, title, 18, Color.WHITE, true));
                    Rows.gap(status, 6);
                    String intro = Anime.str(detail, "introduction", "description", "intro", "synopsis");
                    status.addView(Ui.text(act, intro.isEmpty() ? "Sinopsis belum tersedia." : intro, 12, Ui.MUTED, false));
                    Rows.gap(status, 8);
                    status.addView(Rows.button(act, "Lihat daftar episode", () -> loadEpisodes(id, title)));
                });
    }

    private void loadEpisodes(String id, String title) {
        status.removeAllViews();
        status.addView(Rows.note(act, "Mengambil daftar episode. Proses dapat memerlukan waktu…"));
        ApiClient.shared().getExternal(API, "/dramabox/allepisode?bookId=" + android.net.Uri.encode(id),
                2 * 60 * 1000L, (json, error) -> {
                    status.removeAllViews();
                    if (error != null || json == null) {
                        status.addView(Rows.note(act, "Daftar episode tidak tersedia saat ini."));
                        return;
                    }
                    ArrayList<JSONObject> eps = new ArrayList<>();
                    collectEpisodes(json, eps, 0);
                    if (eps.isEmpty()) {
                        status.addView(Rows.note(act, "Belum ada episode yang dapat ditampilkan."));
                        return;
                    }
                    status.addView(Ui.text(act, "Episode " + title, 16, Color.WHITE, true));
                    for (JSONObject ep : eps) {
                        String name = Anime.str(ep, "chapterName", "episodeName", "title");
                        if (name.isEmpty()) name = "Episode " + (eps.indexOf(ep) + 1);
                        boolean charged = ep.optBoolean("chargeChapter") || ep.optInt("isCharge") == 1;
                        status.addView(Rows.note(act, name + (charged ? " • berbayar di layanan sumber" : " • detail tersedia")));
                    }
                    status.addView(Rows.note(act, "Pemutaran hanya dapat ditambahkan untuk tautan publik yang diizinkan penyedia. Aplikasi tidak membuka episode VIP atau mendekripsi tautan terlindungi."));
                });
    }

    private void collectEpisodes(Object node, ArrayList<JSONObject> out, int depth) {
        if (node == null || depth > 8) return;
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collectEpisodes(a.opt(i), out, depth + 1);
        } else if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            if (o.has("chapterId") || o.has("chapterIndex") || o.has("chapterName")) { out.add(o); return; }
            Iterator<String> it = o.keys();
            while (it.hasNext()) collectEpisodes(o.opt(it.next()), out, depth + 1);
        }
    }
}
