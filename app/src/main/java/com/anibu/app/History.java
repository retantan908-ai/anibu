package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** "Lanjutkan Nonton": the last anime watched on this phone (kept locally, newest first). */
final class History {
    static final class Item {
        String slug, title, poster, episode;
        long at;
    }

    private History() {}

    private static java.util.HashMap<String, String> watched;

    private static java.util.HashMap<String, String> w(Context c) {
        if (watched != null) return watched;
        watched = new java.util.HashMap<>();
        try {
            JSONObject o = new JSONObject(prefs(c).getString("watchedMap", "{}"));
            java.util.Iterator<String> k = o.keys();
            while (k.hasNext()) { String s = k.next(); watched.put(s, o.optString(s)); }
            for (Item it : load(c)) if (!watched.containsKey(it.slug)) watched.put(it.slug, it.episode);
        } catch (Exception ignored) { /* convenience only */ }
        return watched;
    }

    /** null = never watched on this phone; otherwise the last episode title ("" if unknown). */
    static String watchedEp(Context c, String slug) {
        if (slug == null || slug.isEmpty()) return null;
        return w(c).get(slug);
    }

    private static void markWatched(Context c, String slug, String ep) {
        java.util.HashMap<String, String> m = w(c);
        m.put(slug, ep == null ? "" : ep);
        try {
            JSONObject o = new JSONObject();
            int n = 0;
            for (java.util.Map.Entry<String, String> e : m.entrySet()) { if (n++ > 800) break; o.put(e.getKey(), e.getValue()); }
            prefs(c).edit().putString("watchedMap", o.toString()).apply();
        } catch (Exception ignored) { /* convenience only */ }
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("anibu_history", Context.MODE_PRIVATE); }

    static void save(Context c, String slug, String title, String poster, String episode) {
        if (slug == null || slug.isEmpty()) return;
        markWatched(c, slug, episode);
        try {
            JSONArray old = new JSONArray(prefs(c).getString("items", "[]"));
            JSONArray out = new JSONArray();
            JSONObject me = new JSONObject();
            me.put("slug", slug).put("title", title == null ? "" : title).put("poster", poster == null ? "" : poster)
                    .put("episode", episode == null ? "" : episode).put("at", System.currentTimeMillis());
            out.put(me);
            for (int i = 0; i < old.length() && out.length() < 15; i++) {
                JSONObject o = old.getJSONObject(i);
                if (!slug.equals(o.optString("slug"))) out.put(o);
            }
            prefs(c).edit().putString("items", out.toString()).apply();
            if (Session.loggedIn() && Net.hasBase()) Net.post("/history", me, (r, e) -> { });
        } catch (Exception ignored) {
            // history is a convenience only
        }
    }

    /** After a reinstall the local list is empty: pull the watched list the server kept for this account. */
    static void restore(Context c) {
        final Context app = c.getApplicationContext();
        if (!Session.loggedIn() || Session.me == null || !Net.hasBase()) return;
        Net.get("/users/" + Session.me.numId + "/tab/watched", (res, err) -> {
            try {
                if (err != null || res == null) return;
                JSONArray srv = res.optJSONArray("items");
                if (srv == null || srv.length() == 0) return;
                JSONArray cur = new JSONArray(prefs(app).getString("items", "[]"));
                java.util.HashSet<String> have = new java.util.HashSet<>();
                JSONArray all = new JSONArray();
                java.util.ArrayList<JSONObject> list = new java.util.ArrayList<>();
                for (int i = 0; i < cur.length(); i++) { JSONObject o = cur.getJSONObject(i); list.add(o); }
                for (int i = 0; i < srv.length(); i++) { JSONObject o = srv.getJSONObject(i); list.add(o); }
                java.util.Collections.sort(list, (a, b) -> Long.compare(b.optLong("at"), a.optLong("at")));
                for (JSONObject o : list) { if (all.length() >= 15) break; if (have.add(o.optString("slug"))) all.put(o); }
                prefs(app).edit().putString("items", all.toString()).apply();
                for (JSONObject o : list) markWatched(app, o.optString("slug"), o.optString("episode"));
            } catch (Exception ignored) { /* convenience only */ }
        });
    }

    static ArrayList<Item> load(Context c) {
        ArrayList<Item> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString("items", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Item it = new Item();
                it.slug = o.optString("slug");
                it.title = o.optString("title");
                it.poster = o.optString("poster");
                it.episode = o.optString("episode");
                it.at = o.optLong("at");
                if (!it.slug.isEmpty()) list.add(it);
            }
        } catch (Exception ignored) {
            // empty
        }
        return list;
    }
}
