package com.anibu.app;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Notifications = announcements posted by admins. The bell badge counts the unseen ones. */
final class AnnouncementsScreen extends Screen {
    interface CountCallback { void onCount(int n); }

    AnnouncementsScreen(MainActivity a) { super(a); }

    private static long seen(Context c) {
        return c.getSharedPreferences("anibu", Context.MODE_PRIVATE).getLong("annSeen", 0);
    }

    static void countUnread(final Context c, final CountCallback cb) {
        if (!Session.loggedIn()) return;
        final int[] box = {0, 0};
        Net.get("/announcements", (res, err) -> {
            if (err != null || res == null) return;
            JSONArray a = res.optJSONArray("items");
            long s = seen(c);
            int n = 0;
            if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optLong("time") > s) n++;
            box[0] = n; cb.onCount(box[0] + box[1]);
        });
        Net.get("/notifs", (res, err) -> {
            if (err != null || res == null) return;
            box[1] = res.optInt("unread"); cb.onCount(box[0] + box[1]);
        });
    }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Notifikasi", true));
        final LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(list);
        if (!Session.available) {
            list.addView(Rows.note(act, "Server belum diatur."));
            return sv;
        }
        Net.get("/notifs", (res, err) -> {
            if (res == null) return;
            JSONArray its = res.optJSONArray("items");
            if (its == null || its.length() == 0) return;
            SimpleDateFormat f0 = new SimpleDateFormat("d MMM, HH.mm", new Locale("id", "ID"));
            LinearLayout mine = new LinearLayout(act);
            mine.setOrientation(LinearLayout.VERTICAL);
            android.widget.TextView h0 = Ui.text(act, "UNTUKMU", 13, Color.WHITE, true);
            h0.setPadding(0, 0, 0, Ui.dp(6));
            mine.addView(h0);
            for (int i = 0; i < its.length(); i++) {
                JSONObject d = its.optJSONObject(i);
                boolean fresh = !d.optBoolean("read");
                String k = d.optString("kind");
                String em = "pin".equals(k) ? "📌" : "gift".equals(k) ? "🎁" : "anime".equals(k) ? "🎬" : "💥";
                View cc = comicCard(em + "  " + d.optString("title"), d.optString("body"), f0.format(new Date(d.optLong("time"))), fresh);
                final JSONObject nd = d.optJSONObject("data");
                if (nd != null && !nd.optString("slug").isEmpty()) {
                    cc.setOnClickListener(v -> act.openDetail(new com.anibu.app.Anime(nd.optString("title"), nd.optString("poster"), nd.optString("slug"), "", "")));
                }
                mine.addView(cc);
            }
            list.addView(mine, 0);
            Net.post("/notifs/read", null, (r2, e2) -> { });
        });
        list.addView(Rows.note(act, "Memuat pengumuman…"));
        Net.get("/announcements", (res, err) -> {
                    list.removeAllViews();
                    if (err != null || res == null) {
                        list.addView(Rows.note(act, "Pengumuman gagal dimuat."));
                        return;
                    }
                    JSONArray items = res.optJSONArray("items");
                    long s = seen(act);
                    if (items == null || items.length() == 0) list.addView(Rows.note(act, "Belum ada pengumuman."));
                    long latest = 0;
                    SimpleDateFormat f = new SimpleDateFormat("d MMM yyyy, HH.mm", new Locale("id", "ID"));
                    for (int i = 0; items != null && i < items.length(); i++) {
                        JSONObject d = items.optJSONObject(i);
                        long t = d.optLong("time");
                        latest = Math.max(latest, t);
                        View card = comicCard("📣  " + d.optString("title", "Pengumuman"), d.optString("body"), f.format(new Date(t)), t > s);
                        list.addView(card);
                    }
                    if (latest > 0) act.getSharedPreferences("anibu", Context.MODE_PRIVATE)
                            .edit().putLong("annSeen", latest).apply();
        });
        return sv;
    }

    private View comicCard(String title, String body, String when, boolean fresh) {
        FrameLayout wrap = new FrameLayout(act);
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(12));
        card.setBackground(Ui.glass(6, false));
        android.widget.TextView t = Ui.text(act, title, 15, Color.WHITE, true);
        t.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.NORMAL));
        card.addView(t);
        if (!body.isEmpty()) {
            android.widget.TextView b = Ui.text(act, body, 13, 0xFFE0E0E0, false);
            b.setPadding(0, Ui.dp(5), 0, 0);
            card.addView(b);
        }
        android.widget.TextView w = Ui.text(act, when, 10.5f, Ui.MUTED, false);
        w.setPadding(0, Ui.dp(6), 0, 0);
        card.addView(w);
        wrap.addView(card, new FrameLayout.LayoutParams(-1, -2));
        if (fresh) {
            android.widget.TextView tag = Ui.text(act, "BARU!", 11, Color.BLACK, true);
            tag.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.NORMAL));
            tag.setPadding(Ui.dp(8), Ui.dp(2), Ui.dp(8), Ui.dp(2));
            tag.setBackground(Ui.round(Color.WHITE, 4, 2, Color.BLACK));
            tag.setRotation(6);
            FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.TOP);
            tp.setMargins(0, Ui.dp(-6), Ui.dp(8), 0);
            wrap.addView(tag, tp);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(12);
        wrap.setLayoutParams(lp);
        return wrap;
    }
}
