package com.anibu.app;

import org.json.JSONArray;
import org.json.JSONObject;

/** Bookmark helper around /saved. */
final class Saved {
    interface State { void on(boolean saved); }

    private Saved() {}

    static void check(final String slug, final State cb) {
        if (!Session.loggedIn()) { cb.on(false); return; }
        Net.get("/saved", (res, err) -> {
            boolean on = false;
            if (res != null) {
                JSONArray a = res.optJSONArray("items");
                for (int i = 0; a != null && i < a.length(); i++) if (slug.equals(a.optJSONObject(i).optString("slug"))) on = true;
            }
            cb.on(on);
        });
    }

    static void toggle(Anime a, final State cb) {
        try {
            Net.post("/saved", new JSONObject().put("slug", a.slug).put("title", a.title).put("poster", a.poster), (res, err) -> {
                if (res != null) cb.on(res.optBoolean("saved"));
            });
        } catch (Exception ignored) { }
    }
}
