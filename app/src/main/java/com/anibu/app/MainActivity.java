package com.anibu.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Shell of the app: night-sky backdrop, one "stage" that holds the current screen, the floating
 * bottom navigation with the raised centre button, the centre-button sheet and the opening screen.
 */
public class MainActivity extends Activity {
    private Backdrop backdrop;
    private SnowView snowView;
    private SparkView sparkView;
    /** Apply the on/off switches of the visual effects (called at start and from the profile menu). */
    void applyFx() {
        if (snowView != null) snowView.setVisibility(Effects.snow(this) ? View.VISIBLE : View.GONE);
        if (backdrop != null) backdrop.setAnimate(Effects.sky(this));
        if (sparkView != null) sparkView.setVisibility(Effects.sparks(this) ? View.VISIBLE : View.GONE);
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (sparkView != null && sparkView.getVisibility() == View.VISIBLE) {
            int a = ev.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) sparkView.emit(ev.getRawX(), ev.getRawY() - sparkTop(), 14, 190);
            else if (a == android.view.MotionEvent.ACTION_MOVE) sparkView.emit(ev.getRawX(), ev.getRawY() - sparkTop(), 1, 60);
        }
        PressFx.onTouch(this, ev);
        return super.dispatchTouchEvent(ev);
    }

    private static final String[] KEYS = {"home", "explore", "more", "chat", "profile"};
    private static final String[] LABELS = {"Beranda", "Cari", "Menu", "Chat", "Profil"};
    private static final int[] ICONS = {IconView.HOME, IconView.COMPASS, IconView.SPARKLE, IconView.CHAT, IconView.USER};
    private static int navIdle() { return Theme.blue ? 0xFF8FB0DD : Theme.P.muted; }

    private FrameLayout rootFrame, stage, sheetLayer, navWrap;
    private LinearLayout column;
    private View splash;
    private TextView chatBadge;
    private final HashMap<String, View> navItems = new HashMap<>();
    private final HashMap<String, IconView> navIcons = new HashMap<>();
    private final HashMap<String, TextView> navLabels = new HashMap<>();
    private final HashMap<String, Screen> tabs = new HashMap<>();
    private final ArrayList<Screen> stack = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Screen shown;
    private String tab = "home";
    private boolean sheetOpen;
    int insetTop, insetBottom;

    private final Runnable chatChanged = new Runnable() {
        @Override public void run() { updateBadge(); }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Theme.init(this);
        CrashLog.install(this);
        Ui.edgeToEdge(this);
        Session.start(this);

        rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(Ui.BG);
        backdrop = new Backdrop(this);
        rootFrame.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));
        snowView = new SnowView(this);   // snow lives in the background only, behind every screen
        rootFrame.addView(snowView, new FrameLayout.LayoutParams(-1, -1));

        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        rootFrame.addView(column, new FrameLayout.LayoutParams(-1, -1));
        stage = new FrameLayout(this);
        stage.setClipToPadding(false);
        column.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        buildNav();

        sparkView = new SparkView(this);
        rootFrame.addView(sparkView, new FrameLayout.LayoutParams(-1, -1));
        applyFx();

        sheetLayer = new FrameLayout(this);
        sheetLayer.setVisibility(View.GONE);
        rootFrame.addView(sheetLayer, new FrameLayout.LayoutParams(-1, -1));

        if (savedInstanceState == null) buildSplash();
        setContentView(rootFrame);
        Ui.applyInsets(column, 0, 0, 0, 0, new Ui.InsetsCallback() {
            @Override public void onInsets(int l, int t, int r, int b) {
                insetTop = t; insetBottom = b;
                navWrap.setPadding(l, 0, r, 0);
                if (navWrap != null) {
                    FrameLayout.LayoutParams navLp = (FrameLayout.LayoutParams) navWrap.getLayoutParams();
                    navLp.bottomMargin = b;
                    navWrap.setLayoutParams(navLp);
                }
            }
        });

        ChatRepo.listen(chatChanged);
        Session.listen(chatChanged);
        Catalog.restore(getApplicationContext());
        Catalog.load(false);
        Catalog.loadHidden();
        Catalog.loadCustom();
        Lib.autoClean(this);
        getWindow().getDecorView().post(() -> handleOpen(getIntent()));
        showTab("home");
        if (!Net.hasBase()) handler.postDelayed(new Runnable() {
            @Override public void run() { ServerDialog.show(MainActivity.this, null); }
        }, 4400);
        handler.postDelayed(new Runnable() { @Override public void run() { UpdateDialog.check(MainActivity.this); } }, 5100);
    }

    @Override protected void onResume() {
        super.onResume();
        Theme.enforce(this);
        CrashLog.showIfAny(this);
        VoiceChip.sync(this);
        updateBadge();
        Notifier.start(this);
        BgNotify.schedule(getApplicationContext());
        NotifyService.start(getApplicationContext());
        FcmSetup.sync(getApplicationContext());
        Catalog.loadHidden();
        if (intro != null && splash != null) intro.play();
        else askNotifications();
    }

    private void askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
    }

    @Override protected void onPause() { if (intro != null) intro.pause(); super.onPause(); Notifier.stop(); }

    @Override protected void onDestroy() {
        ChatRepo.unlisten(chatChanged);
        Session.unlisten(chatChanged);
        releaseIntro();
        handler.removeCallbacksAndMessages(null);
        if (shown != null) shown.onHide();
        for (Screen s : stack) s.onDestroy();
        for (Screen s : tabs.values()) s.onDestroy();
        super.onDestroy();
    }

    // ------------------------------------------------------------ navigation

    private int sparkTop() { int[] loc = new int[2]; rootFrame.getLocationOnScreen(loc); return loc[1]; }

    private Screen tabScreen(String key) {
        Screen s = tabs.get(key);
        if (s == null) {
            if ("home".equals(key)) s = new HomeScreen(this);
            else if ("explore".equals(key)) s = new ExploreScreen(this);
            else if ("chat".equals(key)) s = new ChatScreen(this);
            else if ("market".equals(key)) s = new MarketScreen(this);
            else s = new ProfileScreen(this);
            tabs.put(key, s);
        }
        return s;
    }

    private final ArrayList<View> staggered = new ArrayList<>();

    /** Content of the new screen rises in one block after another instead of appearing all at once. */
    private void stagger(View root) {
        android.widget.ScrollView sv = findScroll(root, 0);
        if (sv == null || !(sv.getChildAt(0) instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) sv.getChildAt(0);
        int n = Math.min(g.getChildCount(), 9);
        for (int i = 0; i < n; i++) {
            final View c = g.getChildAt(i);
            staggered.add(c);
            c.setAlpha(0f);
            c.setTranslationY(Ui.dp(20));
            c.animate().alpha(1f).translationY(0f).setStartDelay(60 + i * 45L).setDuration(300)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.8f)).start();
        }
    }

    private static android.widget.ScrollView findScroll(View v, int depth) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (depth > 3 || !(v instanceof android.view.ViewGroup)) return null;
        android.view.ViewGroup g = (android.view.ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) { android.widget.ScrollView s = findScroll(g.getChildAt(i), depth + 1); if (s != null) return s; }
        return null;
    }

    private void swapTo(Screen next, int dir) {
        if (shown == next) return;
        for (View c : staggered) { c.animate().cancel(); c.setAlpha(1f); c.setTranslationY(0f); }
        staggered.clear();
        if (shown != null) shown.onHide();
        final View old = shown == null ? null : shown.view();
        for (int i = stage.getChildCount() - 1; i >= 0; i--) {
            View c = stage.getChildAt(i);
            c.animate().cancel();
            if (c != old) stage.removeView(c);
        }
        if (old != null) { old.animate().cancel(); old.setAlpha(1f); old.setTranslationX(0f); old.setTranslationY(0f); }
        shown = next;
        final View in = next.view();
        if (in.getParent() != null) ((android.view.ViewGroup) in.getParent()).removeView(in);
        FrameLayout.LayoutParams screen = new FrameLayout.LayoutParams(-1, -1);
        android.widget.ScrollView scroller = in instanceof android.widget.ScrollView
                ? (android.widget.ScrollView) in : next instanceof MarketScreen ? findScroll(in, 0) : null;
        if (scroller != null) {
            scroller.setClipToPadding(false);
            scroller.setPadding(scroller.getPaddingLeft(), scroller.getPaddingTop(),
                    scroller.getPaddingRight(), Ui.dp(96));
        } else {
            // Keep fixed composers and video controls above the dock.
            screen.bottomMargin = Ui.dp(92);
        }
        stage.addView(in, screen);
        next.onShow();
        if (old == null) return;
        if (!(next instanceof ChatScreen) && !(next instanceof DmScreen) && !(next instanceof ClanChatScreen)) stagger(in);
        in.setAlpha(0f);
        in.setTranslationX(dir * Ui.dp(56));
        in.setTranslationY(dir == 0 ? Ui.dp(14) : 0);
        in.animate().alpha(1f).translationX(0f).translationY(0f).setDuration(280)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        old.animate().alpha(0f).translationX(-dir * Ui.dp(28)).setDuration(170)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        if (old != in) stage.removeView(old);
                        old.setAlpha(1f);
                        old.setTranslationX(0f);
                    }
                }).start();
    }

    void showTab(String t) {
        closeSheetNow();
        int direction = Integer.compare(java.util.Arrays.asList(KEYS).indexOf(t),
                java.util.Arrays.asList(KEYS).indexOf(tab));
        tab = t;
        ArrayList<Screen> old = new ArrayList<>(stack);
        stack.clear();
        swapTo(tabScreen(t), direction);
        for (Screen s : old) s.onDestroy();
        updateNav();
        updateBadge();
    }

    private void handleOpen(Intent i) {
        if (i == null || i.getStringExtra("nx_slug") == null) return;
        String slug = i.getStringExtra("nx_slug");
        i.removeExtra("nx_slug");
        openDetail(new Anime(i.getStringExtra("nx_title"), i.getStringExtra("nx_poster"), slug, "", ""));
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        handleOpen(i);
    }

    void push(Screen s) {
        closeSheetNow();
        stack.add(s);
        swapTo(s, 1);
    }

    void pop() {
        if (stack.isEmpty()) return;
        Screen s = stack.remove(stack.size() - 1);
        swapTo(stack.isEmpty() ? tabScreen(tab) : stack.get(stack.size() - 1), -1);
        s.onDestroy();
    }

    void openDetail(Anime a) { push(new DetailScreen(this, a)); }

    private static final int REQ_PICK = 4411;
    private ImagePick pickCb;

    interface ImagePick { void on(android.net.Uri uri); }

    void pickImage(ImagePick cb) {
        pickCb = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "Pilih foto"), REQ_PICK);
        } catch (Exception e) {
            Ui.toast(this, "Tidak ada aplikasi galeri.");
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (Upload.onResult(this, req, res, data)) return;
        if (req == REQ_PICK && res == RESULT_OK && data != null && data.getData() != null && pickCb != null) {
            ImagePick cb = pickCb;
            pickCb = null;
            cb.on(data.getData());
        }
    }

    void openLogin() { startActivity(new Intent(this, AuthActivity.class)); }

    @Override public void onBackPressed() {
        if (sheetOpen) { closeSheet(); return; }
        if (shown != null && shown.onBack()) return;
        if (!stack.isEmpty()) { pop(); return; }
        if (!"home".equals(tab)) { showTab("home"); return; }
        super.onBackPressed();
    }

    // ------------------------------------------------------------------- nav

    private View lens;
    private LinearLayout dock;
    private boolean lensReady;

    private void positionLens(boolean animate) {
        View item = navItems.get(tab);
        if (item == null) item = navItems.get("more");
        if (item == null || item.getWidth() == 0) return;
        float x = item.getLeft();
        android.view.ViewGroup.LayoutParams lp = lens.getLayoutParams();
        if (lp.width != item.getWidth()) {
            lp.width = item.getWidth();
            lens.setLayoutParams(lp);
        }
        lens.animate().cancel();
        if (!animate || !lensReady) {
            lens.setTranslationX(x);
            lens.setVisibility(View.VISIBLE);
            lensReady = true;
            return;
        }
        lens.animate().translationX(x).setDuration(350)
                .setInterpolator(new android.view.animation.OvershootInterpolator(.65f)).start();
    }

    private void buildNav() {
        navWrap = new FrameLayout(this);
        FrameLayout.LayoutParams bounds = new FrameLayout.LayoutParams(-1, Ui.dp(92), Gravity.BOTTOM);
        bounds.bottomMargin = insetBottom;
        rootFrame.addView(navWrap, bounds);
        FrameLayout shell = new FrameLayout(this);
        shell.setBackground(new LiquidSurface(34, false, Ui.PURPLE, true));
        shell.setElevation(Ui.dp(7));
        lens = new View(this);
        lens.setVisibility(View.INVISIBLE);
        lens.setBackground(new LiquidSurface(27, false, Ui.PURPLE, true));
        shell.addView(lens, new FrameLayout.LayoutParams(1, Ui.dp(54), Gravity.LEFT | Gravity.CENTER_VERTICAL));
        dock = new LinearLayout(this);
        shell.addView(dock, new FrameLayout.LayoutParams(-1,-1));
        dock.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            if (!lensReady || r-l != or-ol) positionLens(false);
        });
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
        FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(-1, Ui.dp(68), Gravity.CENTER);
        pos.setMargins(Ui.dp(12), 0, Ui.dp(12), 0);
        navWrap.addView(shell, pos);
        navWrap.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            int width = Math.min(Ui.dp(480), r - l - v.getPaddingLeft() - v.getPaddingRight() - Ui.dp(24));
            if (width > 0 && pos.width != width) {
                pos.width = width;
                shell.setLayoutParams(pos);
            }
        });
        for (int i = 0; i < KEYS.length; i++) {
            String key = KEYS[i];
            boolean menu = "more".equals(key);
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setContentDescription(LABELS[i]);
            item.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            FrameLayout box = new FrameLayout(this);
            int size = Ui.dp(menu ? 48 : 26);
            item.addView(box, new LinearLayout.LayoutParams(menu ? size : Ui.dp(46), size));
            IconView icon = new IconView(this, ICONS[i], menu ? Color.WHITE : navIdle());
            int iconSize = Ui.dp(menu ? 26 : 22);
            box.addView(icon, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
            dock.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
            navItems.put(key, item);
            if (menu) {
                box.setBackground(Ui.primary(18));
                item.setOnClickListener(v -> openSheet());
                continue;
            }
            if ("chat".equals(key)) {
                chatBadge = Ui.text(this, "", 9, Color.WHITE, true);
                chatBadge.setGravity(Gravity.CENTER);
                chatBadge.setPadding(Ui.dp(4), 0, Ui.dp(4), 0);
                chatBadge.setBackground(Ui.round(0xFFCF305B, 9, 0, 0));
                chatBadge.setVisibility(View.GONE);
                box.addView(chatBadge, new FrameLayout.LayoutParams(-2, Ui.dp(16), Gravity.TOP | Gravity.END));
            }
            TextView label = Ui.text(this, LABELS[i], 10.5f, navIdle(), false);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine();
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.addView(label, new LinearLayout.LayoutParams(-1, -2));
            navIcons.put(key, icon);
            navLabels.put(key, label);
            item.setOnClickListener(v -> showTab(key));
        }
    }

    private void updateNav() {
        positionLens(true);
        for (int i = 0; i < KEYS.length; i++) {
            String key = KEYS[i];
            View item = navItems.get(key);
            if (item == null || !navIcons.containsKey(key)) continue;
            boolean active = key.equals(tab);
            int ink = active ? Ui.LAVENDER : navIdle();
            item.setSelected(active);

            navIcons.get(key).set(ICONS[i], active ? Ui.PURPLE : ink, active);
            TextView label = navLabels.get(key);
            label.setTextColor(ink);
            label.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            item.animate().translationY(active ? -Ui.dp(1) : 0).setDuration(160).start();
        }
    }

    void updateBadge() {
        if (chatBadge == null) return;
        int n = (Session.loggedIn() && !"chat".equals(tab)) ? ChatRepo.unread(this) : 0;
        chatBadge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        chatBadge.setText(n > 99 ? "99+" : String.valueOf(n));
    }

    // ----------------------------------------------------------------- sheet

    private void openSheet() {
        if (sheetOpen) return;
        sheetOpen = true;
        sheetLayer.removeAllViews();
        sheetLayer.setVisibility(View.VISIBLE);
        View scrim = new View(this);
        scrim.setBackgroundColor(0xAA000000);
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeSheet(); }
        });
        sheetLayer.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(new LiquidSurface(28, false, Ui.PURPLE, true));
        panel.setPadding(Ui.dp(18), Ui.dp(12), Ui.dp(18), Ui.dp(18) + insetBottom);
        panel.setClickable(true);

        View grab = new View(this);
        grab.setBackground(Ui.round(0x55FFFFFF, 3, 0, 0));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(4));
        gp.gravity = Gravity.CENTER_HORIZONTAL;
        panel.addView(grab, gp);

        TextView title = Ui.text(this, "Semua fitur", 20, Color.WHITE, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = Ui.dp(14);
        panel.addView(title, tp);
        panel.addView(Ui.text(this, "Tontonan, komunitas, dan akun", 12, Ui.MUTED, false));

        ArrayList<Object[]> items = new ArrayList<>();
        items.add(new Object[]{IconView.CHAT, "Global Chat", "Ngobrol bareng", "chat"});
        items.add(new Object[]{IconView.TROPHY, "Clan", "Peringkat clan", "clans"});
        items.add(new Object[]{IconView.BELL, "Notifikasi", "Pengumuman", "notif"});
        items.add(new Object[]{IconView.USER, "Profil", "Akun & statistik", "profile"});
        items.add(new Object[]{IconView.BAG, "Market", "Border, badge, stiker", "market"});
        items.add(new Object[]{IconView.TARGET, "Misi", "Harian & mingguan", "missions"});
        items.add(new Object[]{IconView.STAR, "Pangkat", "16 tingkatan rank", "rank"});
        items.add(new Object[]{IconView.STAR, "Donate", "Dukung NexaStream via QRIS", "donate"});
        items.add(new Object[]{IconView.TROPHY, "Papan Peringkat", "EXP, donatur, dan waktu nonton", "leaderboard"});
        items.add(new Object[]{IconView.CHAT, "Pesan", "Chat pribadi", "dm"});
        items.add(new Object[]{IconView.STAR, "Mode Film", "Buka katalog film", "film"});
        items.add(new Object[]{IconView.BOOKMARK, "Komik", "Baca manga dan komik", "komik"});
        items.add(new Object[]{IconView.PLAY, "Drama", "DramaBox dan PineDrama", "drama"});
        items.add(new Object[]{IconView.STAR, "NexaFish", "Mini game memancing", "fish"});
        if (Session.isStaff()) items.add(new Object[]{IconView.SHIELD, "Admin Panel", "Khusus staf", "admin"});

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(grid);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        int columns = getResources().getConfiguration().screenWidthDp >= 540 ? 2 : 1;
        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                rp.topMargin = Ui.dp(12);
                grid.addView(row, rp);
            }
            Object[] it = items.get(i);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
            if (i % columns != 0) tl.leftMargin = Ui.dp(10);
            row.addView(tile((Integer) it[0], (String) it[1], (String) it[2], (String) it[3]), tl);
        }
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(-1, Math.max(1, (int) ((rootFrame.getHeight() - insetTop) * .88f)), Gravity.BOTTOM);
        sheetLayer.addView(panel, pl);
        panel.setTranslationY(Ui.dp(500));
        panel.animate().translationY(0).setDuration(220).start();
        scrim.setAlpha(0f);
        scrim.animate().alpha(1f).setDuration(220).start();
    }

    private View tile(int icon, String title, String sub, final String action) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.HORIZONTAL);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(10), Ui.dp(10));
        boolean soon = "soon".equals(action);
        t.setBackground(Ui.round(soon ? 0x66242424 : Ui.PANEL_2, 16, 0, 0));
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Ui.round(Ui.PURPLE_DEEP, 14, 0, 0));
        badge.addView(new IconView(this, icon, soon ? 0xFF9A9A9A : Color.WHITE),
                new FrameLayout.LayoutParams(Ui.dp(24), Ui.dp(24), Gravity.CENTER));
        t.addView(badge, new LinearLayout.LayoutParams(Ui.dp(42), Ui.dp(42)));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(10), 0, 0, 0);
        tx.addView(Ui.text(this, title, 13, soon ? 0xFFB3B3B3 : Color.WHITE, true));
        TextView s = Ui.text(this, sub, 10.5f, Ui.MUTED, false);
        s.setPadding(0, Ui.dp(2), 0, 0);
        tx.addView(s);
        t.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        int un = !Session.loggedIn() ? 0 : "chat".equals(action) ? ChatRepo.unread(this) : "clans".equals(action) && ClanUnread.has ? 1 : 0;
        if (un > 0) {
            TextView dot = Ui.text(this, "clans".equals(action) ? "BARU" : (un > 99 ? "99+" : String.valueOf(un)), 10.5f, Color.WHITE, true);
            dot.setGravity(Gravity.CENTER);
            dot.setPadding(Ui.dp(6), Ui.dp(2), Ui.dp(6), Ui.dp(2));
            dot.setBackground(Ui.round(0xFFE53935, 10, 0, 0));
            t.addView(dot, new LinearLayout.LayoutParams(-2, -2));
        }
        LinearLayout.LayoutParams m = new LinearLayout.LayoutParams(0, -1, 1);
        t.setLayoutParams(m);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                closeSheetNow();
                if ("chat".equals(action)) showTab("chat");
                else if ("profile".equals(action)) showTab("profile");
                else if ("market".equals(action)) showTab("market");
                else if ("missions".equals(action)) push(new MissionsScreen(MainActivity.this));
                else if ("rank".equals(action)) push(new RankScreen(MainActivity.this));
                else if ("donate".equals(action)) push(new DonorsScreen(MainActivity.this));
                else if ("lb".equals(action)) push(new LbScreen(MainActivity.this));
                else if ("dm".equals(action)) push(new DmListScreen(MainActivity.this));
                else if ("donors".equals(action) || "leaderboard".equals(action)) push(new LeaderboardScreen(MainActivity.this));
                else if ("clans".equals(action)) push(new ClansScreen(MainActivity.this));
                else if ("notif".equals(action)) push(new AnnouncementsScreen(MainActivity.this));
                else if ("admin".equals(action)) startActivity(new Intent(MainActivity.this, AdminActivity.class));
                else if ("film".equals(action)) push(new FilmScreen(MainActivity.this));
                else if ("komik".equals(action)) push(new MangaListScreen(MainActivity.this));
                else if ("drama".equals(action)) push(new ShortDramaScreen(MainActivity.this));
                else if ("fish".equals(action)) startActivity(new Intent(MainActivity.this, FishGameActivity.class));
                else Ui.toast(MainActivity.this, "Fitur ini segera hadir.");
            }
        });
        return t;
    }

    private void closeSheet() {
        if (!sheetOpen) return;
        sheetOpen = false;
        if (sheetLayer.getChildCount() > 1) {
            sheetLayer.getChildAt(1).animate().translationY(Ui.dp(500)).setDuration(180)
                    .withEndAction(new Runnable() {
                        @Override public void run() {
                            if (!sheetOpen) { sheetLayer.setVisibility(View.GONE); sheetLayer.removeAllViews(); }
                        }
                    }).start();
        } else sheetLayer.setVisibility(View.GONE);
    }

    private void closeSheetNow() {
        sheetOpen = false;
        sheetLayer.setVisibility(View.GONE);
        sheetLayer.removeAllViews();
    }

    // ---------------------------------------------------------------- splash

    private androidx.media3.exoplayer.ExoPlayer intro;
    private final Runnable introTimeout = this::dismissSplash;

    private void buildSplash() {
        FrameLayout cover = new FrameLayout(this);
        cover.setBackgroundColor(0xff020311);
        cover.setClickable(true);
        android.view.TextureView video = new android.view.TextureView(this);
        cover.addView(video, new FrameLayout.LayoutParams(-1, -1, android.view.Gravity.CENTER));
        cover.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
            int w = r - l, h = b - t;
            if (w <= 0 || h <= 0) return;
            // Preserve the portrait artwork on phones and tablets.
            float scale = Math.min(w / 1080f, h / 1920f);
            android.graphics.Matrix matrix = new android.graphics.Matrix();
            matrix.setScale(1080f * scale / w, 1920f * scale / h, w / 2f, h / 2f);
            video.setTransform(matrix);
        });
        splash = cover;
        rootFrame.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        cover.setOnClickListener(v -> dismissSplash());
        handler.postDelayed(introTimeout, 4200);
        try {
            intro = new androidx.media3.exoplayer.ExoPlayer.Builder(this).build();
            intro.setVideoTextureView(video);
            intro.setVolume(0.45f);
            intro.addListener(new androidx.media3.common.Player.Listener() {
                @Override public void onPlaybackStateChanged(int state) {
                    if (state == androidx.media3.common.Player.STATE_ENDED) dismissSplash();
                }
                @Override public void onPlayerError(androidx.media3.common.PlaybackException error) {
                    dismissSplash();
                }
            });
            intro.setMediaItem(androidx.media3.common.MediaItem.fromUri(
                    "android.resource://" + getPackageName() + "/" + R.raw.nexa_intro));
            intro.prepare();
        } catch (RuntimeException unavailable) {
            dismissSplash();
        }
    }

    private void releaseIntro() {
        handler.removeCallbacks(introTimeout);
        if (intro != null) {
            intro.release();
            intro = null;
        }
    }

    private void dismissSplash() {
        View cover = splash;
        if (cover == null) return;
        splash = null;
        if (intro != null) intro.pause();
        cover.animate().alpha(0f).setDuration(180).withEndAction(() -> {
            releaseIntro();
            rootFrame.removeView(cover);
            if (hasWindowFocus() && !isFinishing() && !isDestroyed()) askNotifications();
        }).start();
    }
}
