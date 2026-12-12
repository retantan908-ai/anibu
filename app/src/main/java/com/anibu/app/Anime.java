package com.anibu.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class Anime {
    public final String title;
    public String poster;
    public final String slug;
    public final String type;
    public final String status;
    public long views;

    public Anime(String title, String poster, String slug, String type, String status) {
        this.title = title == null ? "" : title;
        this.poster = poster == null ? "" : poster;
        this.slug = slug == null ? "" : slug;
        this.type = type == null ? "" : type;
        this.status = status == null ? "" : status;
    }

    /** First non-empty string among [keys]; treats JSON null as missing (org.json returns "null"). */
    public static String str(JSONObject o, String... keys) {
        if (o == null) return "";
        for (String k : keys) {
            if (!o.has(k) || o.isNull(k)) continue;
            Object v = o.opt(k);
            if (v instanceof String) {
                String s = ((String) v).trim();
                if (!s.isEmpty()) return s;
            } else if (v instanceof Number) {
                return String.valueOf(v);
            }
        }
        return "";
    }

    private static String lastSegment(String href) {
        String h = href;
        while (h.endsWith("/")) h = h.substring(0, h.length() - 1);
        int q = h.indexOf('?');
        if (q >= 0) h = h.substring(0, q);
        int slash = h.lastIndexOf('/');
        return slash >= 0 ? h.substring(slash + 1) : h;
    }

    public static Anime fromJson(JSONObject o) {
        String title = str(o, "title", "name", "judul", "series_title", "seriesTitle");
        String poster = str(o, "poster", "posterUrl", "poster_url", "image", "image_url", "thumbnail", "thumb", "cover", "cover_url", "img");
        String slug = str(o, "slug", "seriesSlug", "series_slug", "animeId", "anime_id", "seriesId", "series_id", "id");
        if (slug.isEmpty()) {
            String href = str(o, "href", "url", "link");
            if (!href.isEmpty()) slug = lastSegment(href);
        }
        return new Anime(title, poster, slug, str(o, "type"), str(o, "status"));
    }

    /**
     * Walks any JSON shape (flat list, groups per letter, {ongoing,completed}, pagination wrappers…)
     * and collects every object that looks like an anime (has a title and a slug/id/href).
     */
    public static void collect(Object node, List<Anime> out, Set<String> seen, int depth) {
        if (node == null || depth > 7) return;
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collect(a.opt(i), out, seen, depth + 1);
        } else if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            Anime a = fromJson(o);
            if (!a.title.isEmpty() && !a.slug.isEmpty()) {
                if (seen.add(a.slug)) out.add(a);
                return;
            }
            Iterator<String> keys = o.keys();
            while (keys.hasNext()) collect(o.opt(keys.next()), out, seen, depth + 1);
        }
    }
}
