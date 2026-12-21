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
            String mine = "";
            try { mine = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; } catch (Exception ignored) { }
            String latest = u.optString("version").replaceFirst("^[vV]", "");
            boolean outdated = !latest.isEmpty() && !mine.isEmpty() && !latest.equals(mine);   // still on an older build: remind on every launch
            if (!outdated && sp.getLong("update_seen", 0) >= u.optLong("at")) return;
            if (a.isFinishing()) return;
            sp.edit().putLong("update_seen", u.optLong("at")).apply();
            final android.app.Dialog dlg = new android.app.Dialog(a);
            dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            android.widget.LinearLayout col = new android.widget.LinearLayout(a);
            col.setOrientation(android.widget.LinearLayout.VERTICAL);
            col.setPadding(Ui.dp(20), Ui.dp(18), Ui.dp(20), Ui.dp(18));
            col.setBackground(Ui.glass(8, false));
            android.widget.TextView burst = Ui.text(a, "★ UPDATE BARU! ★", 20, 0xFF000000, true);
            burst.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.NORMAL));
            burst.setGravity(android.view.Gravity.CENTER);
            burst.setRotation(-2);
            burst.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(8));
            burst.setBackground(Ui.round(0xFFFFFFFF, 6, 3, 0xFF000000));
            col.addView(burst, new android.widget.LinearLayout.LayoutParams(-1, -2));
            String ver = u.optString("version").isEmpty() ? "" : "  v" + u.optString("version");
            android.widget.TextView tt = Ui.text(a, u.optString("title") + ver, 17, 0xFFFFFFFF, true);
            tt.setPadding(0, Ui.dp(14), 0, Ui.dp(4));
            col.addView(tt);
            android.widget.TextView bd = Ui.text(a, u.optString("text"), 14, 0xFFE0E0E0, false);
            bd.setBackground(Ui.round(0x22FFFFFF, 10, 1.5f, 0xFFFFFFFF));
            bd.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
            col.addView(bd);
            android.widget.LinearLayout row = new android.widget.LinearLayout(a);
            row.setGravity(android.view.Gravity.END);
            row.setPadding(0, Ui.dp(14), 0, 0);
            android.widget.TextView later = Ui.text(a, "NANTI", 13, 0xFFFFFFFF, true);
            later.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
            later.setOnClickListener(v -> dlg.dismiss());
            row.addView(later);
            final String link = u.optString("link");
            if (!link.isEmpty()) {
                android.widget.TextView go = Ui.text(a, "UPDATE SEKARANG", 13, 0xFF000000, true);
                go.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
                go.setBackground(Ui.round(0xFFFFFFFF, 6, 2, 0xFF000000));
                go.setOnClickListener(v -> { dlg.dismiss(); try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); } catch (Exception e) { Ui.toast(a, "Tidak bisa membuka link."); } });
                row.addView(go);
            }
            col.addView(row);
            dlg.setContentView(col);
            if (dlg.getWindow() != null) {
                dlg.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
                dlg.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.9), android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            dlg.show();
        });
    }
}
