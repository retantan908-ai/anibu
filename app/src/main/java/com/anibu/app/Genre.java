package com.anibu.app;

import org.json.JSONObject;

public class Genre {
    public final String title;
    public final String slug;

    public Genre(String title, String slug) {
        this.title = title == null ? "" : title;
        this.slug = slug == null ? "" : slug;
    }

    public static Genre fromJson(JSONObject object) {
        return new Genre(object.optString("title", ""), object.optString("slug", ""));
    }
}
