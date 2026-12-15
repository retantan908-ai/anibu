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

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("anibu_history", Context.MODE_PRIVATE); }

    static void save(Context c, String slug, String title, String poster, String episode) {
        if (slug == null || slug.isEmpty()) return;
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
