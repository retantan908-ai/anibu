package com.anibu.app;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.text.InputFilter;
import android.text.Editable;
import android.text.TextWatcher;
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
    private static final int MAX = 20000;

    private ScrollView scroll;
    private LinearLayout list, inputHost;
    private EditText input;
    private LinearLayout clanBar;
    private LinearLayout animeSuggestions;
    private String lastAnimeQuery = "";
    private ChatUi.ReplyBar replyBar;
    private long lastSend;
    private boolean firstFill = true;

    ChatScreen(MainActivity a) { super(a); }

    private final Runnable onChat = new Runnable() { @Override public void run() { renderList(); ClanUnread.check(act, new Runnable() { @Override public void run() { renderClanBar(); } }); } };
    private final Runnable onSession = new Runnable() {
        @Override public void run() { renderInput(); renderList(); }
    };

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout topBar = Rows.topBar(act, "Global Chat", false);
        onlineView = Ui.text(act, "", 12.5f, 0xFFE0E0E0, true);
        onlineView.setGravity(Gravity.CENTER);
        onlineView.setPadding(Ui.dp(10), Ui.dp(5), Ui.dp(10), Ui.dp(5));
        onlineView.setBackground(Ui.round(0x66383838, 14, 1, 0x886F6F6F));
        onlineView.setVisibility(View.GONE);
        topBar.addView(onlineView, new LinearLayout.LayoutParams(-2, -2));
        col.addView(topBar);
        pinBar = new LinearLayout(act);
        pinBar.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8));
        pinBar.setBackground(Ui.glass(6, false));
        pinBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams pbp = new LinearLayout.LayoutParams(-1, -2);
        pbp.setMargins(Ui.dp(12), Ui.dp(4), Ui.dp(12), Ui.dp(4));
        col.addView(pinBar, pbp);
        loadPinned();
        LinearLayout gaBox = new LinearLayout(act);
        gaBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(gaBox, new LinearLayout.LayoutParams(-1, -2));
        Giveaway.attach(act, gaBox);
        clanBar = new LinearLayout(act);
        clanBar.setPadding(Ui.dp(14), 0, Ui.dp(14), Ui.dp(4));
        col.addView(clanBar, new LinearLayout.LayoutParams(-1, -2));
        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOnScrollChangeListener((View v, int x, int y, int oldX, int oldY) -> {
            if (y <= Ui.dp(36) && oldY > y) {
                int oldHeight = scroll.getChildAt(0) == null ? 0 : scroll.getChildAt(0).getHeight();
                int oldScrollY = scroll.getScrollY();
                if (ChatRepo.loadOlder()) {
                    preserveScrollAfterOlder = true;
                    previousScrollY = oldScrollY;
                    previousContentHeight = oldHeight;
                }
            }
        });
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(14), Ui.dp(4), Ui.dp(14), Ui.dp(8));
        scroll.addView(list, new FrameLayout.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        replyBar = new ChatUi.ReplyBar(act);
        col.addView(replyBar, new LinearLayout.LayoutParams(-1, -2));
        inputHost = new LinearLayout(act);
        inputHost.setOrientation(LinearLayout.VERTICAL);
        col.addView(inputHost, new LinearLayout.LayoutParams(-1, -2));
        renderInput();
        renderList();
        return ChatBg.wrap(act, col);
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
        input.setBackground(Ui.round(0xCC1D1D1D, 22, 1, 0x66595959));
        input.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(10));
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout plus = new FrameLayout(act);
        plus.setBackground(Ui.circle(0xCC282828, 1, 0x66555555));
        TextView pl = Ui.text(act, "+", 24, 0xFFD4D4D4, true);
        pl.setGravity(Gravity.CENTER);
        plus.addView(pl, new FrameLayout.LayoutParams(-1, -1));
        plus.setOnClickListener(v -> Giveaway.plusMenu(act));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44));
        plp.leftMargin = Ui.dp(8);
        row.addView(plus, plp);
        if (Session.isAdmin()) {
            FrameLayout cam = new FrameLayout(act);
            cam.setBackground(Ui.circle(0xCC282828, 1, 0x66555555));
            TextView ct = Ui.text(act, "📷", 18, Color.WHITE, false);
            ct.setGravity(Gravity.CENTER);
            cam.addView(ct, new FrameLayout.LayoutParams(-1, -1));
            cam.setOnClickListener(v -> Upload.pickImage(act, uri -> {
                Ui.toast(act, "Mengunggah foto…");
                Net.uploadFile(act, uri, "poster", null, (res, err) -> {
                    if (err != null) { Ui.toast(act, err); return; }
                    try {
                        Net.post("/chat", new org.json.JSONObject().put("image", res.optString("url")), (r2, e2) -> {
                            if (e2 != null) Ui.toast(act, e2); else ChatRepo.fetch();
                        });
                    } catch (Exception ignored) { }
                });
            }));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(44));
            cp.leftMargin = Ui.dp(8);
            row.addView(cam, cp);
        }
        FrameLayout stk = new FrameLayout(act);
        stk.setBackground(Ui.circle(0xCC282828, 1, 0x66555555));
        stk.addView(new IconView(act, IconView.STAR, 0xFFD4D4D4), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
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
        send.setBackground(Ui.circle(0xFF565656, 1, 0xFFAFAFAF));
        send.addView(new IconView(act, IconView.SEND, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Ui.dp(46), Ui.dp(46));
        sp.leftMargin = Ui.dp(8);
        row.addView(send, sp);
        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { send(); }
        });
        animeSuggestions = new LinearLayout(act);
        animeSuggestions.setOrientation(LinearLayout.VERTICAL);
        animeSuggestions.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
        animeSuggestions.setBackground(Ui.round(0xEE1F1F1F, 14, 1, 0x66595959));
        animeSuggestions.setVisibility(View.GONE);
        inputHost.addView(animeSuggestions, new LinearLayout.LayoutParams(-1, -2));
        inputHost.addView(MentionSuggest.attach(act, input), new LinearLayout.LayoutParams(-1, -2));
        inputHost.addView(row);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                suggestAnime(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable e) { }
        });
    }

    private void suggestAnime(String value) {
        if (animeSuggestions == null) return;
        int hash = value.lastIndexOf('#');
        if (hash < 0 || (hash > 0 && !Character.isWhitespace(value.charAt(hash - 1)))) {
            animeSuggestions.setVisibility(View.GONE);
            lastAnimeQuery = "";
            return;
        }
        String query = value.substring(hash + 1).trim();
        if (query.startsWith("anime:")) { animeSuggestions.setVisibility(View.GONE); return; }
        if (query.length() < 2 || query.contains(" ")) {
            animeSuggestions.setVisibility(View.GONE);
            lastAnimeQuery = "";
            return;
        }
        if (query.equals(lastAnimeQuery)) return;
        lastAnimeQuery = query;
        Catalog.searchRemote(query, results -> {
            if (input == null || !input.getText().toString().equals(value)) return;
            animeSuggestions.removeAllViews();
            int count = Math.min(5, results.size());
            for (int i = 0; i < count; i++) {
                final Anime anime = results.get(i);
                TextView item = Ui.text(act, "🎬  " + anime.title, 13, Color.WHITE, true);
                item.setPadding(Ui.dp(10), Ui.dp(9), Ui.dp(10), Ui.dp(9));
                animeSuggestions.addView(item, new LinearLayout.LayoutParams(-1, -2));
                item.setOnClickListener(v -> {
                    String current = input.getText().toString();
                    int at = current.lastIndexOf('#');
                    if (at < 0) return;
                    String tag = "#anime:" + anime.slug;
                    input.setText(current.substring(0, at) + tag + " ");
                    input.setSelection(input.length());
                    animeSuggestions.setVisibility(View.GONE);
                    lastAnimeQuery = "";
                });
            }
            if (count == 0) {
                TextView empty = Ui.text(act, "Anime tidak ditemukan", 12, Ui.MUTED, false);
                empty.setPadding(Ui.dp(10), Ui.dp(8), Ui.dp(10), Ui.dp(8));
                animeSuggestions.addView(empty);
            }
            animeSuggestions.setVisibility(View.VISIBLE);
        });
    }

    private void send() {
        if (input == null || Session.me == null || !Session.available) return;
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastSend < 1500) { Ui.toast(act, "Pelan-pelan ya, jangan spam."); return; }
        lastSend = now;
        String replyTo = replyBar.id();
        input.setText("");
        replyBar.clear();
        try {
            Net.post("/chat", new org.json.JSONObject().put("text", text).put("replyTo", replyTo), (res, err) -> {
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
        pill.setBackground(Ui.round(0x66383838, 16, 1, 0x886F6F6F));
        pill.addView(new IconView(act, IconView.TROPHY, 0xFFD4D4D4), new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20)));
        TextView t = Ui.text(act, tag.isEmpty() ? "Kamu belum punya clan — gabung yuk" : "Chat Clan [" + tag + "]", 13, Color.WHITE, true);
        t.setPadding(Ui.dp(8), 0, 0, 0);
        pill.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (ClanUnread.has) {
            TextView nb = Ui.text(act, "BARU", 10.5f, Color.WHITE, true);
            nb.setGravity(Gravity.CENTER);
            nb.setPadding(Ui.dp(8), Ui.dp(2), Ui.dp(8), Ui.dp(2));
            nb.setBackground(Ui.round(0xFFE53935, 10, 0, 0));
            LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-2, -2);
            nl.rightMargin = Ui.dp(8);
            pill.addView(nb, nl);
        }
        pill.addView(new IconView(act, IconView.CHEVRON, 0xFFCCCCCC), new LinearLayout.LayoutParams(Ui.dp(18), Ui.dp(18)));
        pill.setOnClickListener(v -> act.push(tag.isEmpty() ? new ClansScreen(act) : new ClanChatScreen(act)));
        clanBar.addView(pill, new LinearLayout.LayoutParams(-1, -2));
    }

    private final java.util.ArrayList<String> shown = new java.util.ArrayList<>();
    private boolean preserveScrollAfterOlder;
    private int previousScrollY;
    private int previousContentHeight;
    private final ChatUi.Menu menu = new ChatUi.Menu() {
        @Override public void reply(org.json.JSONObject m) { replyBar.set(m); if (input != null) input.requestFocus(); }
        @Override public void delete(org.json.JSONObject m) { confirmDelete(m); }
        @Override public void pin(org.json.JSONObject m) {
            org.json.JSONObject body = new org.json.JSONObject();
            try { body.put("id", m.optString("id")); } catch (org.json.JSONException ignored) { return; }
            Net.post("/chat/pin", body, (res, err) -> {
                if (err != null) { Ui.toast(act, err); return; }
                Ui.toast(act, "Pesan disematkan. Semua orang dapat notifikasi.");
                loadPinned();
            });
        }
    };
    private LinearLayout pinBar;
    private TextView onlineView;
    private final android.os.Handler onlineHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean onlineOn;
    private final Runnable onlineTick = new Runnable() {
        @Override public void run() {
            if (!onlineOn) return;
            Net.get("/online", (res, err) -> {
                if (res == null || onlineView == null) return;
                onlineView.setText("● " + res.optInt("count") + " online");
                onlineView.setVisibility(View.VISIBLE);
            });
            onlineHandler.postDelayed(this, 8000);
        }
    };
    private void loadPinned() {
        if (pinBar == null) return;
        Net.get("/chat/pinned", (res, err) -> {
            pinBar.removeAllViews();
            org.json.JSONObject p = res == null ? null : res.optJSONObject("pinned");
            if (p == null) { pinBar.setVisibility(View.GONE); return; }
            pinBar.setVisibility(View.VISIBLE);
            TextView t = Ui.text(act, "📌 " + p.optString("name") + ": " + p.optString("text"), 12.5f, android.graphics.Color.WHITE, true);
            t.setMaxLines(2);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            pinBar.setGravity(android.view.Gravity.CENTER_VERTICAL);
            pinBar.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            if (!Session.role.isEmpty()) {
                TextView x = Ui.text(act, "✕", 16, android.graphics.Color.WHITE, true);
                x.setPadding(Ui.dp(14), Ui.dp(4), Ui.dp(6), Ui.dp(4));
                x.setOnClickListener(v -> new AlertDialog.Builder(act).setTitle("Hapus pesan tersemat?").setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus", (d, w) -> Net.delete("/chat/pin", (r2, e2) -> loadPinned())).show());
                pinBar.addView(x);
            }
            pinBar.setOnLongClickListener(v -> {
                if (Session.role.isEmpty()) return false;
                new AlertDialog.Builder(act).setTitle("Lepas sematan?").setNegativeButton("Batal", null)
                        .setPositiveButton("Lepas", (d, w) -> Net.delete("/chat/pin", (r2, e2) -> loadPinned())).show();
                return true;
            });
        });
    }

    private String viewUid = "";

    private void renderList() {
        if (list == null) return;
        renderClanBar();
        if (!viewUid.equals(Session.uid())) { viewUid = Session.uid(); shown.clear(); list.removeAllViews(); replyBar.clear(); }
        boolean nearBottom = scroll.getChildAt(0).getBottom() - (scroll.getScrollY() + scroll.getHeight()) < Ui.dp(120);
        if (!Session.loggedIn()) {
            shown.clear(); list.removeAllViews();
            list.addView(Rows.note(act, "Masuk dulu untuk melihat dan mengirim pesan di Global Chat."));
            return;
        }
        if (!ChatRepo.error.isEmpty()) { shown.clear(); list.removeAllViews(); list.addView(Rows.note(act, ChatRepo.error)); return; }
        if (ChatRepo.messages.isEmpty()) {
            shown.clear(); list.removeAllViews();
            list.addView(Rows.note(act, "Belum ada pesan. Jadi yang pertama menyapa!"));
            return;
        }
        boolean changed = ChatUi.sync(list, shown, ChatRepo.raws, m -> ChatUi.row(act, m, menu));
        if (changed && preserveScrollAfterOlder) {
            preserveScrollAfterOlder = false;
            scroll.post(() -> {
                int newHeight = scroll.getChildAt(0) == null ? 0 : scroll.getChildAt(0).getHeight();
                scroll.scrollTo(0, Math.max(0, previousScrollY + newHeight - previousContentHeight));
            });
        } else if (changed && (firstFill || nearBottom)) {
            firstFill = false;
            final Runnable down = new Runnable() { @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); } };
            scroll.post(down); scroll.postDelayed(down, 250); scroll.postDelayed(down, 800);
        }
        if (act != null) ChatRepo.markSeen(act);
    }

    private static boolean mineMsg(ChatRepo.Msg m) { return m.uid.equals(Session.uid()); }

    private void confirmDelete(final org.json.JSONObject m) {
        new AlertDialog.Builder(act).setTitle("Hapus pesan?")
                .setMessage(m.optString("name") + ": " + m.optString("text"))
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Net.delete("/chat/" + m.optString("id"), (res, err) -> {
                            if (err != null) Ui.toast(act, "Gagal menghapus: " + err); else ChatRepo.fetch();
                        });
                    }
                }).show();
    }

    @Override void onShow() {
        onlineOn = true; onlineHandler.removeCallbacks(onlineTick); onlineHandler.post(onlineTick);
        loadPinned();
        ChatRepo.listen(onChat);
        Session.listen(onSession);
        renderInput();
        renderList();
        ChatRepo.markSeen(act);
        act.updateBadge();
    }

    @Override void onHide() {
        onlineOn = false; onlineHandler.removeCallbacks(onlineTick);
        ChatRepo.unlisten(onChat);
        Session.unlisten(onSession);
    }
}
