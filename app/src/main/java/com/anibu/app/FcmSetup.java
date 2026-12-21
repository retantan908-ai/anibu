package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

/** Firebase config is fetched from our own server (admin pastes google-services.json there), nothing is committed to the repo. */
final class FcmSetup {
    private FcmSetup() {}
    private static boolean syncing;

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("fcm", Context.MODE_PRIVATE); }

    static boolean initFromPrefs(Context c) {
        try {
            SharedPreferences p = sp(c);
            String key = p.getString("apiKey", ""), app = p.getString("appId", ""), proj = p.getString("projectId", ""), sender = p.getString("senderId", "");
            if (key.isEmpty() || app.isEmpty() || proj.isEmpty()) return false;
            if (!FirebaseApp.getApps(c).isEmpty()) return true;
            FirebaseApp.initializeApp(c, new FirebaseOptions.Builder().setApiKey(key).setApplicationId(app).setProjectId(proj).setGcmSenderId(sender).build());
            return true;
        } catch (Throwable t) { return false; }
    }

    /** Called when the app is open and logged in: refresh the config, get the device token and give it to the server. */
    static void sync(final Context c) {
        if (syncing || !Session.loggedIn()) return;
        syncing = true;
        Net.get("/fcm/config", (res, err) -> {
            try {
                if (res == null || !res.optBoolean("ok", false)) { syncing = false; return; }
                sp(c).edit().putString("apiKey", res.optString("apiKey")).putString("appId", res.optString("appId"))
                        .putString("projectId", res.optString("projectId")).putString("senderId", res.optString("senderId")).apply();
                if (!initFromPrefs(c)) { syncing = false; return; }
                FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                    syncing = false;
                    if (!task.isSuccessful() || task.getResult() == null) return;
                    send(c, task.getResult());
                });
            } catch (Throwable t) { syncing = false; }
        });
    }

    static void send(Context c, String token) {
        try {
            SharedPreferences p = sp(c);
            String me = Session.uid() == null ? "" : Session.uid();
            if (token.equals(p.getString("sentTok", "")) && me.equals(p.getString("sentUid", ""))) return;
            Net.post("/fcm/token", new JSONObject().put("token", token), (r, e) -> {
                if (e == null) p.edit().putString("sentTok", token).putString("sentUid", me).apply();
            });
        } catch (Throwable ignored) { }
    }
}
