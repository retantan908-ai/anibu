package com.anibu.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;

/** Shows the Super Admin's "update available" notice once per announcement, with a button to the link. */
final class UpdateDialog {
    private UpdateDialog() {}

    static void check(final Activity a) {
        if (!Net.hasBase()) return;
        Net.get("/update", (res, err) -> {
            if (res == null) return;
            final JSONObject u = res.optJSONObject("update");
            if (u == null) return;
            SharedPreferences sp = a.getSharedPreferences("anibu_net", Activity.MODE_PRIVATE);
            if (sp.getLong("update_seen", 0) >= u.optLong("at")) return;
            if (a.isFinishing()) return;
            sp.edit().putLong("update_seen", u.optLong("at")).apply();
            AlertDialog.Builder b = new AlertDialog.Builder(a)
                    .setTitle(u.optString("title") + (u.optString("version").isEmpty() ? "" : "  (v" + u.optString("version") + ")"))
                    .setMessage(u.optString("text"))
                    .setNegativeButton("Nanti", null);
            final String link = u.optString("link");
            if (!link.isEmpty()) b.setPositiveButton("Buka link update", (d, w) -> {
                try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); } catch (Exception e) { Ui.toast(a, "Tidak bisa membuka link."); }
            });
            b.show();
        });
    }
}
