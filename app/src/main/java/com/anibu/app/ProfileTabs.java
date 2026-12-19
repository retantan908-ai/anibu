package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Icon tab bar for a profile: comments, watched, saved, clan, rank. The selected tab also shows its name. */
final class ProfileTabs {
    private ProfileTabs() {}

    private static final String[] KEYS = {"comments", "watched", "saved", "favs", "clan", "rank"};
    private static final String[] ICONS = {"💬", "▶", "🔖", "❤", "🛡", "⭐"};
    private static final String[] LABELS = {"Komentar", "Ditonton", "Disimpan", "Favorit", "Clan", "Pangkat"};

    static View make(final MainActivity act, final long numId) {
        final LinearLayout wrap = new LinearLayout(act);
        wrap.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout bar = new LinearLayout(act);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
        bar.setBackground(Ui.glass(10, false));
        final LinearLayout content = new LinearLayout(act);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, Ui.dp(10), 0, 0);
        wrap.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        wrap.addView(content, new LinearLayout.LayoutParams(-1, -2));
        select(act, numId, 0, bar, content);
        return wrap;
    }

    private static void select(final MainActivity act, final long numId, final int sel, final LinearLayout bar, final LinearLayout content) {
        bar.removeAllViews();
        for (int i = 0; i < KEYS.length; i++) {
            final int idx = i;
            boolean on = i == sel;
            TextView t = Ui.text(act, on ? ICONS[i] + " " + LABELS[i] : ICONS[i], on ? 13 : 18, on ? Color.BLACK : Color.WHITE, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(on ? 12 : 10), Ui.dp(8), Ui.dp(on ? 12 : 10), Ui.dp(8));
            t.setBackground(on ? Ui.round(Color.WHITE, 8, 0, 0) : null);
            t.setOnClickListener(v -> select(act, numId, idx, bar, content));
            bar.addView(t, new LinearLayout.LayoutParams(on ? -2 : 0, -2, on ? 0 : 1));
            if (on) ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 0;
        }
        content.removeAllViews();
        content.addView(Rows.note(act, "Memuat…"));
        Net.get("/users/" + numId + "/tab/" + KEYS[sel], (res, err) -> {
            content.removeAllViews();
            if (err != null || res == null) { content.addView(Rows.note(act, err == null ? "Gagal memuat." : err)); return; }
            if (res.optBoolean("hidden")) { content.addView(Rows.note(act, "🔒 " + LABELS[sel] + " disembunyikan pemilik profil.")); return; }
            fill(act, KEYS[sel], res, content);
        });
    }

    private static void fill(final MainActivity act, String key, JSONObject res, LinearLayout out) {
        if ("clan".equals(key)) {
            JSONObject c = res.optJSONObject("clan");
            if (c == null) { out.addView(Rows.note(act, "Belum bergabung ke clan.")); return; }
            final String tag = c.optString("tag");
            out.addView(card(act, "[" + tag + "] " + c.optString("name"), "Level " + c.optInt("level") + " · " + c.optInt("members") + " anggota", () -> act.push(new ClanDetailScreen(act, tag))));
            return;
        }
        if ("rank".equals(key)) {
            JSONObject r = res.optJSONObject("rank");
            if (r == null) return;
            String name = !r.optString("role").isEmpty() ? r.optString("role").toUpperCase() : r.optString("rankName").isEmpty() ? "Belum berpangkat" : r.optString("rankName");
            out.addView(card(act, name, "Level " + r.optLong("level") + " · " + r.optLong("exp") + " EXP", () -> act.push(new RankScreen(act))));
            return;
        }
        if ("favs".equals(key)) {
            JSONArray ch = res.optJSONArray("chars");
            if (ch != null && ch.length() > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < ch.length(); i++) sb.append(i > 0 ? ", " : "").append(ch.optString(i));
                out.addView(card(act, "Karakter favorit", sb.toString(), null));
            }
        }
        JSONArray items = res.optJSONArray("items");
        if (items == null || items.length() == 0) {
            if ("favs".equals(key) && res.optJSONArray("chars") != null && res.optJSONArray("chars").length() > 0) return; out.addView(Rows.note(act, "Belum ada.")); return; }
        for (int i = 0; i < items.length(); i++) {
            final JSONObject o = items.optJSONObject(i);
            if ("comments".equals(key)) {
                JSONObject an = o.optJSONObject("anime");
                if (an == null) { out.addView(card(act, o.optString("text"), o.optString("ep").replace('_', ' ') + " · " + Ui.ago(o.optLong("time")), null)); continue; }
                final Anime target = new Anime(an.optString("title"), an.optString("poster"), an.optString("slug"), "", "");
                LinearLayout rowv = new LinearLayout(act);
                rowv.setGravity(Gravity.CENTER_VERTICAL);
                rowv.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(12), Ui.dp(10));
                rowv.setBackground(Ui.glass(6, false));
                android.widget.ImageView img = new android.widget.ImageView(act);
                img.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                img.setBackgroundColor(0xFF222222);
                Ui.clip(img, 8);
                rowv.addView(img, new LinearLayout.LayoutParams(Ui.dp(52), Ui.dp(72)));
                Ui.poster(img, target, Ui.dp(100));
                LinearLayout tx = new LinearLayout(act);
                tx.setOrientation(LinearLayout.VERTICAL);
                tx.setPadding(Ui.dp(12), 0, 0, 0);
                TextView nm = Ui.text(act, target.title, 14, Color.WHITE, true);
                nm.setMaxLines(1);
                nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tx.addView(nm);
                tx.addView(Ui.text(act, o.optString("text"), 13, 0xFFDDDDDD, false));
                tx.addView(Ui.text(act, o.optString("ep").replace('_', ' ') + " · " + Ui.ago(o.optLong("time")), 11, Ui.MUTED, false));
                rowv.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
                rowv.setOnClickListener(v -> act.push(new DetailScreen(act, target)));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = Ui.dp(10);
                out.addView(rowv, rlp);
            } else {
                final String slug = o.optString("slug"), title = o.optString("title"), poster = o.optString("poster");
                String sub = "watched".equals(key) && !o.optString("episode").isEmpty() ? "Terakhir: " + o.optString("episode") : "";
                if ("favs".equals(key) && !o.optString("note").isEmpty()) sub = "Catatan: " + o.optString("note");
                out.addView(card(act, title.isEmpty() ? slug : title, sub, () -> act.push(new DetailScreen(act, new Anime(title, poster, slug, "", "")))));
            }
        }
    }

    private static View card(MainActivity act, String title, String sub, final Runnable click) {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
        c.setBackground(Ui.glass(6, false));
        c.addView(Ui.text(act, title, 14, Color.WHITE, true));
        if (!sub.isEmpty()) c.addView(Ui.text(act, sub, 11.5f, Ui.MUTED, false));
        if (click != null) c.setOnClickListener(v -> click.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(10);
        c.setLayoutParams(lp);
        return c;
    }
}
