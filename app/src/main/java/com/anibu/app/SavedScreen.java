package com.anibu.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Anime the account bookmarked (kept on the server, so it follows you to a new phone). */
final class SavedScreen extends Screen {
    private LinearLayout box;

    SavedScreen(MainActivity a) { super(a); }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Anime Tersimpan", true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(14), Ui.dp(2), Ui.dp(14), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    @Override void onShow() {
        if (!Session.loggedIn()) { box.removeAllViews(); box.addView(Rows.note(act, "Masuk dulu untuk melihat anime tersimpan.")); return; }
        Net.get("/saved", (res, err) -> {
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a.length() == 0) box.addView(Rows.note(act, "Belum ada. Buka detail anime lalu tekan Simpan."));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                Anime an = new Anime(o.optString("title"), o.optString("poster"), o.optString("slug"), "", "");
                View r = Rows.animeRow(act, an);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = Ui.dp(8);
                box.addView(r, lp);
            }
        });
    }
}
