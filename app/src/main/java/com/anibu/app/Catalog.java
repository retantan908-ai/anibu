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
        ApiClient.shared().get("/anime/stream/list", 10 * 60 * 1000L, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception e) {
                loading = false;
                if (e != null || json == null) {
                    failed = true;
                    error = e == null ? "Respons kosong" : String.valueOf(e.getMessage());
                    fire();
                    return;
                }
                ArrayList<Anime> list = new ArrayList<>();
                Anime.collect(json.opt("data") != null ? json.opt("data") : json, list, new HashSet<String>(), 0);
                Collections.sort(list, new Comparator<Anime>() {
                    @Override public int compare(Anime a, Anime b) {
                        return a.title.compareToIgnoreCase(b.title);
                    }
                });
                all.clear();
                all.addAll(list);
                loaded = true;
                failed = list.isEmpty();
                if (list.isEmpty()) error = "Format katalog tidak dikenali. Kunci respons: " + keys(json);
                fire();
            }
        });
        ApiClient.shared().get("/anime/stream/genres", 30 * 60 * 1000L, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception e) {
                if (e != null || json == null) return;
                genres.clear();
                Object data = json.opt("data");
                JSONArray arr = data instanceof JSONArray ? (JSONArray) data : json.optJSONArray("genres");
                if (arr == null && data instanceof JSONObject) arr = ((JSONObject) data).optJSONArray("genres");
                if (arr == null) return;
                for (int i = 0; i < arr.length(); i++) {
                    Object item = arr.opt(i);
                    Genre g = null;
                    if (item instanceof JSONObject) g = Genre.fromJson((JSONObject) item);
                    else if (item instanceof String) g = new Genre((String) item, Genre.normalize((String) item));
                    if (g != null && !g.title.isEmpty() && !g.slug.isEmpty() && Genre.allowed(g.slug)) genres.add(g);
                }
                fire();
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
        ApiClient.shared().get("/anime/stream/anime/" + safe, 30 * 60 * 1000L, new ApiClient.JsonCallback() {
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
