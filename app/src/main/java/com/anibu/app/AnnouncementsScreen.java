package com.anibu.app;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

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

    private static long time(DocumentSnapshot d) {
        Date t = d.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return t == null ? 0 : t.getTime();
    }

    static void countUnread(final Context c, final CountCallback cb) {
        if (!Session.available) return;
        Session.db.collection("announcements").orderBy("createdAt", Query.Direction.DESCENDING).limit(30).get()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful() || task.getResult() == null) return;
                    long s = seen(c);
                    int n = 0;
                    for (DocumentSnapshot d : task.getResult().getDocuments()) if (time(d) > s) n++;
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
            list.addView(Rows.note(act, "Firebase belum terhubung."));
            return sv;
        }
        list.addView(Rows.note(act, "Memuat pengumuman…"));
        Session.db.collection("announcements").orderBy("createdAt", Query.Direction.DESCENDING).limit(30).get()
                .addOnCompleteListener(task -> {
                    list.removeAllViews();
                    if (!task.isSuccessful() || task.getResult() == null) {
                        list.addView(Rows.note(act, "Pengumuman gagal dimuat."));
                        return;
                    }
                    long s = seen(act);
                    if (task.getResult().isEmpty()) list.addView(Rows.note(act, "Belum ada pengumuman."));
                    long latest = 0;
                    SimpleDateFormat f = new SimpleDateFormat("d MMM yyyy, HH.mm", new Locale("id", "ID"));
                    for (DocumentSnapshot d : task.getResult().getDocuments()) {
                        long t = time(d);
                        latest = Math.max(latest, t);
                        LinearLayout card = new LinearLayout(act);
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
                        card.setBackground(Ui.round(t > s ? 0xDD2E2350 : 0xCC1E1836, 16, 1, t > s ? 0x889B65F5 : 0x553F3458));
                        String title = d.getString("title") == null ? "Pengumuman" : d.getString("title");
                        card.addView(Ui.text(act, title, 14.5f, Color.WHITE, true));
                        android.widget.TextView body = Ui.text(act, d.getString("body") == null ? "" : d.getString("body"),
                                13, 0xFFD2C8E4, false);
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
