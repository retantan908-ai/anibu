package com.anibu.app;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Polls personal notifications (gifts, pins, premium) and shows them as a system notification plus an in-app comic banner. */
final class Notifier {
    private Notifier() {}
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Runnable loop;

    static void start(final Activity a) {
        stop();
        loop = new Runnable() { @Override public void run() { poll(a); H.postDelayed(this, 40000); } };
        H.postDelayed(loop, 2500);
    }
    static void stop() { if (loop != null) { H.removeCallbacks(loop); loop = null; } }

    static void poll(final Activity a) {
        if (!Session.loggedIn() || !Net.hasBase()) return;
        ClanUnread.check(a.getApplicationContext(), null);
        Net.get("/notifs", (res, err) -> {
            if (res == null || a.isFinishing()) return;
            JSONArray items = res.optJSONArray("items");
            if (items == null) return;
            SharedPreferences sp = a.getSharedPreferences("anibu", Context.MODE_PRIVATE);
            long last = sp.getLong("notifLast", -1), max = Math.max(last, 0);
            for (int i = items.length() - 1; i >= 0; i--) {   // oldest first
                JSONObject n = items.optJSONObject(i);
                long id = n.optLong("id");
                if (last >= 0 && id > last && !n.optBoolean("read") && ProfileMenuScreen.notifOn(a)) { if (ProfileMenuScreen.notifSystem(a)) system(a, n); banner(a, n); }
                max = Math.max(max, id);
            }
            sp.edit().putLong("notifLast", max).apply();
        });
    }

    static void system(Context a, JSONObject n) {
        try {
            NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("anibu", "NexaStream", NotificationManager.IMPORTANCE_HIGH));
            Intent open = new Intent(a, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            JSONObject nd = n.optJSONObject("data");
            if (nd != null && !nd.optString("slug").isEmpty()) open.putExtra("nx_slug", nd.optString("slug")).putExtra("nx_title", nd.optString("title")).putExtra("nx_poster", nd.optString("poster"));
            PendingIntent pi = PendingIntent.getActivity(a, (int) (n.optLong("id") % 100000), open, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(a, "anibu") : new Notification.Builder(a);
            b.setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle(n.optString("title")).setContentText(n.optString("body"))
                    .setStyle(new Notification.BigTextStyle().bigText(n.optString("body"))).setContentIntent(pi).setAutoCancel(true).setOnlyAlertOnce(true);
            nm.notify((int) (n.optLong("id") % 100000), b.build());
        } catch (Exception ignored) { /* permission denied or old device */ }
    }

    static void banner(final Activity a, JSONObject n) {
        ViewGroup root = (ViewGroup) a.getWindow().getDecorView();
        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(12));
        box.setBackground(Ui.glass(10, false));
        TextView t = Ui.text(a, n.optString("title"), 15, Color.WHITE, true);
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        box.addView(t);
        if (!n.optString("body").isEmpty()) box.addView(Ui.text(a, n.optString("body"), 12.5f, 0xFFDDDDDD, false));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        lp.setMargins(Ui.dp(12), Ui.dp(40), Ui.dp(12), 0);
        box.setTranslationY(-Ui.dp(160));
        root.addView(box, lp);
        box.animate().translationY(0).setDuration(260).start();
        final JSONObject nd = n.optJSONObject("data");
        box.setOnClickListener(v -> {
            root.removeView(box);
            if (!(a instanceof MainActivity)) return;
            if (nd != null && !nd.optString("slug").isEmpty()) ((MainActivity) a).openDetail(new Anime(nd.optString("title"), nd.optString("poster"), nd.optString("slug"), "", ""));
            else ((MainActivity) a).push(new AnnouncementsScreen((MainActivity) a));
        });
        H.postDelayed(() -> box.animate().translationY(-Ui.dp(200)).alpha(0).setDuration(260).withEndAction(() -> root.removeView(box)).start(), 5500);
    }
}
