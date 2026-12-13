package com.anibu.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Dialog listing the stickers you own; Premium only. */
final class StickerPicker {
    interface Pick { void on(long id); }

    private StickerPicker() {}

    static void show(final MainActivity act, boolean premium, final Pick pick) {
        if (!premium) {
            Ui.toast(act, "Stiker khusus Premium. Donasi lewat menu Donatur untuk jadi Premium.");
            return;
        }
        final LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8));
        ScrollView sv = new ScrollView(act);
        sv.addView(box);
        final AlertDialog dlg = new AlertDialog.Builder(act).setTitle("Stiker").setView(sv).setNegativeButton("Tutup", null).create();
        box.addView(Rows.note(act, "Memuat stiker…"));
        dlg.show();
        Net.get("/market", (res, err) -> {
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, err)); return; }
            JSONArray items = res.optJSONArray("items");
            FlowLayout flow = new FlowLayout(act);
            int n = 0;
            for (int i = 0; i < items.length(); i++) {
                final JSONObject it = items.optJSONObject(i);
                if (!"sticker".equals(it.optString("type")) || !(it.optBoolean("owned") || Session.isStaff())) continue;
                android.widget.FrameLayout cell = new android.widget.FrameLayout(act);
                cell.setMinimumWidth(Ui.dp(76));
                cell.setMinimumHeight(Ui.dp(76));
                ImageView iv = new ImageView(act);
                iv.setPadding(Ui.dp(4), Ui.dp(4), Ui.dp(4), Ui.dp(4));
                Remote.into(iv, it.optString("file"), 200);
                cell.addView(iv, new android.widget.FrameLayout.LayoutParams(Ui.dp(76), Ui.dp(76)));
                cell.setOnClickListener(v -> { dlg.dismiss(); pick.on(it.optLong("id")); });
                flow.addView(cell);
                n++;
            }
            if (n == 0) box.addView(Rows.note(act, "Belum punya stiker. Beli di Market dulu."));
            else box.addView(flow);
        });
    }
}
