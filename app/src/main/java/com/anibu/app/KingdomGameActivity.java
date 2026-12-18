package com.anibu.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** NexaKingdom: a village-to-kingdom builder with its own level (separate from the account level). Progress is saved on the phone. */
public final class KingdomGameActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        web = new WebView(this);
        web.setBackgroundColor(0xFF10141C);
        WebSettings st = web.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "AnibuBridge");
        web.setLongClickable(false);
        web.setOnLongClickListener(v -> true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/kingdom/index.html");
    }

    private final class Bridge {
        @JavascriptInterface public String uid() { String u = Session.uid(); return u == null ? "" : u.replaceAll("[^A-Za-z0-9_-]", ""); }
        @JavascriptInterface public void close() { runOnUiThread(() -> finish()); }
    }

    @Override public void onBackPressed() { finish(); }
    @Override protected void onPause() { super.onPause(); if (web != null) web.evaluateJavascript("window.G&&G.save()", null); }
    @Override protected void onDestroy() { if (web != null) { web.destroy(); web = null; } super.onDestroy(); }
}
