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

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Private conversation with one user (polls every 3 s while open, fetching only new messages). */
final class DmScreen extends Screen {
    private final long num;
    private ScrollView scroll;
    private LinearLayout list;
    private EditText input;
    private ChatUi.ReplyBar replyBar;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<JSONObject> all = new ArrayList<>();
    private final ArrayList<String> shown = new ArrayList<>();
    private String otherName = "";
    private long lastId, lastSend;
    private boolean visible, first = true;
    private final ChatUi.Menu menu = new ChatUi.Menu() {
        @Override public void reply(JSONObject m) { replyBar.set(m); input.requestFocus(); }
        @Override public void delete(JSONObject m) { }
        @Override public void pin(JSONObject m) { }
    };

    DmScreen(MainActivity a, long num) { super(a); this.num = num; }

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
        col.addView(Rows.topBar(act, "Pesan pribadi", true));
        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(14), Ui.dp(4), Ui.dp(14), Ui.dp(8));
        scroll.addView(list, new FrameLayout.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        replyBar = new ChatUi.ReplyBar(act);
        col.addView(replyBar, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        input = new EditText(act);
        input.setHint("Tulis pesan…");
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14);
        input.setMaxLines(4);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(400)});
        input.setBackground(Ui.round(0xCC1D1D1D, 22, 1, 0x66595959));
        input.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(10));
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout send = new FrameLayout(act);
        send.setBackground(Ui.circle(0xFF565656, 1, 0xFFAFAFAF));
        send.addView(new IconView(act, IconView.SEND, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Ui.dp(46), Ui.dp(46));
        sp.leftMargin = Ui.dp(8);
        row.addView(send, sp);
        send.setOnClickListener(v -> send());
        col.addView(row);
        list.addView(Rows.note(act, "Memuat…"));
        return ChatBg.wrap(act, col);
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastSend < 1000) { Ui.toast(act, "Pelan-pelan ya."); return; }
        lastSend = now;
        input.setText("");
        String rid = replyBar.id();
        replyBar.clear();
        try {
            Net.post("/dm", new JSONObject().put("to", num).put("text", text).put("replyTo", rid), (res, err) -> {
                if (err != null) Ui.toast(act, "Gagal kirim: " + err); else fetch();
            });
        } catch (Exception ignored) { }
    }

    private void fetch() {
        Net.get("/dm/" + num + (lastId > 0 ? "?after=" + lastId : ""), (res, err) -> {
            if (list == null) return;
            if (err != null || res == null) {
                if (first) { list.removeAllViews(); list.addView(Rows.note(act, "Tidak bisa memuat: " + err)); }
                return;
            }
            JSONObject other = res.optJSONObject("user");
            if (other != null) otherName = other.optString("username");
            JSONArray a = res.optJSONArray("messages");
            boolean added = false;
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject m = a.optJSONObject(i);
                if (m == null) continue;
                try {
                    JSONObject o = new JSONObject();
                    boolean mine = m.optBoolean("mine");
                    o.put("id", m.optLong("id")).put("uid", mine ? Session.uid() : "dm-other").put("text", m.optString("text"))
                            .put("time", m.optLong("time")).put("numId", mine ? 0 : num)
                            .put("name", mine ? (Session.me == null ? "" : Session.me.username) : otherName);
                    if (m.optJSONObject("reply") != null) o.put("reply", m.optJSONObject("reply"));
                    all.add(o);
                    lastId = Math.max(lastId, m.optLong("id"));
                    added = true;
                } catch (Exception ignored) { }
            }
            if (!added && !first) return;
            boolean near = scroll.getChildAt(0).getBottom() - (scroll.getScrollY() + scroll.getHeight()) < Ui.dp(120);
            if (all.isEmpty()) {
                shown.clear(); list.removeAllViews();
                list.addView(Rows.note(act, "Belum ada pesan dengan " + (otherName.isEmpty() ? "dia" : otherName) + ". Sapa dulu!"));
                first = false;
                return;
            }
            boolean changed = ChatUi.sync(list, shown, all, m -> ChatUi.row(act, m, menu));
            if (changed && (first || near)) { Runnable dn = () -> scroll.fullScroll(View.FOCUS_DOWN); scroll.post(dn); scroll.postDelayed(dn, 250); scroll.postDelayed(dn, 800); }
            first = false;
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
