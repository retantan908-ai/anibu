package com.anibu.app;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import org.json.JSONObject;

import java.util.Map;

/** Receives data-only pushes from the server (works while the app is closed) and shows them as system notifications. */
public final class AnibuFcmService extends FirebaseMessagingService {
    @Override public void onMessageReceived(RemoteMessage m) {
        try {
            Map<String, String> d = m.getData();
            if (d.isEmpty() || d.get("title") == null) return;
            JSONObject n = new JSONObject().put("id", Long.parseLong(d.get("id") == null ? "0" : d.get("id"))).put("title", d.get("title")).put("body", d.get("body") == null ? "" : d.get("body"));
            String slug = d.get("slug");
            if (slug != null && !slug.isEmpty()) n.put("data", new JSONObject().put("slug", slug).put("title", d.get("atitle") == null ? "" : d.get("atitle")).put("poster", d.get("poster") == null ? "" : d.get("poster")));
            Notifier.system(getApplicationContext(), n);
        } catch (Exception ignored) { }
    }

    @Override public void onNewToken(String token) {
        try {
            getSharedPreferences("fcm", MODE_PRIVATE).edit().remove("sentTok").apply();
            Net.init(getApplicationContext());
            if (Session.loggedIn()) FcmSetup.send(getApplicationContext(), token);
        } catch (Throwable ignored) { }
    }
}
