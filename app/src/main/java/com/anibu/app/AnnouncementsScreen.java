package com.anibu.app;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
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
        Net.get("/announcements", (res, err) -> {
            if (err != null || res == null) return;
            JSONArray a = res.optJSONArray("items");
            long s = seen(c);
            int n = 0;
            if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optLong("time") > s) n++;
            cb.onCount(n);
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
                        LinearLayout card = new LinearLayout(act);
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
                        card.setBackground(Ui.round(t > s ? 0xDD2B2B2B : 0xCC1D1D1D, 16, 1, t > s ? 0x88868686 : 0x553B3B3B));
                        String title = d.optString("title", "Pengumuman");
                        card.addView(Ui.text(act, title, 14.5f, Color.WHITE, true));
                        android.widget.TextView body = Ui.text(act, d.optString("body"),
                                13, 0xFFCECECE, false);
                        body.setPadding(0, Ui.dp(5), 0, 0);
                        card.addView(body);
                        android.widget.TextView when = Ui.text(act, f.format(new Date(t)), 10.5f, Ui.MUTED, false);
                        when.setPadding(0, Ui.dp(6), 0, 0);
                        card.addView(when);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                        lp.bottomMargin = Ui.dp(8);
                        list.addView(card, lp);
                    }
                    if (latest > 0) act.getSharedPreferences("anibu", Context.MODE_PRIVATE)
                            .edit().putLong("annSeen", latest).apply();
        });
        return sv;
    }
}
