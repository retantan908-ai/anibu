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
    private ChatUi.ReplyBar replyBar;
    private final java.util.ArrayList<String> shown = new java.util.ArrayList<>();
    private final ChatUi.Menu menu = new ChatUi.Menu() {
        @Override public void reply(JSONObject m) { replyBar.set(m); input.requestFocus(); }
        @Override public void delete(JSONObject m) { Ui.toast(act, "Hapus pesan clan lewat admin panel."); }
        @Override public void pin(JSONObject m) { Ui.toast(act, "Sematan hanya untuk Global Chat."); }
    };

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

        replyBar = new ChatUi.ReplyBar(act);
        col.addView(replyBar, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        input = new EditText(act);
        input.setHint("Pesan untuk clan…");
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14);
        input.setMaxLines(4);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20000)});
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
        col.addView(MentionSuggest.attach(act, input), new LinearLayout.LayoutParams(-1, -2));
        col.addView(row);
        list.addView(Rows.note(act, "Memuat chat clan…"));
        return ChatBg.wrap(act, col);
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastSend < 1200) { Ui.toast(act, "Pelan-pelan ya."); return; }
        lastSend = now;
        String replyTo = replyBar.id();
        input.setText("");
        replyBar.clear();
        try {
            Net.post("/clanchat", new JSONObject().put("text", text).put("replyTo", replyTo), (res, err) -> {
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
            if (a != null && a.length() > 0) ClanUnread.seen(act, a.optJSONObject(a.length() - 1).optString("id"));
            boolean near = scroll.getChildAt(0).getBottom() - (scroll.getScrollY() + scroll.getHeight()) < Ui.dp(120);
            if (a == null || a.length() == 0) {
                shown.clear(); list.removeAllViews();
                list.addView(Rows.note(act, "Belum ada pesan. Sapa anggota clanmu!"));
                return;
            }
            java.util.ArrayList<JSONObject> msgs = new java.util.ArrayList<>();
            for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) msgs.add(o); }
            boolean changed = ChatUi.sync(list, shown, msgs, m -> ChatUi.row(act, m, menu));
            if (changed && (first || near)) {
                first = false;
                { Runnable dn = () -> scroll.fullScroll(View.FOCUS_DOWN); scroll.post(dn); scroll.postDelayed(dn, 250); scroll.postDelayed(dn, 800); }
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
