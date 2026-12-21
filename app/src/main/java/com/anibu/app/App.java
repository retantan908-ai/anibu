package com.anibu.app;

import android.app.Application;

/** Starts Firebase from the config the server handed us earlier (kept in prefs), so pushes work even when the app was closed. */
public final class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        FcmSetup.initFromPrefs(this);
    }
}
