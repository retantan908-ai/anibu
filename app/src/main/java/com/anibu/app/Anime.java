package com.anibu.app;

import org.json.JSONObject;

public class Anime {
    public final String title;
    public final String poster;
    public final String slug;
    public final String type;
    public final String status;

    public Anime(String title, String poster, String slug, String type, String status) {
        this.title = title == null ? "" : title;
        this.poster = poster == null ? "" : poster;
        this.slug = slug == null ? "" : slug;
        this.type = type == null ? "" : type;
        this.status = status == null ? "" : status;
    }

    public static Anime fromJson(JSONObject object) {
        String title = object.optString("title", "");
        String poster = object.optString("poster", "");
        String slug = object.optString("slug", "");
        if (slug.isEmpty()) slug = object.optString("animeId", "");
        if (slug.isEmpty()) {
            String href = object.optString("href", "");
            int slash = href.lastIndexOf('/');
            if (slash >= 0 && slash + 1 < href.length()) slug = href.substring(slash + 1);
        }
        return new Anime(title, poster, slug,
                object.optString("type", ""),
                object.optString("status", ""));
    }
}
