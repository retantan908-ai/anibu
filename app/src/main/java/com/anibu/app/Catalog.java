package com.anibu.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** App-wide catalog + genre cache so screens never reload (or lose their place) on their own. */
final class Catalog {
    static final ArrayList<Anime> all = new ArrayList<>();
    static final ArrayList<Genre> genres = new ArrayList<>();
    static final ArrayList<Anime> ongoing = new ArrayList<>();
    static boolean loading, loaded, failed;
    static String error = "";
    private static final ArrayList<Runnable> listeners = new ArrayList<>();
    private static final HashMap<String, ArrayList<Runnable>> posterWaiters = new HashMap<>();

    private Catalog() {}

    static void listen(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    static void unlisten(Runnable r) { listeners.remove(r); }

    private static void fire() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    static void load(boolean force) {
        if (loading || (loaded && !force)) return;
        loading = true;
        failed = false;
        // no "full list" endpoint in this API: the catalog is trending + ongoing (search is live, see searchRemote)
        final int[] pending = {2};
        final ArrayList<Anime> merged = new ArrayList<>();
        final HashSet<String> seen = new HashSet<>();
        final String[] firstError = {""};
        final String[] keysSeen = {""};
        for (final String path : new String[]{"/api/trending", "/api/ongoing"}) {
            ApiClient.shared().get(path, 10 * 60 * 1000L, new ApiClient.JsonCallback() {
                @Override public void onResult(JSONObject json, Exception e) {
                    if (e != null || json == null) {
                        if (firstError[0].isEmpty()) firstError[0] = e == null ? "Respons kosong" : String.valueOf(e.getMessage());
                    } else {
                        keysSeen[0] = keys(json);
                        Object d = json.opt("data") != null ? json.opt("data") : json;
                        Anime.collect(d, merged, seen, 0);
                        if (path.endsWith("ongoing")) {
                            ArrayList<Anime> on = new ArrayList<>();
                            Anime.collect(d, on, new HashSet<String>(), 0);
                            ongoing.clear();
                            ongoing.addAll(on);
                        }
                    }
                    if (--pending[0] > 0) return;
                    loading = false;
                    all.clear();
                    all.addAll(merged);
                    loaded = true;
                    failed = merged.isEmpty();
                    buildGenres();
                    if (failed) error = firstError[0].isEmpty()
                            ? "Format katalog tidak dikenali. Kunci respons: " + keysSeen[0] : firstError[0];
                    fire();
                }
            });
        }
    }

    /** The API has no genre endpoint, so genres (and type/status) are collected from the anime we have. */
    private static void buildGenres() {
        java.util.TreeMap<String, String> g = new java.util.TreeMap<>();
        for (Anime a : all) for (String n : a.genres) if (Genre.allowed(n)) g.put(n.toLowerCase(Locale.ROOT), n);
        genres.clear();
        for (String n : g.values()) genres.add(new Genre(n, Genre.normalize(n)));
    }

    interface Results { void on(ArrayList<Anime> list); }

    /** Live title search against /api/search. */
    static void searchRemote(String q, final Results cb) {
        String enc;
        try { enc = java.net.URLEncoder.encode(q.trim(), "UTF-8"); } catch (Exception e) { return; }
        ApiClient.shared().get("/api/search?q=" + enc, 5 * 60 * 1000L, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception e) {
                ArrayList<Anime> out = new ArrayList<>();
                if (json != null) Anime.collect(json.opt("data") != null ? json.opt("data") : json, out, new HashSet<String>(), 0);
                cb.on(out);
            }
        });
    }

    static String keys(JSONObject o) {
        StringBuilder sb = new StringBuilder("[");
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) { sb.append(it.next()); if (it.hasNext()) sb.append(", "); }
        return sb.append("]").toString();
    }

    /** Same picks all day, different tomorrow. */
    static ArrayList<Anime> dailyPick(int n, Set<String> exclude) {
        ArrayList<Anime> copy = new ArrayList<>(all);
        long day = System.currentTimeMillis() / 86400000L;
        Collections.shuffle(copy, new Random(day));
        ArrayList<Anime> out = new ArrayList<>();
        for (Anime a : copy) {
            if (out.size() >= n) break;
            if (exclude != null && exclude.contains(a.slug)) continue;
            out.add(a);
        }
        return out;
    }

    static ArrayList<Anime> search(String q, int limit) {
        String s = q.toLowerCase(Locale.ROOT).trim();
        ArrayList<Anime> out = new ArrayList<>();
        if (s.isEmpty()) return out;
        for (Anime a : all) {
            if (a.title.toLowerCase(Locale.ROOT).contains(s)) {
                out.add(a);
                if (out.size() >= limit) break;
            }
        }
        return out;
    }

    /** List endpoints often omit posters; fetch it from the detail endpoint (once per anime). */
    static void ensurePoster(final Anime a, final Runnable done) {
        if (!a.poster.isEmpty()) { done.run(); return; }
        if (a.slug.isEmpty()) return;
        ArrayList<Runnable> waiters = posterWaiters.get(a.slug);
        if (waiters != null) { waiters.add(done); return; }
        waiters = new ArrayList<>();
        waiters.add(done);
        posterWaiters.put(a.slug, waiters);
        String safe = a.slug.replaceAll("[^A-Za-z0-9._~-]", "");
        ApiClient.shared().get("/api/series/" + safe, 30 * 60 * 1000L, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception e) {
                if (json != null) {
                    JSONObject d = json.optJSONObject("data");
                    String p = Anime.str(d != null ? d : json, "poster", "image", "thumbnail", "cover");
                    if (!p.isEmpty()) a.poster = p;
                }
                ArrayList<Runnable> w = posterWaiters.remove(a.slug);
                if (w != null && !a.poster.isEmpty()) for (Runnable r : w) r.run();
            }
        });
    }
}
