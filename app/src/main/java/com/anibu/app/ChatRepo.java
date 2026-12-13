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
        main.removeCallbacks(tick);
        polling = false;
        if (uid.isEmpty()) { fire(); return; }
        polling = true;
        main.post(tick);
    }

    /** Fetch right now (used after sending). */
    static void fetch() {
        Net.get("/chat", (res, err) -> {
            if (err != null || res == null) {
                error = "Chat tidak bisa dimuat: " + err;
                fire();
                return;
            }
            boolean hadError = !error.isEmpty();
            error = "";
            JSONArray a = res.optJSONArray("messages");
            ArrayList<Msg> list = new ArrayList<>();
            StringBuilder sig = new StringBuilder();
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Msg m = new Msg();
                m.id = o.optString("id");
                m.uid = o.optString("uid");
                m.name = o.optString("name");
                m.text = o.optString("text");
                m.clan = o.optString("clan");
                m.time = o.optLong("time");
                m.sticker = o.optString("sticker");
                m.raw = o;
                list.add(m);
                sig.append(m.id).append(',');
            }
            if (sig.toString().equals(lastSig) && !hadError) return; // nothing new: no redraw
            lastSig = sig.toString();
            messages.clear();
            messages.addAll(list);
            raws.clear();
            for (Msg mm : list) raws.add(mm.raw);
            fire();
        });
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
