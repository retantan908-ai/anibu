package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Tracks whether the clan chat has a message you have not opened yet (shows a red marker). */
final class ClanUnread {
    private ClanUnread() {}

    static boolean has;
    private static long lastCheck;

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("clan_unread", Context.MODE_PRIVATE); }

    static void check(final Context c, final Runnable changed) {
        if (!Session.loggedIn() || Session.me == null || Session.me.clanTag.isEmpty()) { if (has) { has = false; if (changed != null) changed.run(); } return; }
        long t = System.currentTimeMillis();
        if (t - lastCheck < 6000) return;
        lastCheck = t;
        final String me = Session.me.uid, tag = Session.me.clanTag;
        Net.get("/clanchat/latest", (res, err) -> {
            if (res == null || Session.me == null) return;
            String id = res.optString("id");
            boolean now = !id.isEmpty() && !res.optString("uid").equals(me) && !id.equals(prefs(c).getString("seen_" + tag, ""));
            if (now != has) { has = now; if (changed != null) changed.run(); }
        });
    }

    static void seen(Context c, String id) {
        if (Session.me == null || id == null || id.isEmpty()) return;
        prefs(c).edit().putString("seen_" + Session.me.clanTag, id).apply();
        has = false;
    }
}
