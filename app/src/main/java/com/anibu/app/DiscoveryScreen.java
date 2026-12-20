package com.anibu.app;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Public metadata discovery for donghua, comics and Chinese drama.
 * This screen links to the metadata provider's title page; it does not host or stream media.
 */
final class DiscoveryScreen extends Screen {
    private final String kind;
    private String query = "";
    private LinearLayout status, results;
    private int requestId;

    DiscoveryScreen(MainActivity a, String kind) {
        super(a);
        this.kind = kind;
    }

    private String title() {
        if ("donghua".equals(kind)) return "Donghua";
        if ("komik".equals(kind)) return "Komik";
        return "Dracin";
    }

    @Override View create() {
        ScrollView scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(act);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, Ui.dp(2), 0, Ui.dp(24));
        scroll.addView(page, new ViewGroup.LayoutParams(-1, -2));
        page.addView(Rows.topBar(act, title(), true));
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        page.addView(body);
        body.addView(Ui.text(act, description(), 13, Ui.MUTED, false));
        Rows.gap(body, 12);
        body.addView(Rows.searchBar(act, placeholder(), s -> {
            query = s == null ? "" : s.trim();
            search();
        }));
        Rows.gap(body, 12);
        status = new LinearLayout(act);
        status.setOrientation(LinearLayout.VERTICAL);
        body.addView(status);
        results = new LinearLayout(act);
        results.setOrientation(LinearLayout.VERTICAL);
        body.addView(results);
        query = defaultQuery();
        search();
        return scroll;
    }

    private String description() {
        if ("donghua".equals(kind)) return "Jelajahi katalog animasi Tiongkok berdasarkan metadata publik.";
        if ("komik".equals(kind)) return "Cari manga, manhwa, dan manhua dari katalog publik.";
        return "Temukan informasi serial drama, termasuk drama dari Tiongkok.";
    }

    private String placeholder() {
        if ("donghua".equals(kind)) return "Cari judul donghua…";
        if ("komik".equals(kind)) return "Cari manga / manhwa / manhua…";
        return "Cari judul drama China…";
    }

    private String defaultQuery() {
        if ("donghua".equals(kind)) return "Chinese animation";
        if ("komik".equals(kind)) return "popular";
        return "Chinese drama";
    }

    private void search() {
        final int id = ++requestId;
        status.removeAllViews();
        results.removeAllViews();
        status.addView(Rows.note(act, "Mencari " + title() + "…"));
        if ("dracin".equals(kind)) {
            String q = query.isEmpty() ? "Chinese drama" : query;
            ApiClient.shared().getExternal("https://api.tvmaze.com", "/search/shows?q=" + Uri.encode(q), 2 * 60 * 1000L,
                    (json, error) -> {
                        if (id != requestId) return;
                        status.removeAllViews();
                        if (error != null || json == null) { failed(error); return; }
                        JSONArray arr = json.optJSONArray("data");
                        if (arr == null || arr.length() == 0) { empty(); return; }
                        int count = 0;
                        for (int i = 0; i < arr.length() && count < 24; i++) {
                            JSONObject item = arr.optJSONObject(i);
                            JSONObject show = item == null ? null : item.optJSONObject("show");
                            if (show == null) continue;
                            String country = show.optJSONObject("network") == null ? "" :
                                    show.optJSONObject("network").optJSONObject("country") == null ? "" :
                                    show.optJSONObject("network").optJSONObject("country").optString("name", "");
                            String lang = show.optString("language", "");
                            if (!country.toLowerCase().contains("china") && !lang.toLowerCase().contains("chinese")
                                    && !q.toLowerCase().contains("chinese")) continue;
                            addCard(show.optString("name"), image(show), strip(show.optString("summary")),
                                    show.optString("url"), country.isEmpty() ? lang : country);
                            count++;
                        }
                        if (count == 0) empty();
                    });
        } else {
            String resource = "donghua".equals(kind) ? "anime" : "manga";
            String q = query.isEmpty() ? defaultQuery() : query;
            String path = "/api/edge/" + resource + (("komik".equals(kind) && "popular".equals(q)) ? "" : "?filter[text]=" + Uri.encode(q)) + (("komik".equals(kind) && "popular".equals(q)) ? "?page[limit]=20&sort=-userCount" : "&page[limit]=20&sort=-userCount");
            ApiClient.shared().getExternal("https://kitsu.io", path, 3 * 60 * 1000L, (json, error) -> {
                if (id != requestId) return;
                status.removeAllViews();
                if (error != null || json == null) { failed(error); return; }
                JSONArray arr = json.optJSONArray("data");
                if (arr == null || arr.length() == 0) { empty(); return; }
                int count = 0;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject item = arr.optJSONObject(i);
                    JSONObject a = item == null ? null : item.optJSONObject("attributes");
                    if (a == null) continue;
                    String name = a.optString("canonicalTitle");
                    if (name.isEmpty()) {
                        JSONObject titles = a.optJSONObject("titles");
                        if (titles != null) name = titles.optString("en", titles.optString("en_jp", titles.optString("ja_jp")));
                    }
                    JSONObject poster = a.optJSONObject("posterImage");
                    String image = poster == null ? "" : poster.optString("medium", poster.optString("small"));
                    String slug = a.optString("slug");
                    String link = "api.sansekai.my.id" + resource + "/" + slug;
                    String synopsis = a.optString("synopsis");
                    addCard(name, image, synopsis, link, "sansekai");
                    count++;
                }
                if (count == 0) empty();
            });
        }
    }

    private String image(JSONObject show) {
        JSONObject img = show.optJSONObject("image");
        return img == null ? "" : img.optString("medium", img.optString("original"));
    }

    private String strip(String html) {
        return html == null ? "" : html.replaceAll("<[^>]*>", " ").replace("&amp;", "&")
                .replace("&quot;", "\"").replace("&#39;", "'").trim();
    }

    private void failed(Exception e) {
        status.addView(Rows.note(act, "Katalog tidak dapat dimuat." + (e == null ? "" : "\n" + e.getMessage())));
        status.addView(Rows.button(act, "Coba lagi", this::search));
    }

    private void empty() {
        status.addView(Rows.note(act, "Belum ada hasil. Coba kata kunci lain."));
    }

    private void addCard(String name, String posterUrl, String synopsis, String link, String source) {
        if (name == null || name.trim().isEmpty()) return;
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        card.setBackground(Ui.glass(10, false));
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF242424, 8, 0, 0));
        card.addView(poster, new LinearLayout.LayoutParams(Ui.dp(76), Ui.dp(104)));
        Ui.clip(poster, 8);
        if (!posterUrl.isEmpty()) ApiClient.shared().loadImage(posterUrl, 180, bmp -> {
            if (bmp != null) poster.setImageBitmap(bmp);
        });
        LinearLayout text = new LinearLayout(act);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(Ui.dp(12), 0, 0, 0);
        text.addView(Ui.text(act, name, 14, Color.WHITE, true));
        TextView meta = Ui.text(act, source, 11, Ui.MUTED, false);
        meta.setPadding(0, Ui.dp(3), 0, Ui.dp(4));
        text.addView(meta);
        TextView desc = Ui.text(act, synopsis.isEmpty() ? "Informasi ringkas belum tersedia." : synopsis, 11.5f, 0xFFCECECE, false);
        desc.setMaxLines(3);
        desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(desc);
        card.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        card.setOnClickListener(v -> {
            if (link == null || link.isEmpty()) return;
            try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); }
            catch (Exception ignored) { Ui.toast(act, "Tidak dapat membuka halaman sumber."); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(9);
        results.addView(card, lp);
    }
}
