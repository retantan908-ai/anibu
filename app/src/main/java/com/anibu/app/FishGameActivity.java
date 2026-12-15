package com.anibu.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;

import org.json.JSONObject;

public final class FishGameActivity extends Activity {
    private WebView web;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        web = new WebView(this);
        web.setBackgroundColor(0xFF1685C8);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        web.addJavascriptInterface(new GameBridge(), "AnibuBridge");
        web.setLongClickable(false);
        web.setHapticFeedbackEnabled(false);
        web.setOnLongClickListener(v -> true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/fish/index.html");
    }

    private void done(final int id, final boolean ok, final String payload) {
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript("window.__apiDone(" + id + "," + ok + "," + JSONObject.quote(payload) + ")", null);
        });
    }

    private final class GameBridge {
        @JavascriptInterface public String base() { return Net.base == null ? "" : Net.base; }
        @JavascriptInterface public String token() { return Net.token == null ? "" : Net.token; }
        @JavascriptInterface public String username() { return Session.me == null ? "Pemancing" : Session.me.username; }
        @JavascriptInterface public String uid() { return Session.uid(); }
        /** All game traffic goes through the app's own network layer (same server, same login, timeouts) instead of WebView fetch. */
        @JavascriptInterface public void request(final int id, String method, String path, String body) {
            if (path == null || !path.startsWith("/fish/")) { done(id, false, "Alamat tidak diizinkan."); return; }
            Net.Cb cb = (res, err) -> done(id, err == null, err == null ? String.valueOf(res) : err);
            try {
                JSONObject b = body == null || body.isEmpty() ? null : new JSONObject(body);
                if ("POST".equals(method)) Net.post(path, b, cb);
                else if ("PUT".equals(method)) Net.put(path, b, cb);
                else if ("DELETE".equals(method)) Net.delete(path, cb);
                else Net.get(path, cb);
            } catch (Exception e) { done(id, false, "Permintaan tidak valid."); }
        }
        @JavascriptInterface public void inGame(boolean b) { inGame = b; }
        @JavascriptInterface public String role() { return Session.role == null ? "" : Session.role; }
    }

    private boolean inGame = false;
    private boolean enterPip() {
        if (android.os.Build.VERSION.SDK_INT < 26) return false;
        try {
            enterPictureInPictureMode(new android.app.PictureInPictureParams.Builder()
                    .setAspectRatio(new android.util.Rational(16, 9)).build());
            return true;
        } catch (Exception e) { return false; }
    }
    @Override protected void onUserLeaveHint() { super.onUserLeaveHint(); if (inGame) enterPip(); }
    @Override public void onBackPressed() {
        if (web != null) web.evaluateJavascript(
                "document.getElementById('game').classList.contains('active') ? 'game' : 'exit'",
                value -> {
                    if (value != null && value.contains("game")) { inGame = true; if (!enterPip()) web.evaluateJavascript("document.getElementById('leave').click()", null); }
                    else finish();
                });
        else super.onBackPressed();
    }
    @Override public void onPictureInPictureModeChanged(boolean inPip, android.content.res.Configuration cfg) {
        super.onPictureInPictureModeChanged(inPip, cfg);
        if (web != null) web.evaluateJavascript("document.body.classList.toggle('pip'," + inPip + ")", null);
    }
    @Override protected void onDestroy() {
        if (web != null) { web.stopLoading(); web.loadUrl("about:blank"); web.destroy(); web = null; }
        super.onDestroy();
    }
}