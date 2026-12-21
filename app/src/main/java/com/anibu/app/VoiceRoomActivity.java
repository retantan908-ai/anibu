package com.anibu.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.InputStream;

/** Voice room / nobar room. The UI and WebRTC live in assets/voice/index.html; this class only supplies mic permission and a bridge. */
public final class VoiceRoomActivity extends Activity {
    /** Written by the nobar host's PlayerActivity, read by the room page and relayed to everyone. */
    static volatile String playState = "";

    private WebView web;
    private String roomId;
    private boolean loaded;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        roomId = getIntent().getStringExtra("roomId");
        if (roomId == null) { finish(); return; }
        Theme.init(this);
        activeRoom = roomId;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(0xFF050505);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        web.addJavascriptInterface(new Bridge(), "AnibuBridge");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onReceivedError(WebView v, android.webkit.WebResourceRequest rq, android.webkit.WebResourceError er) {
                if (rq != null && rq.isForMainFrame()) { Ui.toast(VoiceRoomActivity.this, "Voice error, kembali…"); finish(); }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(final PermissionRequest r) {
                runOnUiThread(() -> r.grant(r.getResources()));
            }
        });
        setContentView(web);
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) load();
        else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 31);
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        load();   // without the mic you can still listen and use the music bot
    }

    private void load() {
        if (loaded || web == null) return;
        loaded = true;
        try (InputStream in = getAssets().open("voice/index.html")) {
            byte[] buf = new byte[in.available()];
            int n = 0;
            while (n < buf.length) { int r = in.read(buf, n, buf.length - n); if (r < 0) break; n += r; }
            web.loadDataWithBaseURL("https://anibu.room/", new String(buf, 0, n, "UTF-8"), "text/html", "utf-8", null);
        } catch (Exception e) { finish(); }
    }

    @Override public void onBackPressed() {
        if (web == null || !loaded) { finish(); return; }
        try {
            // if the page is broken/errored (no #end button or JS fails) fall back to closing so back never gets stuck
            web.evaluateJavascript("(function(){var e=document.getElementById('end');if(e){e.click();return 'ok';}return 'none';})()", val -> {
                if (val == null || !val.contains("ok")) finish();
            });
            if (web != null) web.postDelayed(() -> { if (!isFinishing() && web != null && web.getProgress() < 100) finish(); }, 1500);
        } catch (Exception e) { finish(); }
    }

    static volatile String activeRoom = "";

    @Override protected void onDestroy() {
        if (roomId != null && roomId.equals(activeRoom)) activeRoom = "";
        if (roomId != null && !roomId.equals(PlayerActivity.nobarActive) && Session.loggedIn()) Net.post("/rooms/" + roomId + "/leave", new JSONObject(), (r, e) -> { });
        playState = "";
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }

    private void done(final int id, final boolean ok, final String payload) {
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript("window.__apiDone(" + id + "," + ok + "," + JSONObject.quote(payload) + ")", null); });
    }

    private final class Bridge {
        @JavascriptInterface public String roomId() { return roomId; }
        @JavascriptInterface public String uid() { return Session.uid(); }
        @JavascriptInterface public String username() { return Session.me == null ? "Tamu" : Session.me.username; }
        @JavascriptInterface public String role() { return Session.role == null ? "" : Session.role; }
        @JavascriptInterface public String playState() { return playState; }
        @JavascriptInterface public String theme() { return Theme.blue ? "blue" : "comic"; }
        @JavascriptInterface public void close() { runOnUiThread(() -> finish()); }
        /** Leave the room screen but stay in the room: go back to the app and keep voice running. */
        @JavascriptInterface public void minimize() {
            runOnUiThread(() -> {
                Intent i = new Intent(VoiceRoomActivity.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
            });
        }
        @JavascriptInterface public void request(final int id, String method, String path, String body) {
            if (path == null || !(path.startsWith("/rooms") || path.startsWith("/music/search"))) { done(id, false, "Alamat tidak diizinkan."); return; }
            Net.Cb cb = (res, err) -> done(id, err == null, err == null ? String.valueOf(res) : err);
            try {
                JSONObject b = body == null || body.isEmpty() ? null : new JSONObject(body);
                if ("POST".equals(method)) Net.post(path, b == null ? new JSONObject() : b, cb);
                else if ("DELETE".equals(method)) Net.delete(path, cb);
                else Net.get(path, cb);
            } catch (Exception e) { done(id, false, "Permintaan tidak valid."); }
        }
        @JavascriptInterface public void openPlayer(final String json) {
            runOnUiThread(() -> {
                try {
                    JSONObject a = new JSONObject(json);
                    Intent i = new Intent(VoiceRoomActivity.this, PlayerActivity.class);
                    i.putExtra("slug", a.optString("ep"));
                    i.putExtra("title", a.optString("epTitle"));
                    i.putExtra("animeSlug", a.optString("slug"));
                    i.putExtra("animeTitle", a.optString("title"));
                    i.putExtra("animePoster", a.optString("poster"));
                    i.putExtra("nobarRoom", roomId);
                    startActivity(i);
                } catch (Exception ignored) { }
            });
        }
    }
}
