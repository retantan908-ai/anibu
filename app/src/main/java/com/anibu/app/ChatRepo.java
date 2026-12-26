package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Global Chat feed (latest 60 messages), polled from the server every 3 s while signed in. */
final class ChatRepo {
    static final class Msg {
        String id = "", uid = "", name = "", text = "", clan = "";
        long time;
        String sticker = "";
        JSONObject raw = new JSONObject();
    }

    static final ArrayList<Msg> messages = new ArrayList<>();
    static String error = "";
    private static final ArrayList<Runnable> listeners = new ArrayList<>();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static boolean polling;
    private static String lastSig = "";
    static final ArrayList<JSONObject> raws = new ArrayList<>();

    private ChatRepo() {}

    static void listen(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    static void unlisten(Runnable r) { listeners.remove(r); }

    private static void fire() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    private static final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!Session.loggedIn()) { polling = false; return; }
            fetch();
            main.postDelayed(this, 3000);
        }
    };

    static void onAuth(String uid) {
        messages.clear();
        raws.clear();
        error = "";
        lastSig = "";
        loadingOlder = false;
        hasOlder = true;
        main.removeCallbacks(tick);
        polling = false;
        if (uid.isEmpty()) { fire(); return; }
        polling = true;
        main.post(tick);
    }

    private static final int PAGE_SIZE = 40;
    private static boolean loadingOlder;
    private static boolean hasOlder = true;

    private static Msg parse(JSONObject o) {
        Msg m = new Msg();
        m.id = o.optString("id");
        m.uid = o.optString("uid");
        m.name = o.optString("name");
        m.text = o.optString("text");
        m.clan = o.optString("clan");
        m.time = o.optLong("time");
        m.sticker = o.optString("sticker");
        m.raw = o;
        return m;
    }

    private static long idOf(Msg m) {
        try { return Long.parseLong(m.id); } catch (Exception ignored) { return 0; }
    }

    private static void rebuildRaw() {
        raws.clear();
        for (Msg m : messages) raws.add(m.raw);
    }

    /** Drops messages that staff deleted (the server lists recently deleted ids). Returns true if anything vanished. */
    private static boolean removed(JSONObject res) {
        JSONArray d = res.optJSONArray("deleted");
        if (d == null || d.length() == 0 || messages.isEmpty()) return false;
        java.util.HashSet<String> gone = new java.util.HashSet<>();
        for (int i = 0; i < d.length(); i++) gone.add(String.valueOf(d.opt(i)));
        boolean any = false;
        for (int i = messages.size() - 1; i >= 0; i--) if (gone.contains(messages.get(i).id)) { messages.remove(i); any = true; }
        return any;
    }

    /** Initial load gets only the latest page; later calls fetch only messages newer than the latest ID. */
    static void fetch() {
        final boolean initial = messages.isEmpty();
        String path = initial ? "/chat?limit=" + PAGE_SIZE
                : "/chat?after=" + idOf(messages.get(messages.size() - 1)) + "&limit=" + PAGE_SIZE;
        Net.get(path, (res, err) -> {
            if (err != null || res == null) {
                error = "Chat tidak bisa dimuat: " + err;
                fire();
                return;
            }
            boolean hadError = !error.isEmpty();
            error = "";
            JSONArray a = res.optJSONArray("messages");
            ArrayList<Msg> incoming = new ArrayList<>();
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) incoming.add(parse(o));
            }
            if (initial) {
                messages.clear();
                messages.addAll(incoming);
                hasOlder = incoming.size() >= PAGE_SIZE;
            } else if (!incoming.isEmpty()) {
                java.util.HashSet<String> ids = new java.util.HashSet<>();
                for (Msg m : messages) ids.add(m.id);
                for (Msg m : incoming) if (ids.add(m.id)) messages.add(m);
            } else if (!hadError && !removed(res)) {
                return;
            }
            if (!initial && incoming.isEmpty()) { /* only deletions changed */ }
            removed(res);
            rebuildRaw();
            fire();
        });
    }

    /** Loads one older page when the user scrolls to the top of Global Chat. */
    static boolean loadOlder() {
        if (loadingOlder || !hasOlder || messages.isEmpty()) return false;
        loadingOlder = true;
        long firstId = idOf(messages.get(0));
        Net.get("/chat?before=" + firstId + "&limit=" + PAGE_SIZE, (res, err) -> {
            loadingOlder = false;
            if (err != null || res == null) return;
            JSONArray a = res.optJSONArray("messages");
            ArrayList<Msg> older = new ArrayList<>();
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) older.add(parse(o));
            }
            if (older.isEmpty()) { hasOlder = false; return; }
            java.util.HashSet<String> ids = new java.util.HashSet<>();
            for (Msg m : messages) ids.add(m.id);
            ArrayList<Msg> merged = new ArrayList<>();
            for (Msg m : older) if (ids.add(m.id)) merged.add(m);
            merged.addAll(messages);
            messages.clear();
            messages.addAll(merged);
            hasOlder = older.size() >= PAGE_SIZE;
            rebuildRaw();
            fire();
        });
        return true;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("anibu", Context.MODE_PRIVATE);
    }

    static void markSeen(Context c) {
        long latest = messages.isEmpty() ? 0 : messages.get(messages.size() - 1).time;
        prefs(c).edit().putLong("chatSeen", latest).apply();
    }

    static int unread(Context c) {
        long seen = prefs(c).getLong("chatSeen", 0);
        String me = Session.uid();
        int n = 0;
        for (Msg m : messages) if (m.time > seen && !m.uid.equals(me)) n++;
        return n;
    }

    static int activeSenders() {
        java.util.HashSet<String> set = new java.util.HashSet<>();
        for (Msg m : messages) set.add(m.uid);
        return set.size();
    }
}
