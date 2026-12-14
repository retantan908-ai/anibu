package com.anibu.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;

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
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/fish/index.html");
    }

    private final class GameBridge {
        @JavascriptInterface public String base() { return Net.base == null ? "" : Net.base; }
        @JavascriptInterface public String token() { return Net.token == null ? "" : Net.token; }
        @JavascriptInterface public String username() { return Session.me == null ? "Pemancing" : Session.me.username; }
        @JavascriptInterface public String uid() { return Session.uid(); }
        @JavascriptInterface public String role() { return Session.role == null ? "" : Session.role; }
    }

    @Override public void onBackPressed() {
        if (web != null) web.evaluateJavascript(
                "document.getElementById('game').classList.contains('active') ? (document.getElementById('leave').click(),'handled') : 'exit'",
                value -> { if (value == null || value.contains("exit")) finish(); });
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (web != null) { web.stopLoading(); web.loadUrl("about:blank"); web.destroy(); web = null; }
        super.onDestroy();
    }
}