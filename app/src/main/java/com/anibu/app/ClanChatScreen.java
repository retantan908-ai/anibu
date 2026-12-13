package com.anibu.app;

import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Private chat room for the members of the signed-in user's clan (polls every 3 s while open). */
final class ClanChatScreen extends Screen {
    private ScrollView scroll;
    private LinearLayout list;
    private EditText input;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean visible, first = true;
    private String lastSig = "";
    private long lastSend;

    ClanChatScreen(MainActivity a) { super(a); }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (!visible) return;
            fetch();
            handler.postDelayed(this, 3000);
        }
    };

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        String tag = Session.me == null ? "" : Session.me.clanTag;
        col.addView(Rows.topBar(act, "Chat Clan" + (tag.isEmpty() ? "" : " [" + tag + "]"), true));
        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(14), Ui.dp(4), Ui.dp(14), Ui.dp(8));
        scroll.addView(list, new FrameLayout.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        input = new EditText(act);
        input.setHint("Pesan untuk clan…");
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14);
        input.setMaxLines(4);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
        input.setBackground(Ui.round(0xCC1E1836, 22, 1, 0x665F4B91));
        input.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(10));
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout send = new FrameLayout(act);
        send.setBackground(Ui.circle(0xFF6A32DD, 1, 0xFFB99BFF));
        send.addView(new IconView(act, IconView.SEND, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Ui.dp(46), Ui.dp(46));
        sp.leftMargin = Ui.dp(8);
        row.addView(send, sp);
        send.setOnClickListener(v -> send());
        col.addView(row);
        list.addView(Rows.note(act, "Memuat chat clan…"));
        return col;
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastSend < 1200) { Ui.toast(act, "Pelan-pelan ya."); return; }
        lastSend = now;
        input.setText("");
        try {
            Net.post("/clanchat", new JSONObject().put("text", text), (res, err) -> {
                if (err != null) Ui.toast(act, "Gagal kirim: " + err); else fetch();
            });
        } catch (Exception ignored) { }
    }

    private void fetch() {
        Net.get("/clanchat", (res, err) -> {
            if (list == null) return;
            if (err != null || res == null) {
                if (first) { list.removeAllViews(); list.addView(Rows.note(act, "Chat clan belum bisa dimuat: " + err)); }
                return;
            }
            JSONArray a = res.optJSONArray("messages");
            String sig = a == null ? "" : a.length() + (a.length() > 0 ? a.optJSONObject(a.length() - 1).optString("id") : "");
            if (sig.equals(lastSig)) return;
            lastSig = sig;
            boolean near = scroll.getChildAt(0).getBottom() - (scroll.getScrollY() + scroll.getHeight()) < Ui.dp(120);
            list.removeAllViews();
            if (a == null || a.length() == 0) {
                list.addView(Rows.note(act, "Belum ada pesan. Sapa anggota clanmu!"));
                return;
            }
            String me = Session.uid();
            for (int i = 0; i < a.length(); i++) {
                JSONObject m = a.optJSONObject(i);
                if (m == null) continue;
                boolean mine = m.optString("uid").equals(me);
                LinearLayout r = new LinearLayout(act);
                r.setGravity(mine ? Gravity.END : Gravity.START);
                if (!mine) {
                    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(38));
                    ap.rightMargin = Ui.dp(8);
                    ap.gravity = Gravity.TOP;
                    r.addView(new AvatarView(act, 38).bindUid(m.optString("uid"), m.optString("name")), ap);
                }
                LinearLayout b = new LinearLayout(act);
                b.setOrientation(LinearLayout.VERTICAL);
                b.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8));
                b.setBackground(mine ? Ui.round(0xE04A2A9A, 16, 1, 0xFF8F5BFF) : Ui.glass(16, false));
                if (!mine) b.addView(Ui.text(act, m.optString("name"), 12, 0xFFB48CFF, true));
                TextView body = Ui.text(act, m.optString("text"), 14, Color.WHITE, false);
                body.setMaxWidth(Ui.dp(250));
                b.addView(body);
                TextView tm = Ui.text(act, Ui.clock(m.optLong("time")), 9.5f, 0xFFB8ADC9, false);
                tm.setGravity(Gravity.END);
                b.addView(tm);
                r.addView(b, new LinearLayout.LayoutParams(-2, -2));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = Ui.dp(7);
                list.addView(r, lp);
            }
            if (first || near) {
                first = false;
                scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
            }
        });
    }

    @Override void onShow() {
        visible = true;
        handler.removeCallbacks(poll);
        handler.post(poll);
    }

    @Override void onHide() { visible = false; handler.removeCallbacks(poll); }
    @Override void onDestroy() { visible = false; handler.removeCallbacksAndMessages(null); }
}
