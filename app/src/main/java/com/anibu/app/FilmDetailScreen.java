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

/** One film: poster, facts, plot and the streaming services where it can be watched (opened in the browser or the service's app). */
final class FilmDetailScreen extends Screen {
    private final String id;
    private final String title;

    FilmDetailScreen(MainActivity a, String id, String title) { super(a); this.id = id; this.title = title; }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(20));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, title, true));
        final LinearLayout b = new LinearLayout(act);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(b);
        b.addView(Rows.note(act, "Memuat detail film…"));
        Net.get("/films/" + id, (res, err) -> {
            b.removeAllViews();
            JSONObject f = res == null ? null : res.optJSONObject("film");
            if (f == null) { b.addView(Rows.note(act, err == null ? "Detail gagal dimuat." : err)); return; }
            render(b, f);
        });
        return sv;
    }

    private static String typeLabel(String t) {
        switch (t) {
            case "sub": return "Langganan";
            case "free": return "Gratis";
            case "rent": return "Sewa";
            case "buy": return "Beli";
            case "tv_everywhere": return "TV";
            default: return t;
        }
    }

    private void render(LinearLayout b, JSONObject f) {
        LinearLayout head = new LinearLayout(act);
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.round(0xFF252525, 14, 0, 0));
        head.addView(poster, new LinearLayout.LayoutParams(Ui.dp(112), Ui.dp(158)));
        Ui.clip(poster, 14);
        Ui.poster(poster, new Anime(title, f.optString("poster"), "film-" + id, "", ""), Ui.dp(180));
        LinearLayout info = new LinearLayout(act);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(14), 0, 0, 0);
        info.addView(Ui.text(act, f.optString("title", title), 19, Color.WHITE, true));
        String[] facts = {f.optInt("year") > 0 ? "Tahun: " + f.optInt("year") : "", f.optInt("runtime") > 0 ? "Durasi: " + f.optInt("runtime") + " menit" : "",
                f.optDouble("rating") > 0 ? "Skor: " + f.optDouble("rating") : "", f.optString("age").isEmpty() ? "" : "Rating usia: " + f.optString("age")};
        for (String s : facts) {
            if (s.isEmpty()) continue;
            TextView r = Ui.text(act, s, 12, Ui.MUTED, false);
            r.setPadding(0, Ui.dp(4), 0, 0);
            info.addView(r);
        }
        head.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        b.addView(head);
        Rows.gap(b, 14);
        JSONArray g = f.optJSONArray("genres");
        if (g != null && g.length() > 0) {
            FlowLayout flow = new FlowLayout(act);
            for (int i = 0; i < g.length(); i++) flow.addView(Rows.chip(act, g.optString(i), false));
            b.addView(flow, new LinearLayout.LayoutParams(-1, -2));
            Rows.gap(b, 14);
        }
        b.addView(Ui.text(act, "Sinopsis", 17, Color.WHITE, true));
        Rows.gap(b, 6);
        TextView syn = Ui.text(act, f.optString("plot").isEmpty() ? "Sinopsis belum tersedia." : f.optString("plot"), 13, 0xFFCECECE, false);
        syn.setLineSpacing(Ui.dp(3), 1f);
        b.addView(syn);
        Rows.gap(b, 18);
        JSONArray ac = f.optJSONArray("actors");
        if (ac != null && ac.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < ac.length(); i++) sb.append(i > 0 ? ", " : "").append(ac.optString(i));
            TextView at = Ui.text(act, "Pemeran: " + sb, 12.5f, Ui.MUTED, false);
            b.addView(at);
            Rows.gap(b, 12);
        }
        final String ft = f.optString("title", title);
        if (f.optBoolean("hasTrailer")) {
            b.addView(Rows.button(act, "▶  Putar trailer", () -> {
                Intent i = new Intent(act, PlayerActivity.class);
                i.putExtra("slugs", new String[]{"fm-" + id});
                i.putExtra("titles", new String[]{"Trailer: " + ft});
                i.putExtra("index", 0);
                act.startActivity(i);
            }));
        } else {
            b.addView(Rows.note(act, "Trailer film ini belum tersedia."));
        }
        Rows.gap(b, 6);
        b.addView(Rows.softButton(act, "Cari tempat nonton (JustWatch)", () -> {
            try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.justwatch.com/id/pencarian?q=" + Uri.encode(ft)))); }
            catch (Exception e) { Ui.toast(act, "Tidak bisa membuka link."); }
        }));
        Rows.gap(b, 6);
        b.addView(Ui.text(act, "Film lengkap diputar di layanan resminya, bukan di dalam NexaStream.", 11.5f, Ui.MUTED, false));
    }
}
