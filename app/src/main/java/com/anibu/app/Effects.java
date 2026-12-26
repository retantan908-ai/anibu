package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;

/** On/off switches for the visual effects (snow, touch sparks, animated sky). Stored on the phone. */
final class Effects {
    private Effects() {}

    private static SharedPreferences p(Context c) { return c.getApplicationContext().getSharedPreferences("anibu_fx", Context.MODE_PRIVATE); }

    static boolean snow(Context c) { return p(c).getBoolean("snow", true); }
    static boolean sparks(Context c) { return p(c).getBoolean("sparks", true); }
    static boolean sky(Context c) { return p(c).getBoolean("sky", true); }

    static void set(Context c, String key, boolean on) { p(c).edit().putBoolean(key, on).apply(); }
}
