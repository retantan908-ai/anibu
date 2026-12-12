package com.anibu.app;

import org.json.JSONObject;

import java.util.Locale;

public class Genre {
    public final String title;
    public final String slug;

    public Genre(String title, String slug) {
        this.title = title == null ? "" : title;
        this.slug = slug == null ? "" : slug;
    }

    public static Genre fromJson(JSONObject object) {
        String title = Anime.str(object, "title", "name", "genre");
        String slug = Anime.str(object, "slug", "genreId", "id");
        if (slug.isEmpty() && !title.isEmpty()) slug = normalize(title);
        return new Genre(title, slug);
    }

    public static String normalize(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).trim().replace(' ', '-');
    }

    /** This build is teen-oriented: explicit adult categories are never listed. */
    public static boolean allowed(String slugOrName) {
        String n = normalize(slugOrName);
        return !(n.equals("ecchi") || n.equals("echhi") || n.equals("erotica") || n.equals("gore")
                || n.equals("hentai") || n.equals("magical-sex-shift"));
    }
}
