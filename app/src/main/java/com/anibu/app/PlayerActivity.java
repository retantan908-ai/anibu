package com.anibu.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;


import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * Episode player. Direct streams (m3u8/mp4/mpd) go to ExoPlayer; everything else is an embed page
 * shown in a WebView. If a server fails the next one is tried automatically.
 */
@UnstableApi
public class PlayerActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<String[]> links = new ArrayList<>(); // {name, url}

    private ExoPlayer player;
    private PlayerView playerView;
    private WebView webView;
    private FrameLayout stage;
    private LinearLayout root, topBar, serverRow, episodeBox, optionsRow;
    private Switch autoNextSwitch, autoSkipSwitch;
    private int episodeShown = 60;
    private boolean introSkipped, outroSkipped;
    private ScrollView panel;
    private TextView status, heading;
    private View customView;
    private WebChromeClient.CustomViewCallback customCb;
    private Runnable watchdog;
    private Runnable embedMonitor;
    private String watchSessionId = "";
    private boolean watchSessionStarting;
    private int watchGeneration;
    private Comments comments;
    private TextView hud;

    private String[] slugs = new String[0], titles = new String[0];
    private int index, active = -1, loadToken;
    private String animeSlug = "", animeTitle = "", animePoster = "";
    private boolean viewed, forcedLandscape;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Theme.init(this);
        Ui.edgeToEdge(this);
        Session.start(this);
        Intent in = getIntent();
        String[] s = in.getStringArrayExtra("slugs");
        String[] t = in.getStringArrayExtra("titles");
        if (s != null) slugs = s;
        if (t != null) titles = t;
        // older callers passed a single episode
        if (slugs.length == 0 && in.getStringExtra("slug") != null) {
            slugs = new String[]{in.getStringExtra("slug")};
            titles = new String[]{in.getStringExtra("title") == null ? "Episode" : in.getStringExtra("title")};
        }
        index = Math.max(0, Math.min(in.getIntExtra("index", 0), Math.max(0, slugs.length - 1)));
        if (in.getStringExtra("nobarRoom") != null) { nobarRoom = in.getStringExtra("nobarRoom"); nobarActive = nobarRoom; handler.post(nobarLoop); }
        if (in.getStringExtra("animeSlug") != null) animeSlug = in.getStringExtra("animeSlug");
        if (in.getStringExtra("animeTitle") != null) animeTitle = in.getStringExtra("animeTitle");
        if (in.getStringExtra("animePoster") != null) animePoster = in.getStringExtra("animePoster");

        buildUi();
        applyLayout();
        String directUrl = in.getStringExtra("direct_stream_url");
        if (directUrl != null && (directUrl.startsWith("https://") || directUrl.startsWith("http://"))) {
            animeTitle = in.getStringExtra("direct_stream_title") == null ? "PineDrama" : in.getStringExtra("direct_stream_title");
            animeSlug = in.getStringExtra("direct_stream_slug") == null ? "pinedrama" : in.getStringExtra("direct_stream_slug");
            animePoster = in.getStringExtra("direct_stream_poster") == null ? "" : in.getStringExtra("direct_stream_poster");
            slugs = new String[]{animeSlug};
            titles = new String[]{animeTitle};
            heading.setText(animeTitle);
            links.clear();
            links.add(new String[]{"PineDrama", directUrl});
            renderServers();
            renderEpisodes();
            setStatus("Menyiapkan pemutar NexaStream…");
            playSource(0);
            return;
        }
        if (slugs.length == 0) { setStatus("Episode tidak ditemukan."); return; }
        loadEpisode(index);
    }

    // -------------------------------------------------------------------- ui

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        Ui.applyInsets(root, 0, 0, 0, 0, null);

        topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Ui.PANEL);
        topBar.setPadding(Ui.dp(14), Ui.dp(8), Ui.dp(14), Ui.dp(8));
        FrameLayout back = new FrameLayout(this);
        back.setBackground(Ui.round(Ui.PANEL_2, 14, 0, 0));
        back.addView(new IconView(this, IconView.BACK, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        topBar.addView(back, new LinearLayout.LayoutParams(Ui.dp(42), Ui.dp(42)));
        heading = Ui.text(this, "", 15, Color.WHITE, true);
        heading.setMaxLines(2);
        heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heading.setPadding(Ui.dp(12), 0, 0, 0);
        topBar.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        TextView lapor = Ui.text(this, "⚠ Lapor", 12, 0xFFFFC25A, true);
        lapor.setPadding(Ui.dp(10), Ui.dp(6), Ui.dp(10), Ui.dp(6));
        lapor.setOnClickListener(v -> reportVideo());
        topBar.addView(lapor);
        root.addView(topBar);

        stage = new FrameLayout(this) {
            float dx0, dy0, lastY; int mode; // 0 none, 1 brightness, 2 volume, -1 ignore
            final android.view.GestureDetector tapDet = new android.view.GestureDetector(PlayerActivity.this, new android.view.GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDoubleTap(android.view.MotionEvent ev) {
                    if (player == null) return false;
                    boolean fwd = ev.getX() > getWidth() / 2f;
                    long dur = player.getDuration();
                    final int sk = VideoPrefs.seek(PlayerActivity.this);
                    long t = player.getCurrentPosition() + (fwd ? sk * 1000L : -sk * 1000L);
                    t = Math.max(0, dur > 0 ? Math.min(t, dur) : t);
                    player.seekTo(t);
                    hud.setText(fwd ? "+" + sk + " dtk ▶▶" : "◀◀ -" + sk + " dtk");
                    hud.setVisibility(View.VISIBLE);
                    hud.removeCallbacks(hideHud);
                    hud.postDelayed(hideHud, 700);
                    return true;
                }
            });
            final Runnable hideHud = new Runnable() { @Override public void run() { hud.setVisibility(View.GONE); } };
            @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e) {
                tapDet.onTouchEvent(e);
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN: dx0 = e.getX(); dy0 = e.getY(); lastY = dy0; mode = 0; break;
                    case android.view.MotionEvent.ACTION_MOVE:
                        if (mode == 0 && e.getPointerCount() == 1) {
                            float dx = e.getX() - dx0, dy = e.getY() - dy0, slop = Ui.dp(16);
                            if (Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx) * 1.5f) { mode = dx0 < getWidth() / 2f ? 1 : 2; lastY = e.getY(); return true; }
                        }
                        break;
                }
                return false;
            }
            @Override public boolean onTouchEvent(android.view.MotionEvent e) {
                if (mode > 0) {
                    if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) {
                        float d = (lastY - e.getY()) / Math.max(1, getHeight()); lastY = e.getY();
                        adjust(mode, d * 1.4f);
                    } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP || e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) {
                        mode = 0; hud.postDelayed(new Runnable() { @Override public void run() { hud.setVisibility(View.GONE); } }, 700);
                    }
                    return true;
                }
                return super.onTouchEvent(e);
            }
        };
        stage.setBackgroundColor(Color.BLACK);
        playerView = new PlayerView(this);
        playerView.setUseController(true);
        playerView.setKeepScreenOn(true);
        playerView.setFullscreenButtonClickListener(new PlayerView.FullscreenButtonClickListener() {
            @Override public void onFullscreenButtonClick(boolean isFullscreen) {
                forcedLandscape = isFullscreen;
                setRequestedOrientation(isFullscreen ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            }
        });
        stage.addView(playerView, new FrameLayout.LayoutParams(-1, -1));
        hud = Ui.text(this, "", 15, Color.WHITE, true);
        hud.setPadding(Ui.dp(14), Ui.dp(8), Ui.dp(14), Ui.dp(8));
        hud.setBackground(Ui.round(0xE6091222, 16, 1, 0x505CBFDA));
        hud.setVisibility(View.GONE);
        stage.addView(hud, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        TextView gear = Ui.text(this, "⚙", 20, Color.WHITE, true);
        gear.setGravity(Gravity.CENTER);
        gear.setBackground(Ui.round(0xCF091222, 14, 1, 0x505CBFDA));
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(Ui.dp(40), Ui.dp(40), Gravity.TOP | Gravity.END);
        gp.topMargin = Ui.dp(8); gp.rightMargin = Ui.dp(8);
        stage.addView(gear, gp);
        gearView = gear;
        gear.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showSettings(); } });
        root.addView(stage, new LinearLayout.LayoutParams(-1, Ui.dp(220)));

        status = Ui.text(this, "Memuat server video…", 12.5f, 0xFFD4D4D4, false);
        status.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), Ui.dp(8));
        root.addView(status);

        optionsRow = new LinearLayout(this);
        optionsRow.setGravity(Gravity.CENTER_VERTICAL);
        optionsRow.setPadding(Ui.dp(14), Ui.dp(4), Ui.dp(14), Ui.dp(8));
        android.content.SharedPreferences playbackPrefs = getSharedPreferences("anibu_playback", MODE_PRIVATE);
        autoNextSwitch = new Switch(this);
        autoNextSwitch.setText("Auto skip episode");
        autoNextSwitch.setTextColor(Color.WHITE);
        autoNextSwitch.setTextSize(12);
        autoNextSwitch.setChecked(playbackPrefs.getBoolean("autoNext", true));
        autoNextSwitch.setOnCheckedChangeListener((button, checked) -> playbackPrefs.edit().putBoolean("autoNext", checked).apply());
        optionsRow.addView(autoNextSwitch, new LinearLayout.LayoutParams(0, -2, 1));
        autoSkipSwitch = new Switch(this);
        autoSkipSwitch.setText("Intro/outro (Beta)");
        autoSkipSwitch.setTextColor(0xFFD4D4D4);
        autoSkipSwitch.setTextSize(12);
        autoSkipSwitch.setChecked(playbackPrefs.getBoolean("autoSkip", false));
        autoSkipSwitch.setOnCheckedChangeListener((button, checked) -> {
            playbackPrefs.edit().putBoolean("autoSkip", checked).apply();
            if (checked) startSkipTicker(); else handler.removeCallbacks(skipTicker);
        });
        optionsRow.addView(autoSkipSwitch, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(optionsRow, new LinearLayout.LayoutParams(-1, -2));

        panel = new ScrollView(this);
        panel.setVerticalScrollBarEnabled(false);
        LinearLayout pc = new LinearLayout(this);
        pc.setOrientation(LinearLayout.VERTICAL);
        pc.setPadding(Ui.dp(16), 0, Ui.dp(16), Ui.dp(20));
        panel.addView(pc);
        root.addView(panel, new LinearLayout.LayoutParams(-1, 0, 1));

        serverRow = new LinearLayout(this);

        pc.addView(Ui.text(this, "EPISODE", 12, 0xFFD4D4D4, true));
        Rows.gap(pc, 8);
        episodeBox = new LinearLayout(this);
        episodeBox.setOrientation(LinearLayout.VERTICAL);
        pc.addView(episodeBox);
        Rows.gap(pc, 16);
        comments = new Comments(this, pc);
        comments.setAnime(animeSlug, animeTitle, animePoster);
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        applyLayout();
    }

    private void applyLayout() {
        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        topBar.setVisibility(land ? View.GONE : View.VISIBLE);
        status.setVisibility(land ? View.GONE : View.VISIBLE);
        boolean nb = chatBox != null;
        optionsRow.setVisibility(land ? View.GONE : (nb && !showEpisodes ? View.GONE : View.VISIBLE));
        panel.setVisibility(land ? View.GONE : (nb && !showEpisodes ? View.GONE : View.VISIBLE));
        if (nb) chatBox.setVisibility(land || showEpisodes ? View.GONE : View.VISIBLE);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) stage.getLayoutParams();
        if (land) {
            lp.height = 0;
            lp.weight = 1;
        } else {
            int w = getResources().getDisplayMetrics().widthPixels;
            lp.height = Math.round(w * 9f / 16f);
            lp.weight = 0;
        }
        stage.setLayoutParams(lp);
        Ui.immersive(this, land);
    }

    private void adjust(int mode, float d) {
        if (mode == 1) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            float cur = lp.screenBrightness < 0 ? 0.5f : lp.screenBrightness;
            float v = Math.max(0.02f, Math.min(1f, cur + d));
            lp.screenBrightness = v; getWindow().setAttributes(lp);
            hud.setText("☀  Kecerahan " + Math.round(v * 100) + "%");
        } else {
            android.media.AudioManager am = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
            int max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
            volAcc += d * max;
            int cur = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC);
            int nv = Math.max(0, Math.min(max, Math.round(cur + volAcc)));
            if (nv != cur) { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, nv, 0); volAcc = 0; }
            hud.setText("🔊  Volume " + Math.round(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) * 100f / max) + "%");
        }
        hud.setVisibility(View.VISIBLE);
    }
    private float volAcc;

    /** Server and resolution live together in this settings list. */
    private void startNobar() {
        if (!Session.loggedIn()) { Ui.toast(this, "Masuk dulu."); return; }
        if (animeSlug.isEmpty()) { Ui.toast(this, "Nobar hanya untuk anime dari katalog."); return; }
        try {
            JSONObject an = new JSONObject().put("slug", animeSlug).put("title", animeTitle).put("poster", animePoster)
                    .put("ep", index >= 0 && index < slugs.length ? slugs[index] : "").put("epTitle", index < titles.length ? titles[index] : "");
            Net.post("/rooms", new JSONObject().put("kind", "nobar").put("name", "Nobar " + animeTitle).put("anime", an), (res, err) -> {
                if (err != null) { Ui.toast(this, err); return; }
                nobarRoom = res.optString("id");
                nobarActive = nobarRoom;
                handler.post(nobarLoop);
                applyLayout();
                Ui.toast(this, "Room nobar dibuat. Teman bisa gabung dari menu Voice Room & Nobar.");
            });
        } catch (Exception e) { Ui.toast(this, "Gagal membuat nobar."); }
    }

    // ---- nobar: video + chat jadi satu layar (mode kecil); chat hilang saat mode full/landscape
    private LinearLayout chatBox, chatList; private ScrollView chatScroll; private int chatSig; private boolean showEpisodes;
    private TextView pill(String t, final Runnable r) {
        TextView v = Ui.text(this, t, 12, Color.WHITE, true);
        v.setPadding(Ui.dp(12), Ui.dp(7), Ui.dp(12), Ui.dp(7));
        v.setBackground(Ui.round(0xFF2A2A2A, 16, 1, 0x88666666));
        v.setOnClickListener(x -> r.run());
        return v;
    }
    private void ensureChat() {
        if (chatBox != null || root == null) return;
        chatBox = new LinearLayout(this);
        chatBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(14), Ui.dp(6));
        head.addView(Ui.text(this, "● LIVE", 12.5f, 0xFFFF5A5A, true));
        TextView who = Ui.text(this, "  Nobar bareng teman", 12, Ui.MUTED, false);
        head.addView(who, new LinearLayout.LayoutParams(0, -2, 1));
        TextView swap = pill("Ganti ▾", () -> { showEpisodes = !showEpisodes; applyLayout(); });
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
        sl.leftMargin = Ui.dp(8);
        head.addView(swap, sl);
        closeBtn = pill("Tutup", this::closeNobarDialog);
        closeBtn.setVisibility(nobarIsHost ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
        cl.leftMargin = Ui.dp(8);
        head.addView(closeBtn, cl);
        chatBox.addView(head);
        chatScroll = new ScrollView(this);
        chatScroll.setVerticalScrollBarEnabled(false);
        chatList = new LinearLayout(this);
        chatList.setOrientation(LinearLayout.VERTICAL);
        chatList.setPadding(Ui.dp(12), Ui.dp(4), Ui.dp(12), Ui.dp(8));
        chatScroll.addView(chatList, new android.view.ViewGroup.LayoutParams(-1, -2));
        chatBox.addView(chatScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(12), Ui.dp(10));
        final android.widget.EditText in = new android.widget.EditText(this);
        in.setHint("Tulis pesan"); in.setTextSize(14); in.setSingleLine(true);
        in.setTextColor(Color.WHITE); in.setHintTextColor(0xFF8A8A8A);
        in.setBackground(Ui.round(0xFF1B1B1B, 24, 1, 0x66585858));
        in.setPadding(Ui.dp(16), 0, Ui.dp(16), 0);
        row.addView(in, new LinearLayout.LayoutParams(0, Ui.dp(46), 1));
        TextView send = Ui.text(this, "➤", 18, Color.WHITE, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.primary(14));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Ui.dp(46), Ui.dp(46));
        sp.leftMargin = Ui.dp(8);
        row.addView(send, sp);
        send.setOnClickListener(v -> {
            String t = in.getText().toString().trim();
            if (t.isEmpty() || nobarRoom.isEmpty()) return;
            in.setText("");
            try { Net.post("/rooms/" + nobarRoom + "/chat", new JSONObject().put("text", t), (r, e) -> { if (e != null) Ui.toast(this, e); else pollChat(); }); } catch (Exception ignored) { }
        });
        chatBox.addView(row);
        root.addView(chatBox, Math.min(root.getChildCount(), root.indexOfChild(stage) + 1), new LinearLayout.LayoutParams(-1, 0, 1));
        applyLayout();
    }

    private void pollChat() {
        if (nobarRoom.isEmpty()) return;
        ensureChat();
        Net.get("/rooms/" + nobarRoom + "/chat", (r, e) -> {
            if (r == null || chatList == null) return;
            org.json.JSONArray a = r.optJSONArray("chat");
            if (a == null || a.length() == 0) return;
            int sig = a.length() * 31 + (int) a.optJSONObject(a.length() - 1).optLong("id");
            if (sig == chatSig) return;
            chatSig = sig;
            chatList.removeAllViews();
            String me = Session.uid();
            java.text.SimpleDateFormat tf = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
            for (int i = 0; i < a.length(); i++) {
                JSONObject m = a.optJSONObject(i);
                if (m == null) continue;
                boolean mine = !me.isEmpty() && me.equals(m.optString("uid"));
                LinearLayout b = new LinearLayout(this);
                b.setOrientation(LinearLayout.VERTICAL);
                b.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(6));
                b.setBackground(Ui.round(mine ? Ui.PURPLE_DEEP : Ui.PANEL_2, 16, 0, 0));
                if (!mine) b.addView(Ui.text(this, m.optString("name"), 11, 0xFF8FD8FF, true));
                b.addView(Ui.text(this, m.optString("text"), 14, mine ? Color.BLACK : Color.WHITE, false));
                TextView tm = Ui.text(this, tf.format(new java.util.Date(m.optLong("t"))), 10, mine ? 0xAA000000 : 0xFF8A8A8A, false);
                tm.setGravity(Gravity.END);
                b.addView(tm);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.gravity = mine ? Gravity.END : Gravity.START;
                lp.bottomMargin = Ui.dp(6);
                lp.leftMargin = mine ? Ui.dp(60) : 0;
                lp.rightMargin = mine ? 0 : Ui.dp(60);
                chatList.addView(b, lp);
            }
            chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
        });
    }

    // ---- nobar: host publishes position, everyone else follows. The server keeps extrapolating the position
    // while the room is empty, so coming back resumes mid-episode; the video only stops when the room is closed.
    private String nobarRoom = "";
    static volatile String nobarActive = "";
    private boolean nobarSynced, nobarIsHost, nobarGone;
    private String lastFollowEp = "";
    private TextView closeBtn;

    private void nobarApply(JSONObject pl, long now, boolean first) {
        if (pl == null || player == null) return;
        double target = pl.optDouble("pos") + (pl.optBoolean("playing") ? (now - pl.optLong("at")) / 1000.0 : 0);
        double cur = player.getCurrentPosition() / 1000.0;
        if (Math.abs(cur - target) > (first ? 2 : 6)) player.seekTo((long) (Math.max(0, target) * 1000));
        boolean want = pl.optBoolean("playing");
        if (want != player.getPlayWhenReady()) player.setPlayWhenReady(want);
    }

    private final Runnable nobarLoop = new Runnable() {
        @Override public void run() {
            if (nobarRoom.isEmpty() || nobarGone) return;
            pollChat();
            JSONObject body = new JSONObject();
            try {
                if (nobarSynced && nobarIsHost && !stopped && player != null) {
                    JSONObject pl = new JSONObject().put("pos", player.getCurrentPosition() / 1000.0).put("playing", player.getPlayWhenReady())
                            .put("ep", index >= 0 && index < slugs.length ? slugs[index] : "").put("epTitle", index < titles.length ? titles[index] : "");
                    body.put("play", pl);
                    VoiceRoomActivity.playState = pl.toString();
                }
            } catch (Exception ignored) { }
            Net.post("/rooms/" + nobarRoom + "/sync", body, (r, e) -> {
                if (isFinishing()) return;
                if (e != null) {
                    if (e.contains("ditutup") || e.contains("dikeluarkan") || e.contains("tidak ada")) { nobarGone = true; Ui.toast(PlayerActivity.this, e); finish(); }
                    return;
                }
                if (r == null) return;
                JSONObject room = r.optJSONObject("room");
                if (room == null) { nobarGone = true; Ui.toast(PlayerActivity.this, "Room nobar ditutup."); finish(); return; }
                nobarIsHost = r.optBoolean("isHost");
                if (closeBtn != null) closeBtn.setVisibility(nobarIsHost ? View.VISIBLE : View.GONE);
                JSONObject pl = room.optJSONObject("play");
                if (!nobarSynced) {
                    if (player == null) return;
                    nobarSynced = true;
                    if (!nobarIsHost || pl != null) nobarApply(pl, r.optLong("now"), true);
                    return;
                }
                if (nobarIsHost || stopped || player == null || pl == null) return;
                String ep = pl.optString("ep");
                if (!ep.isEmpty() && !ep.equals(lastFollowEp) && !(index >= 0 && index < slugs.length && slugs[index].equals(ep))) {
                    lastFollowEp = ep;
                    int at = -1;
                    for (int k = 0; k < slugs.length; k++) if (slugs[k].equals(ep)) at = k;
                    if (at < 0) { slugs = new String[]{ep}; titles = new String[]{pl.optString("epTitle", "Episode")}; at = 0; }
                    index = at;
                    nobarSynced = false;
                    loadEpisode(index);
                    return;
                }
                nobarApply(pl, r.optLong("now"), false);
            });
            handler.postDelayed(this, 2000);
        }
    };

    private void closeNobarDialog() {
        new android.app.AlertDialog.Builder(this).setTitle("Tutup room nobar?")
                .setMessage("Video berhenti untuk semua orang.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Tutup room", (d, w) -> {
                    Net.delete("/rooms/" + nobarRoom, (r, e) -> { });
                    nobarGone = true;
                    finish();
                }).show();
    }

    private void showSettings() {
        if (links.isEmpty()) { Ui.toast(this, "Server belum dimuat."); return; }
        String[] names = new String[links.size()];
        for (int i = 0; i < names.length; i++) names[i] = links.get(i)[0];
        new android.app.AlertDialog.Builder(this).setTitle("Pengaturan: server / resolusi")
                .setSingleChoiceItems(names, active, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) { d.dismiss(); if (which != active) playSource(which); }
                }).setNeutralButton(nobarRoom.isEmpty() ? "🍿 Nobar bareng teman" : "Nobar aktif", (d, w) -> { if (nobarRoom.isEmpty()) startNobar(); })
                .setNegativeButton("Tutup", null).show();
    }

    private void reportVideo() {
        if (!Session.loggedIn()) { Ui.toast(this, "Masuk dulu untuk melapor."); return; }
        final String[] reasons = {"Video tidak bisa diputar", "Video terus buffering / patah-patah", "Suara tidak ada / tidak sinkron", "Episode salah / tidak sesuai", "Subtitle bermasalah"};
        final String target = currentTitle() + " [" + (index >= 0 && index < slugs.length ? slugs[index] : "") + "]" + (active >= 0 && active < links.size() ? " server: " + links.get(active)[0] : "");
        new android.app.AlertDialog.Builder(this).setTitle("Lapor video").setItems(reasons, (d, i) -> {
            try {
                Net.post("/reports", new JSONObject().put("type", "video").put("target", target).put("reason", reasons[i]),
                        (res, err) -> Ui.toast(this, err == null ? "Laporan terkirim. Terima kasih!" : "Gagal: " + err));
            } catch (Exception ignored) { }
        }).setNegativeButton("Batal", null).show();
    }

    private void setStatus(String s) { if (status != null) status.setText(s); }

    private String currentTitle() {
        String ep = index < titles.length ? titles[index] : "Episode";
        return animeTitle.isEmpty() ? ep : animeTitle + " • " + ep;
    }

    private void renderServers() {
        serverRow.removeAllViews();
        for (int i = 0; i < links.size(); i++) {
            final int ix = i;
            TextView chip = Rows.chip(this, links.get(i)[0], i == active);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = Ui.dp(8);
            serverRow.addView(chip, p);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { playSource(ix); }
            });
        }
    }

    private void renderEpisodes() {
        episodeBox.removeAllViews();
        FlowLayout flow = new FlowLayout(this);
        episodeShown = Math.max(episodeShown, Math.min(slugs.length, index + 30));
        int end = Math.min(slugs.length, episodeShown);
        for (int i = 0; i < end; i++) {
            final int ix = i;
            TextView c = Rows.chip(this, i < titles.length ? titles[i] : "Episode " + (i + 1), i == index);
            c.setMaxWidth(Ui.dp(260));
            c.setSingleLine(true);
            c.setEllipsize(android.text.TextUtils.TruncateAt.END);
            flow.addView(c);
            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { if (ix != index) loadEpisode(ix); }
            });
        }
        episodeBox.addView(flow, new LinearLayout.LayoutParams(-1, -2));
        if (end < slugs.length) {
            episodeBox.addView(Rows.softButton(this, "Muat lebih banyak episode  •  " + end + "/" + slugs.length, () -> {
                episodeShown = Math.min(slugs.length, episodeShown + 60);
                renderEpisodes();
            }), new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private void openExternal() {
        if (active < 0 || active >= links.size()) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(normalize(links.get(active)[1]))));
        } catch (Exception e) {
            Ui.toast(this, "Tidak ada aplikasi untuk membuka tautan ini.");
        }
    }

    // --------------------------------------------------------------- loading

    private long pendSecs;
    private String pendEp = "";
    private void flushLib() {
        if (pendSecs > 0 && !animeSlug.isEmpty()) Lib.watch(animeSlug, animeTitle, animePoster, pendEp, pendSecs);
        pendSecs = 0;
        Lib.autoPush(this);
    }

    private void loadEpisode(int idx) {
        flushLib();
        pendEp = idx >= 0 && idx < titles.length ? titles[idx] : "";
        flushRewards();
        syncWatchPlayback(false);
        stopEmbedMonitor();
        index = idx;
        final int token = ++loadToken;
        viewed = false;
        introSkipped = false;
        outroSkipped = false;
        embedOpen = false;
        stopTicker();
        active = -1;
        links.clear();
        if (watchdog != null) handler.removeCallbacks(watchdog);
        stopWeb();
        releasePlayer();
        curKey = keyFor(idx);
        heading.setText(currentTitle());
        if (comments != null) comments.show(slugs[idx]);
        renderServers();
        renderEpisodes();
        setStatus("Memuat server video…");
        String safe = slugs[idx].replaceAll("[^A-Za-z0-9._~/-]", "");
        fetchStreams(safe, token, new String[]{"/api/episode/", "/api/url/"}, 0);
    }

    /** Tries /api/episode/<id>, then /api/url/<id> until one of them yields playable links. */
    private void fetchStreams(final String safe, final int token, final String[] routes, final int ri) {
        ApiClient.shared().get(routes[ri] + safe, new ApiClient.JsonCallback() {
            @Override public void onResult(JSONObject json, Exception error) {
                if (isFinishing() || isDestroyed() || token != loadToken) return;
                if (error != null || json == null) {
                    if (ri + 1 < routes.length) { fetchStreams(safe, token, routes, ri + 1); return; }
                    setStatus("Gagal mengambil server: " + (error == null ? "respons kosong" : error.getMessage()));
                    return;
                }
                Object payload = json.opt("data") != null ? json.opt("data") : json;
                if (!collectApiStreams(payload)) collectStreams(payload, new HashSet<String>(), 0);
                if (links.isEmpty() && ri + 1 < routes.length) { fetchStreams(safe, token, routes, ri + 1); return; }
                if (links.isEmpty()) {
                    setStatus("API tidak menyediakan server untuk episode ini. Kunci respons: " + Catalog.keys(json));
                    return;
                }
                // ExoPlayer is the most reliable path, so try direct streams before embed pages
                Collections.sort(links, new Comparator<String[]>() {
                    @Override public int compare(String[] a, String[] b) {
                        return (isDirect(normalize(a[1])) ? 0 : 1) - (isDirect(normalize(b[1])) ? 0 : 1);
                    }
                });
                renderServers();
                playSource(0);
            }
        });
    }

    /**
     * /api/episode answers data.stream = [{reso, video_data:[{provide, reso, data(url)}]}], direct MP4 files.
     * 720p goes first (good on mobile data), then 480p, 1080p, 360p; every provider is kept as a fallback.
     */
    private boolean collectApiStreams(Object payload) {
        if (!(payload instanceof JSONObject)) return false;
        JSONArray st = ((JSONObject) payload).optJSONArray("stream");
        if (st == null) return false;
        final String rp = VideoPrefs.reso(this);
        final String[] base = {"720p", "480p", "1080p", "360p"};
        final ArrayList<String> prefL = new ArrayList<>();
        if (!rp.equals("auto")) prefL.add(rp);
        for (String x : base) if (!prefL.contains(x)) prefL.add(x);
        final String[] pref = prefL.toArray(new String[0]);
        HashSet<String> seen = new HashSet<>();
        ArrayList<String[]> found = new ArrayList<>();
        for (int i = 0; i < st.length(); i++) {
            JSONObject g = st.optJSONObject(i);
            if (g == null) continue;
            String reso = Anime.str(g, "reso");
            JSONArray vd = g.optJSONArray("video_data");
            if (vd == null) continue;
            for (int j = 0; j < vd.length(); j++) {
                JSONObject v = vd.optJSONObject(j);
                if (v == null) continue;
                String u = Anime.str(v, "data", "url");
                if (u.startsWith("//")) u = "https:" + u;
                if (!u.startsWith("http") || !seen.add(u)) continue;
                apiDirect.add(u);
                String r = Anime.str(v, "reso");
                if (r.isEmpty()) r = reso;
                found.add(new String[]{r, Anime.str(v, "provide"), u});
            }
        }
        for (String want : pref) {
            for (String[] f : found) {
                if (f[0].equals(want)) links.add(new String[]{(f[0].isEmpty() ? "" : f[0] + " • ") + "Server " + (f[1].isEmpty() ? String.valueOf(links.size() + 1) : f[1]), f[2]});
            }
        }
        for (String[] f : found) {
            boolean listed = false;
            for (String[] l : links) if (l[1].equals(f[2])) { listed = true; break; }
            if (!listed) links.add(new String[]{"Server " + (links.size() + 1), f[2]});
        }
        return !links.isEmpty();
    }

    private void collectStreams(Object node, HashSet<String> seen, int depth) {
        if (node == null || depth > 6) return;
        if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collectStreams(a.opt(i), seen, depth + 1);
        } else if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            String u = Anime.str(o, "url", "stream_url", "streamUrl", "hls", "m3u8", "mp4", "file", "video", "videoUrl", "video_url", "playlist", "source", "link", "src", "embed", "iframe");
            if (u.startsWith("//")) u = "https:" + u;
            if (u.startsWith("http") && seen.add(u)) {
                String name = Anime.str(o, "server", "name", "title", "provider", "quality");
                links.add(new String[]{name.isEmpty() ? "Server " + (links.size() + 1) : name, u});
            }
            Iterator<String> keys = o.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                String lk = k.toLowerCase(Locale.ROOT);
                if (lk.contains("download") || lk.contains("next") || lk.contains("prev") || lk.contains("poster")
                        || lk.contains("image") || lk.contains("thumb") || lk.contains("recommend")) continue;
                Object v = o.opt(k);
                if (v instanceof JSONArray || v instanceof JSONObject) collectStreams(v, seen, depth + 1);
            }
        }
    }

    private static String normalize(String u) { return u.startsWith("//") ? "https:" + u : u; }

    private static boolean isHls(String url) {
        String x = url.toLowerCase(Locale.ROOT);
        return x.contains(".m3u8") || x.contains("hls.php");
    }

    private final HashSet<String> apiDirect = new HashSet<>();

    private boolean isDirect(String url) {
        if (apiDirect.contains(url)) return true;
        return isDirectUrl(url);
    }

    private static boolean isDirectUrl(String url) {
        String x = url.toLowerCase(Locale.ROOT);
        return isHls(url) || x.contains(".mp4") || x.contains(".mpd") || x.contains(".webm");
    }

    // -------------------------------------------------------------- playback

    private void playSource(int ix) {
        if (ix < 0 || ix >= links.size()) return;
        active = ix;
        renderServers();
        if (watchdog != null) handler.removeCallbacks(watchdog);
        stopWeb();
        releasePlayer();
        String name = links.get(ix)[0];
        String url = normalize(links.get(ix)[1]);
        if (isDirect(url)) playDirect(ix, name, url);
        else playEmbed(ix, name, url);
    }

    private void playNext(int ix) {
        if (ix >= links.size()) {
            setStatus("Semua server untuk episode ini sedang bermasalah. Pilih server lain atau episode lain.");
            return;
        }
        playSource(ix);
    }

    private void playDirect(final int ix, final String name, String url) {
        playerView.setVisibility(View.VISIBLE);
        setStatus("Menghubungkan ke " + name + "…");
        try {
            DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                    .setAllowCrossProtocolRedirects(true)
                    .setUserAgent(ApiClient.USER_AGENT)
                    .setConnectTimeoutMs(15000)
                    .setReadTimeoutMs(20000);
            player = new ExoPlayer.Builder(this)
                    .setMediaSourceFactory(new DefaultMediaSourceFactory(http))
                    // voice chat takes audio focus; without this the video kept pausing while people talked
                    .setAudioAttributes(new androidx.media3.common.AudioAttributes.Builder()
                            .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                            .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MOVIE).build(), nobarRoom.isEmpty())
                    .build();
            playerView.setShowNextButton(true);
            playerView.setShowPreviousButton(true);
            playerView.setPlayer(new EpisodeNav(player));
            player.addListener(new Player.Listener() {
                @Override public void onPlaybackStateChanged(int st) {
                    if (st == Player.STATE_BUFFERING) setStatus("Buffering " + name + "…");
                    else if (st == Player.STATE_READY) {
                        if (!resumedOnce && player != null && nobarRoom.isEmpty()) {
                            resumedOnce = true;
                            long sp = getSharedPreferences("resume2", 0).getLong(resumeKey(), 0);
                            long du = player.getDuration();
                            if (sp > 5000 && (du <= 0 || sp < du - 15000)) {
                                player.seekTo(sp);
                                Ui.toast(PlayerActivity.this, "Lanjut dari " + fmtPos(sp));
                            }
                        }
                        if (watchdog != null) handler.removeCallbacks(watchdog);
                        setStatus("Memutar • " + name);
                        if (autoSkipSwitch.isChecked()) {
                            handler.postDelayed(() -> { if (player != null && active == ix) applyIntroSkip(); }, 1200);
                            startSkipTicker();
                        }
                    } else if (st == Player.STATE_ENDED) {
                        getSharedPreferences("resume2", 0).edit().remove(resumeKey()).apply();
                        setStatus("Episode selesai.");
                        if (autoNextSwitch != null && autoNextSwitch.isChecked() && index + 1 < slugs.length) {
                            handler.postDelayed(() -> { if (player != null && player.getPlaybackState() == Player.STATE_ENDED) loadEpisode(index + 1); }, 900);
                        }
                    }
                }

                @Override public void onIsPlayingChanged(boolean isPlaying) {
                    if (active != ix) return;
                    if (isPlaying) { recordView(); syncWatchPlayback(true); handler.removeCallbacks(saveTick); handler.postDelayed(saveTick, 5000); }
                    else { syncWatchPlayback(false); savePos(); }
                }

                @Override public void onPlayerError(final PlaybackException e) {
                    if (!VideoPrefs.autoServer(PlayerActivity.this)) { setStatus(name + " gagal (" + e.getErrorCodeName() + "). Pilih server lain di Pengaturan."); return; }
                    setStatus(name + " gagal (" + e.getErrorCodeName() + "). Mencoba server berikutnya…");
                    handler.post(new Runnable() { @Override public void run() { if (active == ix) playNext(ix + 1); } });
                }
            });
            MediaItem.Builder mb = new MediaItem.Builder().setUri(url);
            if (isHls(url)) mb.setMimeType(MimeTypes.APPLICATION_M3U8);
            else if (url.toLowerCase(Locale.ROOT).contains(".mpd")) mb.setMimeType(MimeTypes.APPLICATION_MPD);
            player.setMediaItem(mb.build());
            player.prepare();
            player.setPlayWhenReady(true);
            watchdog = new Runnable() {
                @Override public void run() {
                    if (player != null && player.getPlaybackState() != Player.STATE_READY && active == ix && VideoPrefs.autoServer(PlayerActivity.this)) {
                        setStatus(name + " terlalu lama merespons. Mencoba server berikutnya…");
                        playNext(ix + 1);
                    }
                }
            };
            handler.postDelayed(watchdog, 25000);
        } catch (Exception e) {
            setStatus("Format server tidak didukung.");
            playNext(ix + 1);
        }
    }

    private static String baseDomain(String host) {
        if (host == null) return "";
        String[] p = host.toLowerCase(Locale.ROOT).split("\\.");
        return p.length >= 2 ? p[p.length - 2] + "." + p[p.length - 1] : host;
    }

    private void playEmbed(final int ix, final String name, final String url) {
        playerView.setVisibility(View.GONE);
        setStatus("Memuat pemutar " + name + "…");
        final String embedDomain = baseDomain(Uri.parse(url).getHost());
        WebView w = new WebView(this);
        webView = w;
        w.setBackgroundColor(Color.BLACK);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setAllowFileAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        // the default WebView user agent ("; wv", "Version/4.0") makes some embed pages refuse to render
        s.setUserAgentString(s.getUserAgentString().replace("; wv", "").replace(" Version/4.0", ""));
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(w, true);
        w.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                if (customView != null) { cb.onCustomViewHidden(); return; }
                customView = view;
                customCb = cb;
                stage.addView(view, new FrameLayout.LayoutParams(-1, -1));
                forcedLandscape = true;
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }

            @Override public void onHideCustomView() { hideCustomView(); }
        });
        final boolean[] dead = {false};
        w.setWebViewClient(new WebViewClient() {
            private void fail(String why) {
                if (dead[0] || active != ix) return;
                dead[0] = true;
                setStatus(name + " " + why + ". Mencoba server berikutnya…");
                handler.post(new Runnable() { @Override public void run() { if (active == ix) playNext(ix + 1); } });
            }

            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                if (scheme == null || !(scheme.equals("http") || scheme.equals("https"))) return true;
                // a tap inside the player that jumps to another site is almost always an ad
                if (r.isForMainFrame() && r.hasGesture()
                        && !embedDomain.equals(baseDomain(r.getUrl().getHost()))) {
                    setStatus("Pengalihan ke situs lain diblokir.");
                    return true;
                }
                return false;
            }

            @Override public void onPageFinished(final WebView v, String u) {
                CookieManager.getInstance().flush();
                if (dead[0] || active != ix) return;
                // some hosts answer 200 with a "404 / not found" page, so look at what was rendered
                handler.postDelayed(new Runnable() {
                    @Override public void run() {
                        if (dead[0] || active != ix || webView != v) return;
                        v.evaluateJavascript("(function(){var b=document.body;return (document.title||'')+' '+"
                                + "(b?b.innerText:'').slice(0,500);})()", new android.webkit.ValueCallback<String>() {
                            @Override public void onReceiveValue(String val) {
                                String x = val == null ? "" : val.toLowerCase(Locale.ROOT);
                                boolean bad = x.contains("404") || x.contains("not found") || x.contains("lost in cyberspace")
                                        || x.contains("has been removed") || x.contains("video unavailable")
                                        || x.contains("file doesn't exist") || x.contains("access denied");
                                if (bad) { fail("tidak punya video (halaman error)"); return; }
                                if (active == ix && !dead[0]) {
                                    setStatus("Memutar via " + name + ". Tekan Play pada video jika belum berjalan.");
                                    startEmbedMonitor(ix, v);
                                }
                            }
                        });
                    }
                }, 1200);
            }

            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) fail("gagal dimuat (" + e.getErrorCode() + ")");
            }

            @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse resp) {
                if (r.isForMainFrame() && resp.getStatusCode() >= 400) fail("ditolak situs video (HTTP " + resp.getStatusCode() + ")");
            }

            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                stopWeb();
                setStatus("Pemutar web berhenti mendadak. Tekan Muat ulang atau pilih server lain.");
                return true;
            }
        });
        stage.addView(w, new FrameLayout.LayoutParams(-1, -1));
        w.loadUrl(url);
    }

    private void hideCustomView() {
        if (customView == null) return;
        stage.removeView(customView);
        customView = null;
        if (customCb != null) customCb.onCustomViewHidden();
        customCb = null;
        forcedLandscape = false;
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }

    private void stopWeb() {
        hideCustomViewQuiet();
        if (webView != null) {
            WebView w = webView;
            webView = null;
            w.stopLoading();
            stopEmbedMonitor();
            stage.removeView(w);
            w.destroy();
        }
    }

    private void hideCustomViewQuiet() {
        if (customView != null) {
            stage.removeView(customView);
            customView = null;
            customCb = null;
        }
    }

    /** Makes the controller's skip buttons switch episode (the player only holds one media item). */
    private final class EpisodeNav extends androidx.media3.common.ForwardingPlayer {
        EpisodeNav(Player p) { super(p); }

        private boolean epNext() { return index + 1 < slugs.length; }
        private boolean epPrev() { return index > 0; }

        @Override public Player.Commands getAvailableCommands() {
            Player.Commands.Builder b = super.getAvailableCommands().buildUpon();
            if (epNext()) { b.add(Player.COMMAND_SEEK_TO_NEXT); b.add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM); }
            if (epPrev()) { b.add(Player.COMMAND_SEEK_TO_PREVIOUS); b.add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM); }
            return b.build();
        }

        @Override public boolean isCommandAvailable(int command) { return getAvailableCommands().contains(command); }
        @Override public boolean hasNextMediaItem() { return epNext(); }
        @Override public boolean hasPreviousMediaItem() { return epPrev(); }
        @Override public void seekToNext() { go(1); }
        @Override public void seekToNextMediaItem() { go(1); }
        @Override public void seekToPrevious() { go(-1); }
        @Override public void seekToPreviousMediaItem() { go(-1); }

        private void go(final int d) {
            handler.post(new Runnable() {
                @Override public void run() {
                    int t = index + d;
                    if (t >= 0 && t < slugs.length) loadEpisode(t);
                }
            });
        }
    }

    // A web page loading is not proof of watching. Only a progressing HTML5 video can start a session.
    private void startEmbedMonitor(final int ix, final WebView target) {
        stopEmbedMonitor();
        embedOpen = false;
        embedMonitor = new Runnable() {
            @Override public void run() {
                if (webView != target || active != ix || isFinishing()) return;
                try {
                    target.evaluateJavascript("(function(){try{var a=document.querySelectorAll('video');for(var i=0;i<a.length;i++){var v=a[i];if(v&& !v.paused && !v.ended && v.readyState>=2){var t=Number(v.currentTime||0),k='__anibu_watch_'+i,p=window[k];window[k]=t;if(typeof p==='number' && t>p+0.35)return true;}}}catch(e){}return false;})()", value -> {
                        if (webView != target || active != ix) return;
                        boolean playing = "true".equals(value);
                        boolean changed = embedOpen != playing;
                        embedOpen = playing;
                        if (playing) {
                            recordView();
                            if (changed || watchSessionId.isEmpty()) syncWatchPlayback(true);
                        } else if (changed || !watchSessionId.isEmpty() || watchSessionStarting) {
                            syncWatchPlayback(false);
                        }
                        if (webView == target && active == ix) handler.postDelayed(embedMonitor, 3000);
                    });
                } catch (Exception ignored) {
                    embedOpen = false;
                    syncWatchPlayback(false);
                    handler.postDelayed(this, 3000);
                }
            }
        };
        handler.postDelayed(embedMonitor, 3000);
    }

    private void stopEmbedMonitor() {
        if (embedMonitor != null) handler.removeCallbacks(embedMonitor);
        embedMonitor = null;
        embedOpen = false;
    }

    // The server issues a short-lived token only after a real player reports active playback.
    private void syncWatchPlayback(boolean playing) {
        if (!playing) {
            watchGeneration++;
            watchSessionStarting = false;
            stopTicker();
            if (!watchSessionId.isEmpty()) {
                String old = watchSessionId;
                watchSessionId = "";
                try { Net.post("/watch/stop", new JSONObject().put("session", old), (r, e) -> {}); }
                catch (Exception ignored) { }
            }
            return;
        }
        if (!Session.loggedIn() || animeSlug.isEmpty() || !watchSessionId.isEmpty() || watchSessionStarting) return;
        final String ep = index >= 0 && index < slugs.length ? slugs[index] : animeSlug;
        final int generation = ++watchGeneration;
        watchSessionStarting = true;
        try {
            Net.post("/watch/start", new JSONObject().put("ep", ep), (r, e) -> {
                if (generation != watchGeneration) {
                    if (r != null && !r.optString("session", "").isEmpty()) {
                        try { Net.post("/watch/stop", new JSONObject().put("session", r.optString("session")), (x, y) -> {}); }
                        catch (Exception ignored) { }
                    }
                    return;
                }
                watchSessionStarting = false;
                if (e != null || r == null) return;
                String id = r.optString("session", "");
                boolean stillPlaying = player != null ? player.isPlaying() : embedOpen;
                if (id.isEmpty() || !stillPlaying) {
                    if (!id.isEmpty()) try { Net.post("/watch/stop", new JSONObject().put("session", id), (x, y) -> {}); } catch (Exception ignored) { }
                    return;
                }
                watchSessionId = id;
                startTicker();
            });
        } catch (Exception ignored) { watchSessionStarting = false; }
    }

    // Reward is requested only while the confirmed playback and its server-issued session are active.
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            boolean playing = player != null ? player.isPlaying() : embedOpen;
            if (!playing || watchSessionId.isEmpty() || !Session.loggedIn()) {
                syncWatchPlayback(false);
                return;
            }
            String ep = index >= 0 && index < slugs.length ? slugs[index] : animeSlug;
            String sid = watchSessionId;
            try {
                Net.post("/watch/tick", new JSONObject().put("ep", ep).put("session", sid), (r, e) -> {
                    if (r == null || !sid.equals(watchSessionId)) return;
                    JSONObject rw = r.optJSONObject("reward");
                    if (rw != null) { pendExp += rw.optLong("exp"); pendCoin += rw.optLong("anicoin"); }
                    else if (r.optBoolean("capped")) Ui.toast(PlayerActivity.this, "Batas hadiah nonton hari ini sudah tercapai.");
                    if (r.optJSONObject("user") != null) Session.apply(r.optJSONObject("user"), true);
                });
            } catch (Exception ignored) { }
            handler.postDelayed(this, 60000);
        }
    };
    private boolean tickerOn, embedOpen;
    private long pendExp, pendCoin;
    private void flushRewards() {
        if (pendExp > 0 || pendCoin > 0) Ui.toast(this, "+" + pendExp + " EXP  +" + pendCoin + " Anicoin");
        pendExp = 0; pendCoin = 0;
    }

    private final Runnable skipTicker = new Runnable() {
        @Override public void run() {
            if (autoSkipSwitch != null && autoSkipSwitch.isChecked() && player != null && player.isPlaying()) {
                long duration = player.getDuration();
                long position = player.getCurrentPosition();
                if (!outroSkipped && duration > 240000 && duration - position <= VideoPrefs.outro(PlayerActivity.this) * 1000L) {
                    outroSkipped = true;
                    player.seekTo(duration);
                }
            }
            if (autoSkipSwitch != null && autoSkipSwitch.isChecked()) handler.postDelayed(this, 1000);
        }
    };

    private void applyIntroSkip() {
        if (introSkipped || player == null || !player.isPlaying()) return;
        long duration = player.getDuration();
        if (duration > 240000 && player.getCurrentPosition() < 5000) {
            introSkipped = true;
            player.seekTo(VideoPrefs.intro(this) * 1000L);
            setStatus("Intro dilewati (" + VideoPrefs.intro(this) + " dtk)");
        }
    }

    private void startSkipTicker() {
        handler.removeCallbacks(skipTicker);
        if (autoSkipSwitch != null && autoSkipSwitch.isChecked()) handler.postDelayed(skipTicker, 1000);
    }

    private void startTicker() {
        if (tickerOn) return;
        tickerOn = true;
        handler.postDelayed(ticker, 60000);
    }

    private void stopTicker() {
        tickerOn = false;
        handler.removeCallbacks(ticker);
    }

    private boolean resumedOnce;
    /** Key of the episode that is playing NOW; set only after the old player is released, so positions never leak across episodes. */
    private String curKey = "";
    private String resumeKey() { return curKey; }
    private String keyFor(int i) { return animeSlug + "|" + (i >= 0 && i < slugs.length ? slugs[i] : ""); }
    private static String fmtPos(long ms) {
        long t = ms / 1000;
        return t >= 3600 ? String.format(java.util.Locale.US, "%d:%02d:%02d", t / 3600, t / 60 % 60, t % 60)
                : String.format(java.util.Locale.US, "%02d:%02d", t / 60, t % 60);
    }
    private void savePos() {
        if (player == null || curKey.isEmpty() || player.getPlaybackState() == Player.STATE_ENDED || !resumedOnce) return;
        long p = player.getCurrentPosition();
        if (p > 5000) getSharedPreferences("resume2", 0).edit().putLong(resumeKey(), p).apply();
    }
    private final Runnable saveTick = new Runnable() {
        @Override public void run() {
            if (player != null && player.isPlaying()) { savePos(); pendSecs += 5; Lib.autoPush(PlayerActivity.this); handler.postDelayed(this, 5000); }
        }
    };
    private void releasePlayer() {
        savePos();
        resumedOnce = false;
        if (player != null) {
            playerView.setPlayer(null);
            player.release();
            player = null;
        }
    }

    /** Counts one view per episode start; powers the Trending numbers on the home screen. */
    private void recordView() {
        if (!viewed && !animeSlug.isEmpty()) History.save(this, animeSlug, animeTitle, animePoster, index < titles.length ? titles[index] : "");
        if (viewed || animeSlug.isEmpty() || !Session.loggedIn()) return;
        viewed = true;
        try {
            String ep = index >= 0 && index < slugs.length ? slugs[index] : animeSlug;
            Net.post("/stats/view", new JSONObject().put("slug", animeSlug).put("ep", ep)
                    .put("title", animeTitle).put("poster", animePoster), (r, e) -> {
                if (r == null) return;
                JSONObject rw = r.optJSONObject("reward");
                if (rw != null && (rw.optLong("anicoin") > 0 || rw.optLong("exp") > 0)) {
                    pendExp += rw.optLong("exp"); pendCoin += rw.optLong("anicoin");
                    Session.refresh(null);
                }
            });
        } catch (Exception ignored) { /* stats are optional */ }
    }

    // ------------------------------------------------------------- lifecycle

    @Override public void onBackPressed() {
        if (customView != null) { hideCustomView(); return; }
        if (forcedLandscape) {
            forcedLandscape = false;
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            return;
        }
        if (enterPip()) return;
        super.onBackPressed();
    }

    private int pipW = -1, pipH = -2;
    private float pipWt = 0;
    private View gearView;
    private boolean enterPip() {
        if (android.os.Build.VERSION.SDK_INT < 26 || stage == null) return false;
        try {
            enterPictureInPictureMode(new android.app.PictureInPictureParams.Builder()
                    .setAspectRatio(new android.util.Rational(16, 9)).build());
            return true;
        } catch (Exception e) { return false; }
    }
    @Override protected void onUserLeaveHint() { super.onUserLeaveHint(); enterPip(); }
    @Override public void onPictureInPictureModeChanged(boolean inPip, android.content.res.Configuration cfg) {
        super.onPictureInPictureModeChanged(inPip, cfg);
        if (gearView != null) gearView.setVisibility(inPip ? View.GONE : View.VISIBLE);
        if (!inPip && stopped) { closeAfterPip(); return; }
        if (stage == null || !(stage.getParent() instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup par = (android.view.ViewGroup) stage.getParent();
        for (int i = 0; i < par.getChildCount(); i++) { View c = par.getChildAt(i); if (c != stage) c.setVisibility(inPip ? View.GONE : View.VISIBLE); }
        android.view.ViewGroup.LayoutParams lp = stage.getLayoutParams();
        if (lp != null) {
            if (inPip) { pipW = lp.width; pipH = lp.height; lp.width = -1; lp.height = -1; if (lp instanceof android.widget.LinearLayout.LayoutParams) { pipWt = ((android.widget.LinearLayout.LayoutParams) lp).weight; ((android.widget.LinearLayout.LayoutParams) lp).weight = 0; } }
            else { lp.width = pipW; lp.height = pipH; if (lp instanceof android.widget.LinearLayout.LayoutParams) ((android.widget.LinearLayout.LayoutParams) lp).weight = pipWt; }
            stage.setLayoutParams(lp);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        VoiceChip.sync(this);
        if (player != null && player.isPlaying()) { recordView(); syncWatchPlayback(true); }
        if (webView != null) { webView.onResume(); startEmbedMonitor(active, webView); }
    }

    private boolean stopped;
    private void closeAfterPip() {
        syncWatchPlayback(false);
        if (player != null) player.pause();
        releasePlayer();
        stopWeb();
        finish();
    }
    @Override protected void onStart() { super.onStart(); stopped = false; }
    @Override protected void onStop() {
        super.onStop();
        stopped = true;
        if (android.os.Build.VERSION.SDK_INT >= 24 && isInPictureInPictureMode()) {
            handler.postDelayed(new Runnable() { @Override public void run() {
                if (stopped && !isInPictureInPictureMode()) closeAfterPip();
            } }, 600);
        }
        stopEmbedMonitor();
        syncWatchPlayback(false);
        if (player != null && !(android.os.Build.VERSION.SDK_INT >= 24 && isInPictureInPictureMode())) player.pause();
        if (webView != null) webView.onPause();
    }

    @Override protected void onDestroy() {
        if (!nobarRoom.isEmpty()) {
            if (nobarRoom.equals(nobarActive)) nobarActive = "";
            if (!nobarGone && Session.loggedIn()) Net.post("/rooms/" + nobarRoom + "/leave", new JSONObject(), (r, e) -> { });
        }
        stopEmbedMonitor();
        syncWatchPlayback(false);
        flushRewards();
        savePos();
        flushLib();
        handler.removeCallbacksAndMessages(null);
        if (comments != null) comments.detach();
        releasePlayer();
        stopWeb();
        super.onDestroy();
    }
}
