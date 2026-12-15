package com.anibu.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;


import java.util.HashMap;
import java.util.Map;

/** Live comment section under the video, one thread per episode (episodes/{slug}/comments). */
final class Comments {
    private final Activity act;
    private final LinearLayout box, list;
    private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable poll;
    private String shownSig = "";
    private String slug = "";
    private long lastSend;

    String aSlug = "", aTitle = "", aPoster = "";
    void setAnime(String s, String t, String p) { aSlug = s == null ? "" : s; aTitle = t == null ? "" : t; aPoster = p == null ? "" : p; }

    Comments(Activity act, LinearLayout parent) {
        this.act = act;
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        parent.addView(box, new LinearLayout.LayoutParams(-1, -2));
        box.addView(Ui.text(act, "KOMENTAR", 12, 0xFFD4D4D4, true));
        Rows.gap(box, 8);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        buildInput();
    }

    private void buildInput() {
        if (!Session.available || !Session.loggedIn() || Session.me == null) {
            box.addView(Rows.softButton(act, "Masuk untuk berkomentar", new Runnable() {
                @Override public void run() { act.startActivity(new android.content.Intent(act, AuthActivity.class)); }
            }));
        } else if (Session.me.banned) {
            box.addView(Rows.note(act, "Akunmu dibatasi dari berkomentar."));
        } else {
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            final EditText in = new EditText(act);
            in.setHint("Tulis komentar…");
            in.setHintTextColor(Ui.MUTED);
            in.setTextColor(Color.WHITE);
            in.setTextSize(14);
            in.setMaxLines(3);
            in.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
            in.setBackground(Ui.round(0xCC1D1D1D, 20, 1, 0x66595959));
            in.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
            row.addView(in, new LinearLayout.LayoutParams(0, -2, 1));
            FrameLayout send = new FrameLayout(act);
            send.setBackground(Ui.circle(0xFF565656, 1, 0xFFAFAFAF));
            send.addView(new IconView(act, IconView.SEND, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(20), Ui.dp(20), Gravity.CENTER));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44));
            sp.leftMargin = Ui.dp(8);
            row.addView(send, sp);
            send.setOnClickListener(v -> {
                String t = in.getText().toString().trim();
                if (t.isEmpty() || slug.isEmpty()) return;
                long now = System.currentTimeMillis();
                if (now - lastSend < 2000) { Ui.toast(act, "Pelan-pelan ya."); return; }
                lastSend = now;
                in.setText("");
                try {
                    Net.post("/comments/" + android.net.Uri.encode(slug), new org.json.JSONObject().put("text", t).put("animeSlug", aSlug).put("animeTitle", aTitle).put("animePoster", aPoster), (res, err) -> {
                        if (err != null) Ui.toast(act, "Komentar gagal: " + err); else load();
                    });
                } catch (Exception e) { Ui.toast(act, "Komentar gagal."); }
            });
            box.addView(row);
            Rows.gap(box, 10);
        }
        box.addView(list);
    }

    /** Switch to another episode's thread. */
    void show(String episodeSlug) {
        detach();
        slug = episodeSlug.replaceAll("[^A-Za-z0-9._~-]", "_");
        list.removeAllViews();
        if (!Session.loggedIn() || slug.isEmpty()) {
            list.addView(Rows.note(act, "Masuk untuk melihat komentar."));
            return;
        }
        shownSig = "";
        poll = new Runnable() {
            @Override public void run() {
                if (poll != this) return;
                load();
                h.postDelayed(this, 5000);
            }
        };
        h.post(poll);
    }

    private void load() {
        final String mySlug = slug;
        Net.get("/comments/" + android.net.Uri.encode(slug), (res, err) -> {
            if (!mySlug.equals(slug)) return;
            if (err != null || res == null) {
                if (shownSig.isEmpty()) { list.removeAllViews(); list.addView(Rows.note(act, "Komentar belum bisa dimuat.")); }
                return;
            }
            org.json.JSONArray a = res.optJSONArray("comments");
            StringBuilder sig = new StringBuilder();
            if (a != null) for (int i = 0; i < a.length(); i++) sig.append(a.optJSONObject(i).optString("id")).append(',');
            if (sig.toString().equals(shownSig) && !shownSig.isEmpty()) return;
            shownSig = sig.toString();
            list.removeAllViews();
            if (a == null || a.length() == 0) { list.addView(Rows.note(act, "Belum ada komentar. Jadilah yang pertama!")); shownSig = " "; return; }
            for (int i = 0; i < a.length(); i++) list.addView(row(a.optJSONObject(i)));
        });
    }

    private View row(final org.json.JSONObject d) {
        final String uid = d.optString("uid");
        final String name = d.optString("name", "?");
        final String text = d.optString("text");
        final String cid = d.optString("id");
        LinearLayout row = new LinearLayout(act);
        row.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(40));
        ap.rightMargin = Ui.dp(10);
        ap.gravity = Gravity.TOP;
        row.addView(new AvatarView(act, 40).bindUid(uid, name), ap);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        long ts = d.optLong("time");
        String when = ts == 0 ? "" : "  " + Ui.clock(ts);
        col.addView(Ui.text(act, name + when, 12, 0xFFA5A5A5, true));
        col.addView(Ui.text(act, text, 14, Color.WHITE, false));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        row.setOnLongClickListener(v -> {
            boolean mine = uid.equals(Session.uid());
            if (mine || Session.isStaff()) {
                new AlertDialog.Builder(act).setTitle("Hapus komentar?").setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus", (x, w) -> Net.delete("/comments/" + android.net.Uri.encode(slug) + "/" + cid,
                                (r2, e2) -> { if (e2 != null) Ui.toast(act, "Gagal menghapus."); else load(); })).show();
            } else {
                Reports.report(act, "comment", name + ": " + text);
            }
            return true;
        });
        return row;
    }

    void detach() { poll = null; h.removeCallbacksAndMessages(null); }
}
