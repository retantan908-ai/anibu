package com.anibu.app;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


import java.util.HashMap;
import java.util.Map;

/** Global Chat: live Firestore messages, send box, staff can long-press to delete. */
final class ChatScreen extends Screen {
    private static final int MAX = 300;

    private ScrollView scroll;
    private LinearLayout list, inputHost;
    private EditText input;
    private LinearLayout clanBar;
    private long lastSend;
    private boolean firstFill = true;

    ChatScreen(MainActivity a) { super(a); }

    private final Runnable onChat = new Runnable() { @Override public void run() { renderList(); } };
    private final Runnable onSession = new Runnable() {
        @Override public void run() { renderInput(); renderList(); }
    };

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Global Chat", false));
        clanBar = new LinearLayout(act);
        clanBar.setPadding(Ui.dp(14), 0, Ui.dp(14), Ui.dp(4));
        col.addView(clanBar, new LinearLayout.LayoutParams(-1, -2));
        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(14), Ui.dp(4), Ui.dp(14), Ui.dp(8));
        scroll.addView(list, new FrameLayout.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        inputHost = new LinearLayout(act);
        inputHost.setOrientation(LinearLayout.VERTICAL);
        col.addView(inputHost, new LinearLayout.LayoutParams(-1, -2));
        renderInput();
        renderList();
        return col;
    }

    private String inputKey = "";

    private void renderInput() {
        String key = Session.loggedIn() + "/" + (Session.me != null && Session.me.banned);
        if (key.equals(inputKey) && inputHost.getChildCount() > 0) return; // keep the text being typed
        inputKey = key;
        inputHost.removeAllViews();
        inputHost.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        if (!Session.loggedIn()) {
            inputHost.addView(Rows.button(act, "Masuk untuk ikut ngobrol", new Runnable() {
                @Override public void run() { act.openLogin(); }
            }));
            return;
        }
        if (Session.me != null && Session.me.banned) {
            inputHost.addView(Rows.note(act, "Akunmu dibatasi dari chat oleh moderator."));
            return;
        }
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        input = new EditText(act);
        input.setHint("Tulis pesan…");
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14);
        input.setMaxLines(4);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX)});
        input.setBackground(Ui.round(0xCC1E1836, 22, 1, 0x665F4B91));
        input.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(10));
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout stk = new FrameLayout(act);
        stk.setBackground(Ui.circle(0xCC2A2144, 1, 0x665B4B78));
        stk.addView(new IconView(act, IconView.STAR, 0xFFFFD36B), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44));
        stp.leftMargin = Ui.dp(8);
        row.addView(stk, stp);
        stk.setOnClickListener(v -> StickerPicker.show(act, (Session.me != null && Session.me.premium) || Session.isStaff(), id -> {
            try {
                Net.post("/chat", new org.json.JSONObject().put("sticker", id), (res, err) -> {
                    if (err != null) Ui.toast(act, err); else ChatRepo.fetch();
                });
            } catch (Exception ignored) { }
        }));
        FrameLayout send = new FrameLayout(act);
        send.setBackground(Ui.circle(0xFF6A32DD, 1, 0xFFB99BFF));
        send.addView(new IconView(act, IconView.SEND, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Ui.dp(46), Ui.dp(46));
        sp.leftMargin = Ui.dp(8);
        row.addView(send, sp);
        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { send(); }
        });
        inputHost.addView(row);
    }

    private void send() {
        if (input == null || Session.me == null || !Session.available) return;
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastSend < 1500) { Ui.toast(act, "Pelan-pelan ya, jangan spam."); return; }
        lastSend = now;
        input.setText("");
        try {
            Net.post("/chat", new org.json.JSONObject().put("text", text), (res, err) -> {
                if (err != null) Ui.toast(act, "Pesan gagal dikirim: " + err);
                else ChatRepo.fetch();
            });
        } catch (Exception e) { Ui.toast(act, "Pesan gagal dikirim."); }
    }

    private void renderClanBar() {
        clanBar.removeAllViews();
        if (!Session.loggedIn() || Session.me == null) return;
        final String tag = Session.me.clanTag;
        LinearLayout pill = new LinearLayout(act);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8));
        pill.setBackground(Ui.round(0x663B2A7A, 16, 1, 0x887D5AB5));
        pill.addView(new IconView(act, IconView.TROPHY, 0xFFFFD36B), new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20)));
        TextView t = Ui.text(act, tag.isEmpty() ? "Kamu belum punya clan — gabung yuk" : "Chat Clan [" + tag + "]", 13, Color.WHITE, true);
        t.setPadding(Ui.dp(8), 0, 0, 0);
        pill.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        pill.addView(new IconView(act, IconView.CHEVRON, 0xFFD2C2F0), new LinearLayout.LayoutParams(Ui.dp(18), Ui.dp(18)));
        pill.setOnClickListener(v -> act.push(tag.isEmpty() ? new ClansScreen(act) : new ClanChatScreen(act)));
        clanBar.addView(pill, new LinearLayout.LayoutParams(-1, -2));
    }

    private void renderList() {
        if (list == null) return;
        renderClanBar();
        boolean nearBottom = scroll.getChildAt(0).getBottom() - (scroll.getScrollY() + scroll.getHeight()) < Ui.dp(120);
        list.removeAllViews();
        if (!Session.loggedIn()) {
            list.addView(Rows.note(act, "Masuk dulu untuk melihat dan mengirim pesan di Global Chat."));
            return;
        }
        if (!ChatRepo.error.isEmpty()) { list.addView(Rows.note(act, ChatRepo.error)); return; }
        if (ChatRepo.messages.isEmpty()) {
            list.addView(Rows.note(act, "Belum ada pesan. Jadi yang pertama menyapa!"));
            return;
        }
        String me = Session.uid();
        for (final ChatRepo.Msg m : ChatRepo.messages) {
            boolean mine = m.uid.equals(me);
            LinearLayout row = new LinearLayout(act);
            row.setGravity(mine ? Gravity.END : Gravity.START);
            if (!mine) {
                LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(40));
                ap.rightMargin = Ui.dp(8);
                ap.gravity = Gravity.TOP;
                AvatarView av = new AvatarView(act, 40).bindUid(m.uid, m.name);
                final long num = m.raw.optLong("numId");
                av.setOnClickListener(v -> { if (num > 0) act.push(new UserProfileScreen(act, num)); });
                row.addView(av, ap);
            }
            LinearLayout bubble = new LinearLayout(act);
            bubble.setOrientation(LinearLayout.VERTICAL);
            bubble.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8));
            bubble.setBackground(mine ? Ui.round(0xE04A2A9A, 16, 1, 0xFF8F5BFF) : Ui.glass(16, false));
            bubble.addView(NameTag.make(act, m.raw));
            if (!m.text.isEmpty()) {
                TextView body = Ui.text(act, m.text, 14, Color.WHITE, false);
                body.setMaxWidth(Ui.dp(250));
                bubble.addView(body);
            }
            if (!m.sticker.isEmpty()) {
                android.widget.ImageView st = new android.widget.ImageView(act);
                st.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                Remote.into(st, m.sticker, 320);
                bubble.addView(st, new LinearLayout.LayoutParams(Ui.dp(120), Ui.dp(120)));
            }
            TextView time = Ui.text(act, Ui.clock(m.time), 9.5f, 0xFFB8ADC9, false);
            time.setGravity(Gravity.END);
            time.setPadding(0, Ui.dp(3), 0, 0);
            bubble.addView(time);
            row.addView(bubble, new LinearLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(7);
            list.addView(row, lp);
            bubble.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    if (Session.isStaff()) confirmDelete(m);
                    else if (!mineMsg(m)) Reports.report(act, "chat", m.name + ": " + m.text);
                    return true;
                }
            });
        }
        if (firstFill || nearBottom) {
            firstFill = false;
            scroll.post(new Runnable() { @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); } });
        }
        if (act != null) ChatRepo.markSeen(act);
    }

    private static boolean mineMsg(ChatRepo.Msg m) { return m.uid.equals(Session.uid()); }

    private void confirmDelete(final ChatRepo.Msg m) {
        new AlertDialog.Builder(act).setTitle("Hapus pesan?")
                .setMessage(m.name + ": " + m.text)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Net.delete("/chat/" + m.id, (res, err) -> {
                            if (err != null) Ui.toast(act, "Gagal menghapus: " + err); else ChatRepo.fetch();
                        });
                    }
                }).show();
    }

    @Override void onShow() {
        ChatRepo.listen(onChat);
        Session.listen(onSession);
        renderInput();
        renderList();
        ChatRepo.markSeen(act);
        act.updateBadge();
    }

    @Override void onHide() {
        ChatRepo.unlisten(onChat);
        Session.unlisten(onSession);
    }
}
