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
    static boolean loading, loaded, failed, expanded;
    static final HashSet<String> hidden = new HashSet<>();

    static boolean isHidden(String slug) { return hidden.contains(slug); }

    /** Admin-hidden anime (server list). Removes them from what is already loaded. */
    /** Titles the admins added themselves (anime and films); always listed first. */
    static final ArrayList<Anime> custom = new ArrayList<>();
    private static long lastCustom;
    static void loadCustom() {
        lastCustom = System.currentTimeMillis();
        Net.get("/anime/custom", (res, err) -> {
            if (err != null || res == null) return;
            org.json.JSONArray a = res.optJSONArray("items");
            custom.clear();
            for (int i = 0; a != null && i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null || o.optInt("eps") == 0) continue;   // only titles that already have an episode
                Anime an = new Anime(o.optString("title"), o.optString("poster"), o.optString("slug"), o.optString("type"), o.optString("status"));
                org.json.JSONArray g = o.optJSONArray("genres");
                for (int k = 0; g != null && k < g.length(); k++) an.genres.add(g.optString(k));
                an.genresTried = true;
                custom.add(an);
            }
            for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).slug.startsWith("nx-")) all.remove(i);
            all.addAll(0, custom);
            buildGenres();
            fireSoon();
        });
    }

    static void loadHidden() {
        Net.get("/hidden", (res, err) -> {
            if (err != null || res == null) return;
            hidden.clear();
            org.json.JSONArray a = res.optJSONArray("items");
            for (int i = 0; a != null && i < a.length(); i++) hidden.add(a.optString(i));
            prune();
            fire();
        });
    }

    /** Removes admin-hidden anime from any API response (lists everywhere: home, search, genres). */
    static JSONObject scrub(JSONObject root) {
        if (root != null && !hidden.isEmpty() && !Session.isStaff()) scrubNode(root, 0);
        return root;
    }
    private static void scrubNode(Object n, int depth) {
        if (depth > 6) return;
        try {
            if (n instanceof org.json.JSONArray) {
                org.json.JSONArray a = (org.json.JSONArray) n;
                for (int i = a.length() - 1; i >= 0; i--) {
                    Object o = a.opt(i);
                    if (o instanceof JSONObject && hidden.contains(Anime.fromJson((JSONObject) o).slug)) { a.remove(i); continue; }
                    scrubNode(o, depth + 1);
                }
            } else if (n instanceof JSONObject) {
                JSONObject o = (JSONObject) n;
                java.util.Iterator<String> it = o.keys();
                while (it.hasNext()) { Object v = o.opt(it.next()); if (v instanceof org.json.JSONArray || v instanceof JSONObject) scrubNode(v, depth + 1); }
            }
        } catch (Exception ignored) { }
    }

    private static void prune() {
        for (int i = all.size() - 1; i >= 0; i--) if (hidden.contains(all.get(i).slug)) all.remove(i);
        for (int i = ongoing.size() - 1; i >= 0; i--) if (hidden.contains(ongoing.get(i).slug)) ongoing.remove(i);
    }

    private static boolean enriching;

    /** List endpoints often omit genres, so fetch the detail of titles without any (3 at a time) and rebuild the genre list as they arrive. */
    static void enrich() {
        if (enriching || !loaded) return;
        final ArrayList<Anime> todo = new ArrayList<>();
        for (Anime a : all) if (a.genres.isEmpty() && !a.genresTried && todo.size() < 400) todo.add(a);
        if (todo.isEmpty()) return;
        enriching = true;
        final int[] next = {0}, done = {0};
        final Runnable[] worker = new Runnable[1];
        worker[0] = new Runnable() {
            @Override public void run() {
                final int i = next[0]++;
                if (i >= todo.size()) return;
                final Anime a = todo.get(i);
                a.genresTried = true;
                String safe = a.slug.replaceAll("[^A-Za-z0-9._~-]", "");
                ApiClient.shared().get("/api/series/" + safe, 60 * 60 * 1000L, new ApiClient.JsonCallback() {
                    @Override public void onResult(JSONObject json, Exception e) {
                        if (json != null) {
                            JSONObject d = json.optJSONObject("data") != null ? json.optJSONObject("data") : json;
                            org.json.JSONArray ga = d.optJSONArray("genres");
                            if (ga == null) ga = d.optJSONArray("genre");
                            for (int k = 0; ga != null && k < ga.length(); k++) {
                                Object g = ga.opt(k);
                                String name = g instanceof JSONObject ? Anime.str((JSONObject) g, "title", "name") : (g instanceof String ? (String) g : "");
                                if (!name.isEmpty()) a.genres.add(name);
                            }
                            if (a.type.isEmpty()) { /* type/status stay as listed */ }
                        }
                        done[0]++;
                        if (done[0] % 8 == 0 || done[0] == todo.size()) { buildGenres(); fireSoon(); saveSoon(); }
                        if (done[0] == todo.size()) { enriching = false; enrich(); }
                        worker[0].run();
                    }
                });
            }
        };
        for (int k = 0; k < 3; k++) worker[0].run();
    }

    /** More titles (so more genres show up): extra pages of trending/ongoing and a few broad searches; duplicates are ignored. */
    static void expand() {
        if (expanded || !loaded) return;
        expanded = true;
        final String[] paths = {"/api/trending?page=2", "/api/ongoing?page=2", "/api/trending?page=3", "/api/ongoing?page=3",
                "/api/search?q=a", "/api/search?q=i", "/api/search?q=o", "/api/search?q=e", "/api/search?q=u", "/api/search?q=k", "/api/search?q=s", "/api/search?q=m"};
        final int[] pending = {paths.length};
        final HashSet<String> have = new HashSet<>();
        for (Anime a : all) have.add(a.slug);
        for (String p : paths) {
            ApiClient.shared().get(p, 30 * 60 * 1000L, new ApiClient.JsonCallback() {
                @Override public void onResult(JSONObject json, Exception e) {
                    if (json != null) {
                        ArrayList<Anime> more = new ArrayList<>();
                        Anime.collect(json.opt("data") != null ? json.opt("data") : json, more, new HashSet<String>(), 0);
                        for (Anime a : more) if (have.add(a.slug) && !hidden.contains(a.slug)) all.add(a);
                    }
                    if (--pending[0] > 0) return;
                    buildGenres();
                    fire();
                    enrich();
                }
            });
        }
    }
    // ---- keeps pulling more titles: deeper trending/ongoing pages, then a sweep of short searches
    static boolean moreLoading, moreExhausted;
    private static int nextPage = 4, nextTerm = 0;
    private static final String[] BASE_TERMS = {"b", "c", "d", "g", "h", "l", "n", "r", "t", "w", "y", "z", "an", "ka", "ma", "sa", "ta", "na", "ha", "ra",
            "yo", "ju", "sh", "ch", "re", "ai", "ou", "ni", "to", "ki", "ho", "mi", "su", "shi", "ko", "no", "fu", "mo", "se", "ba", "de", "da", "ke", "ro",
            "he", "ne", "so", "the", "of", "no ", "wa", "ga", "ri", "ya", "yu", "ze", "ji", "po", "pa", "pi", "va", "fa", "ex", "lo", "li", "bo", "gi"};

    private static final String[] TERMS;
    static {
        ArrayList<String> t = new ArrayList<>(java.util.Arrays.asList(BASE_TERMS));
        for (char c1 = 'a'; c1 <= 'z'; c1++) for (char c2 = 'a'; c2 <= 'z'; c2++) { String x = "" + c1 + c2; if (!t.contains(x)) t.add(x); }
        TERMS = t.toArray(new String[0]);
    }
    // ---- disk cache: the catalogue is saved, so the next launch has it instantly (no re-sweeping)
    private static java.io.File cacheFile;
    private static boolean saveQueued;
    static void restore(android.content.Context c) {
        if (cacheFile != null) return;
        cacheFile = new java.io.File(c.getFilesDir(), "catalog.json");
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(cacheFile);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            JSONObject root = new JSONObject(bo.toString("UTF-8"));
            JSONArray arr = root.optJSONArray("a");
            HashSet<String> have = new HashSet<>();
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONArray r = arr.optJSONArray(i);
                if (r == null || r.length() < 5) continue;
                Anime a = new Anime(r.optString(0), r.optString(1), r.optString(2), r.optString(3), r.optString(4));
                if (a.slug.isEmpty() || hidden.contains(a.slug) || !have.add(a.slug)) continue;
                JSONArray g = r.optJSONArray(5);
                for (int k = 0; g != null && k < g.length(); k++) a.genres.add(g.optString(k));
                a.genresTried = r.optBoolean(6);
                all.add(a);
            }
            nextPage = Math.max(nextPage, root.optInt("p", 4));
            nextTerm = Math.max(nextTerm, root.optInt("t", 0));
            moreExhausted = root.optBoolean("x", false);
            if (!all.isEmpty()) { loaded = true; buildGenres(); }
        } catch (Exception ignored) { }
    }

    private static void saveSoon() {
        if (saveQueued || cacheFile == null) return;
        saveQueued = true;
        autoH.postDelayed(new Runnable() { @Override public void run() {
            saveQueued = false;
            final ArrayList<Anime> snap = new ArrayList<>(all);
            final int p = nextPage, t = nextTerm; final boolean x = moreExhausted;
            new Thread(new Runnable() { @Override public void run() {
                try {
                    JSONArray arr = new JSONArray();
                    for (Anime a : snap) {
                        JSONArray r = new JSONArray();
                        r.put(a.title).put(a.poster).put(a.slug).put(a.type).put(a.status).put(new JSONArray(a.genres)).put(a.genresTried);
                        arr.put(r);
                    }
                    JSONObject root = new JSONObject().put("a", arr).put("p", p).put("t", t).put("x", x);
                    java.io.File tmp = new java.io.File(cacheFile.getPath() + ".tmp");
                    java.io.FileOutputStream o = new java.io.FileOutputStream(tmp);
                    o.write(root.toString().getBytes("UTF-8")); o.close();
                    tmp.renameTo(cacheFile);
                } catch (Exception ignored) { }
            } }).start();
        } }, 4000);
    }

    private static boolean fireQueued;
    /** Coalesces rapid catalogue updates so the screens rebuild at most every ~2.5 s while the sweep runs. */
    private static void fireSoon() {
        if (fireQueued) return;
        fireQueued = true;
        autoH.postDelayed(new Runnable() { @Override public void run() { fireQueued = false; fire(); } }, 2500);
    }

    private static boolean autoOn;
    private static final android.os.Handler autoH = new android.os.Handler(android.os.Looper.getMainLooper());

    /** Keeps pulling titles in the background until the sweep is exhausted, so the whole catalogue ends up listed. */
    static void autoSweep() {
        if (autoOn || !loaded || moreExhausted) return;
        autoOn = true;
        final Runnable[] step = new Runnable[1];
        step[0] = new Runnable() {
            @Override public void run() {
                if (moreExhausted) { autoOn = false; return; }
                loadMore(() -> autoH.postDelayed(step[0], 3500));
            }
        };
        autoH.postDelayed(step[0], 2500);
    }

    static void loadMore(final Runnable done) {
        if (!loaded || moreLoading || moreExhausted) { if (done != null) done.run(); return; }
        moreLoading = true;
        final ArrayList<String> paths = new ArrayList<>();
        if (nextPage <= 60) {
            for (int p = nextPage; p < nextPage + 3; p++) { paths.add("/api/trending?page=" + p); paths.add("/api/ongoing?page=" + p); }
            nextPage += 3;
        }
        for (int k = 0; k < 8 && nextTerm < TERMS.length; k++, nextTerm++) {
            try { paths.add("/api/search?q=" + java.net.URLEncoder.encode(TERMS[nextTerm], "UTF-8")); } catch (Exception ignored) { }
        }
        if (paths.isEmpty()) { moreExhausted = true; moreLoading = false; if (done != null) done.run(); return; }
        final int[] pending = {paths.size()}, added = {0};
        final HashSet<String> have = new HashSet<>();
        for (Anime a : all) have.add(a.slug);
        for (String p : paths) {
            ApiClient.shared().get(p, 30 * 60 * 1000L, new ApiClient.JsonCallback() {
                @Override public void onResult(JSONObject json, Exception e) {
                    if (json != null) {
                        ArrayList<Anime> more = new ArrayList<>();
                        Anime.collect(json.opt("data") != null ? json.opt("data") : json, more, new HashSet<String>(), 0);
                        for (Anime a : more) if (have.add(a.slug) && !hidden.contains(a.slug)) { all.add(a); added[0]++; }
                    }
                    if (--pending[0] > 0) return;
                    moreLoading = false;
                    if (added[0] == 0 && nextPage > 60 && nextTerm >= TERMS.length) moreExhausted = true;
                    if (added[0] > 0) { buildGenres(); fireSoon(); enrich(); saveSoon(); }
                    else if (moreExhausted) saveSoon();
                    if (done != null) done.run();
                }
            });
        }
    }

    static String error = "";
    private static final ArrayList<Runnable> listeners = new ArrayList<>();
    private static final HashMap<String, ArrayList<Runnable>> posterWaiters = new HashMap<>();

    private Catalog() {}

    static void listen(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    static void unlisten(Runnable r) { listeners.remove(r); }

    private static void fire() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    private static boolean fresh;
    static void load(boolean force) {
        if (loading || (loaded && fresh && !force)) return;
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
                    HashSet<String> inMerged = new HashSet<>();
                    for (Anime a : merged) inMerged.add(a.slug);
                    ArrayList<Anime> keep = new ArrayList<>(merged);
                    for (Anime a : all) if (!inMerged.contains(a.slug)) keep.add(a); // cached titles stay
                    all.clear();
                    all.addAll(keep);
                    saveSoon();
                    prune();
                    loaded = true; fresh = true;
                    failed = merged.isEmpty() && all.isEmpty();
                    buildGenres();
                    if (failed) error = firstError[0].isEmpty()
                            ? "Format katalog tidak dikenali. Kunci respons: " + keysSeen[0] : firstError[0];
                    fire();
                    expand();
                    autoSweep();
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
        if (System.currentTimeMillis() - lastCustom > 60000) loadCustom();
        String enc;
        try { enc = java.net.URLEncoder.encode(q.trim(), "UTF-8"); } catch (Exception e) { return; }
        ApiClient.shared().get("/api/search?q=" + enc, 5 * 60 * 1000L, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception e) {
                ArrayList<Anime> out = new ArrayList<>();
                if (json != null) Anime.collect(json.opt("data") != null ? json.opt("data") : json, out, new HashSet<String>(), 0);
                for (int i = out.size() - 1; i >= 0; i--) if (hidden.contains(out.get(i).slug)) out.remove(i);
                // anime buatan admin ikut tampil di hasil pencarian (paling atas)
                String low = q.toLowerCase(Locale.ROOT).trim();
                ArrayList<Anime> mine = new ArrayList<>();
                for (Anime c : custom) if (c.title.toLowerCase(Locale.ROOT).contains(low) && !hidden.contains(c.slug)) mine.add(c);
                for (int i = out.size() - 1; i >= 0; i--) for (Anime c : mine) if (c.slug.equals(out.get(i).slug)) { out.remove(i); break; }
                out.addAll(0, mine);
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
