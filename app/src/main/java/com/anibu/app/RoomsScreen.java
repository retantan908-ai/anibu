package com.anibu.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Active voice and nobar rooms, plus a button to open your own. */
final class RoomsScreen extends Screen {
    private LinearLayout list;
    RoomsScreen(MainActivity a) { super(a); }

    static void open(android.app.Activity a, String roomId) {
        Intent i = new Intent(a, VoiceRoomActivity.class);
        i.putExtra("roomId", roomId);
        a.startActivity(i);
    }

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        col.addView(Rows.topBar(act, "Voice Room & Nobar", true));
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(6), Ui.dp(16), Ui.dp(24));
        col.addView(box);
        TextView mk = Ui.text(act, "🎙 BUAT VOICE ROOM", 15, Color.BLACK, true);
        mk.setGravity(Gravity.CENTER);
        mk.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        mk.setPadding(0, Ui.dp(14), 0, Ui.dp(14));
        mk.setBackground(Ui.round(Color.WHITE, 8, 3, Color.BLACK));
        mk.setOnClickListener(v -> {
            final EditText name = new EditText(act);
            name.setHint("Nama room");
            new AlertDialog.Builder(act).setTitle("Voice Room").setView(name).setNegativeButton("Batal", null)
                    .setPositiveButton("Buat", (d, w) -> {
                        try {
                            Net.post("/rooms", new JSONObject().put("kind", "voice").put("name", name.getText().toString().trim()), (res, err) -> {
                                if (err != null) Ui.toast(act, err); else open(act, res.optString("id"));
                            });
                        } catch (Exception ignored) { }
                    }).show();
        });
        box.addView(mk);
        box.addView(Rows.note(act, "Nobar: buka anime, ketuk ⚙ di pemutar, lalu pilih \"Nobar bareng teman\"."));
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        box.addView(list);
        return sv;
    }

    @Override void onShow() { refresh(); }

    private void refresh() {
        if (list == null) return;
        Net.get("/rooms", (res, err) -> {
            list.removeAllViews();
            if (err != null || res == null) { list.addView(Rows.note(act, err == null ? "Gagal memuat." : err)); return; }
            JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) { list.addView(Rows.note(act, "Belum ada room aktif. Buat yang pertama!")); return; }
            for (int i = 0; i < a.length(); i++) {
                final JSONObject r = a.optJSONObject(i);
                LinearLayout c = new LinearLayout(act);
                c.setOrientation(LinearLayout.VERTICAL);
                c.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
                c.setBackground(Ui.glass(6, false));
                boolean nobar = "nobar".equals(r.optString("kind"));
                TextView t = Ui.text(act, (nobar ? "🍿 " : "🎙 ") + r.optString("name"), 15, Color.WHITE, true);
                t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                c.addView(t);
                String sub = "Host " + r.optString("hostName") + " · " + r.optInt("count") + " orang" + (nobar && !r.optString("anime").isEmpty() ? " · " + r.optString("anime") : "") + (r.optBoolean("music") ? " · 🎵" : "");
                c.addView(Ui.text(act, sub, 12, Ui.MUTED, false));
                TextView go = Ui.text(act, "GABUNG", 13, Color.BLACK, true);
                go.setGravity(Gravity.CENTER);
                go.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
                go.setBackground(Ui.round(Color.WHITE, 6, 2, Color.BLACK));
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
                gp.topMargin = Ui.dp(8);
                c.addView(go, gp);
                final JSONObject an = r.optJSONObject("animeObj");
                go.setOnClickListener(v -> {
                    if (nobar && an != null && !an.optString("slug").isEmpty()) {
                        Intent pi = new Intent(act, PlayerActivity.class);
                        pi.putExtra("slug", an.optString("ep"));
                        pi.putExtra("title", an.optString("epTitle"));
                        pi.putExtra("animeSlug", an.optString("slug"));
                        pi.putExtra("animeTitle", an.optString("title"));
                        pi.putExtra("animePoster", an.optString("poster"));
                        pi.putExtra("nobarRoom", r.optString("id"));
                        act.startActivity(pi);
                    } else open(act, r.optString("id"));
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = Ui.dp(12);
                list.addView(c, lp);
            }
        });
    }
}
