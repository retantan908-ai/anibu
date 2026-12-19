package com.anibu.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Who is signed in. The account lives on the NexaStream server; this keeps a copy that refreshes every 30 s. */
final class Session {
    static final class Profile {
        String uid = "", username = "", email = "", bio = "", clanTag = "", border = "";
        java.util.ArrayList<String> ownedBorders = new java.util.ArrayList<>();
        long exp, anicoin, points, numId, watchMinutes;
        boolean verified, banned, premium;
        String badge = "", bf = "", fx = "", rankName = "";
        int rank = -1;
        long premiumUntil;

        int level() { return (int) (1 + exp / 300); }
    }

    static boolean available = true;
    static Profile me;
    static String role = "";
    static boolean emailVerified = true;   // no e-mail step any more; the server decides who is staff
    static boolean roleLoaded = true;
    static boolean photoKnown = true;
    static String photo = "";

    private static boolean started;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final ArrayList<Runnable> listeners = new ArrayList<>();

    private Session() {}

    static void listen(Runnable r) { if (!listeners.contains(r)) listeners.add(r); }
    static void unlisten(Runnable r) { listeners.remove(r); }

    private static void fire() {
        for (Runnable r : new ArrayList<>(listeners)) r.run();
    }

    static boolean loggedIn() { return !Net.token.isEmpty(); }
    static String uid() { return me == null ? "" : me.uid; }
    static boolean isStaff() { return role.equals("moderator") || role.equals("admin") || role.equals("superadmin"); }
    static boolean isAdmin() { return role.equals("admin") || role.equals("superadmin"); }
    static boolean isSuper() { return role.equals("superadmin"); }

    static void start(Context c) {
        Net.init(c);
        if (started) return;
        started = true;
        String saved = Net.savedMe();
        if (loggedIn() && !saved.isEmpty()) {
            try { apply(new JSONObject(saved), false); } catch (Exception ignored) { /* refreshed below */ }
        }
        if (loggedIn()) refresh(null);
        main.postDelayed(new Runnable() {
            @Override public void run() {
                if (loggedIn()) refresh(null);
                main.postDelayed(this, 30000);
            }
        }, 30000);
    }

    /** Called by Net when the server says the token is no longer valid. */
    static void onUnauthorized() { clear(); }

    private static void clear() {
        Net.setToken("");
        Net.saveMe("");
        me = null;
        role = "";
        photo = "";
        ChatRepo.onAuth("");
        fire();
    }

    static void apply(JSONObject u, boolean save) {
        Profile p = new Profile();
        p.uid = u.optString("id");
        p.username = u.optString("username");
        p.email = u.optString("email");
        p.bio = u.optString("bio");
        p.clanTag = u.optString("clanTag");
        p.border = u.optString("border");
        p.numId = u.optLong("numId");
        p.exp = u.optLong("exp");
        p.anicoin = u.optLong("anicoin");
        p.points = u.optLong("points");
        p.watchMinutes = u.optLong("watchMinutes");
        p.verified = u.optBoolean("verified");
        p.banned = u.optBoolean("banned");
        p.premium = u.optBoolean("premium");
        p.badge = u.optString("badge");
        p.bf = u.optString("bf");
        p.fx = u.optString("fx");
        p.rank = u.optInt("rank", -1);
        p.rankName = u.optString("rankName");
        p.premiumUntil = u.optLong("premiumUntil");
        JSONArray ob = u.optJSONArray("ownedBorders");
        if (ob != null) for (int i = 0; i < ob.length(); i++) p.ownedBorders.add(ob.optString(i));
        boolean changedUser = me == null || !me.uid.equals(p.uid);
        me = p;
        role = u.optString("role");
        photo = u.optString("photo");
        Profiles.Prof pr = new Profiles.Prof();
        pr.username = p.username;
        pr.photo = photo;
        pr.border = p.border;
        pr.clanTag = p.clanTag;
        pr.verified = p.verified;
        pr.bf = p.bf;
        pr.badge = p.badge;
        pr.fx = p.fx;
        Profiles.put(p.uid, pr);
        if (save) Net.saveMe(u.toString());
        if (changedUser) { ChatRepo.onAuth(p.uid); if (Net.appCtx != null) { History.restore(Net.appCtx); Lib.restore(Net.appCtx, null); } }
        fire();
    }

    static void refresh(final Runnable done) {
        if (!loggedIn()) { if (done != null) done.run(); return; }
        Net.get("/me", (res, err) -> {
            if (res != null && res.optJSONObject("user") != null) apply(res.optJSONObject("user"), true);
            if (done != null) done.run();
        });
    }

    static void login(String email, String pass, final Net.Cb cb) {
        try {
            Net.post("/auth/login", new JSONObject().put("email", email).put("password", pass), (res, err) -> authDone(res, err, cb));
        } catch (Exception e) { cb.on(null, "Gagal"); }
    }

    static void loginGoogle(String idToken, final Net.Cb cb) {
        try {
            Net.post("/auth/google", new JSONObject().put("idToken", idToken), (res, err) -> authDone(res, err, cb));
        } catch (Exception e) { cb.on(null, "Gagal"); }
    }

    static void register(String email, String pass, String username, final Net.Cb cb) {
        try {
            Net.post("/auth/register", new JSONObject().put("email", email).put("password", pass).put("username", username),
                    (res, err) -> authDone(res, err, cb));
        } catch (Exception e) { cb.on(null, "Gagal"); }
    }

    private static void authDone(JSONObject res, String err, Net.Cb cb) {
        if (res != null && res.optString("token").length() > 0) {
            Net.setToken(res.optString("token"));
            apply(res.optJSONObject("user"), true);
        }
        cb.on(res, err);
    }

    static void logout() {
        if (loggedIn()) Net.post("/auth/logout", null, (r, e) -> { });
        clear();
    }
}
