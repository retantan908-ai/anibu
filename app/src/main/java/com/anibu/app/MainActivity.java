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
    private FrameLayout pillBox;
    private LinearLayout pill;
    private View lens;
    private float lensX = -1;
    private SnowView snowView;
    private SparkView sparkView;
    private String lastNavTab = "";
    private final ArrayList<android.animation.Animator> loops = new ArrayList<>();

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
    private static final String[] LABELS = {"Beranda", "Explore", "", "Chat", "Profil"};
    private static final int[] ICONS = {IconView.HOME, IconView.COMPASS, IconView.SPARKLE, IconView.CHAT, IconView.USER};
    private static int navIdle() { return Theme.blue ? 0xFF8FB0DD : Theme.P.muted; }
    private static final int NAV_ACTIVE = 0xFFFFFFFF;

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
    private long startedAt;
    int insetTop, insetBottom;

    private final Runnable chatChanged = new Runnable() {
        @Override public void run() { updateBadge(); }
    };
    private final Runnable catalogChanged = new Runnable() {
        @Override public void run() { maybeDismissSplash(); }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Theme.init(this);
        CrashLog.install(this);
        startedAt = System.currentTimeMillis();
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
        stage.setPadding(0, 0, 0, Ui.dp(92));
        column.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        buildNav();

        sparkView = new SparkView(this);
        rootFrame.addView(sparkView, new FrameLayout.LayoutParams(-1, -1));
        applyFx();

        sheetLayer = new FrameLayout(this);
        sheetLayer.setVisibility(View.GONE);
        rootFrame.addView(sheetLayer, new FrameLayout.LayoutParams(-1, -1));

        buildSplash();
        setContentView(rootFrame);
        Ui.applyInsets(column, 0, 0, 0, 0, new Ui.InsetsCallback() {
            @Override public void onInsets(int l, int t, int r, int b) {
                insetTop = t; insetBottom = b;
                if (stage != null) stage.setPadding(0, 0, 0, Ui.dp(92));
                if (navWrap != null) {
                    FrameLayout.LayoutParams navLp = (FrameLayout.LayoutParams) navWrap.getLayoutParams();
                    navLp.bottomMargin = b;
                    navWrap.setLayoutParams(navLp);
                }
            }
        });

        Catalog.listen(catalogChanged);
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
        }, 1500);
        handler.postDelayed(new Runnable() { @Override public void run() { UpdateDialog.check(MainActivity.this); } }, 4200);
        handler.postDelayed(new Runnable() { @Override public void run() { maybeDismissSplash(); } }, 1300);
        handler.postDelayed(new Runnable() { @Override public void run() { dismissSplash(); } }, 3500);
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
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
    }

    @Override protected void onPause() { super.onPause(); Notifier.stop(); }

    @Override protected void onDestroy() {
        Catalog.unlisten(catalogChanged);
        ChatRepo.unlisten(chatChanged);
        Session.unlisten(chatChanged);
        handler.removeCallbacksAndMessages(null);
        for (android.animation.Animator an : loops) an.cancel();
        loops.clear();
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
        stage.addView(in, new FrameLayout.LayoutParams(-1, -1));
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
        tab = t;
        ArrayList<Screen> old = new ArrayList<>(stack);
        stack.clear();
        swapTo(tabScreen(t), 0);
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

    private void buildNav() {
        navWrap = new FrameLayout(this);
        navWrap.setClipChildren(false);
        FrameLayout wrap = navWrap;
        FrameLayout.LayoutParams navWrapLp = new FrameLayout.LayoutParams(-1, Ui.dp(92), Gravity.BOTTOM);
        navWrapLp.bottomMargin = insetBottom;
        rootFrame.addView(wrap, navWrapLp);
        // Keep the original tabs and actions available, but hide the bottom navigation bar.
        navWrap.setVisibility(View.GONE);

        pillBox = new FrameLayout(this);
        pillBox.setBackground(Ui.glass(33, false));
        pillBox.setElevation(Ui.dp(8));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, Ui.dp(66), Gravity.BOTTOM);
        pp.setMargins(Ui.dp(12), 0, Ui.dp(12), Ui.dp(8));
        wrap.addView(pillBox, pp);
        // the "neon lens": a glowing capsule that slides (and stretches) to the chosen tab
        lens = new View(this);
        GradientDrawable lg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{(Theme.P.accent & 0xFFFFFF) | 0x99000000, (Theme.P.btn[1] & 0xFFFFFF) | 0x55000000});
        lg.setCornerRadius(Ui.dp(26)); lg.setStroke(Ui.dp(1.6f), (Theme.P.accent & 0xFFFFFF) | 0xDD000000);
        GradientDrawable lglow = new GradientDrawable();
        lglow.setCornerRadius(Ui.dp(30)); lglow.setStroke(Ui.dp(4), (Theme.P.accent & 0xFFFFFF) | 0x33000000);
        android.graphics.drawable.LayerDrawable lld = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{lglow, lg});
        lld.setLayerInset(1, Ui.dp(3), Ui.dp(3), Ui.dp(3), Ui.dp(3));
        lens.setBackground(lld);
        lens.setVisibility(View.INVISIBLE);
        pillBox.addView(lens, new FrameLayout.LayoutParams(Ui.dp(70), Ui.dp(58), Gravity.START | Gravity.CENTER_VERTICAL));
        pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pillBox.addView(pill, new FrameLayout.LayoutParams(-1, -1));

        for (int i = 0; i < KEYS.length; i++) {
            final String key = KEYS[i];
            if ("more".equals(key)) {
                pill.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.15f));
                continue;
            }
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            FrameLayout iconBox = new FrameLayout(this);
            IconView icon = new IconView(this, ICONS[i], navIdle());
            iconBox.addView(icon, new FrameLayout.LayoutParams(Ui.dp(26), Ui.dp(26), Gravity.CENTER));
            if ("chat".equals(key)) {
                chatBadge = Ui.text(this, "", 9, Color.WHITE, true);
                chatBadge.setGravity(Gravity.CENTER);
                chatBadge.setPadding(Ui.dp(4), 0, Ui.dp(4), 0);
                chatBadge.setBackground(Ui.round(0xFF676767, 8, 0, 0));
                chatBadge.setVisibility(View.GONE);
                FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, Ui.dp(16), Gravity.TOP | Gravity.END);
                bp.setMargins(0, 0, Ui.dp(2), 0);
                iconBox.addView(chatBadge, bp);
            }
            item.addView(iconBox, new LinearLayout.LayoutParams(Ui.dp(46), Ui.dp(28)));
            TextView label = Ui.text(this, LABELS[i], 11, navIdle(), false);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = Ui.dp(3);
            item.addView(label, lp);
            navItems.put(key, item);
            navIcons.put(key, icon);
            navLabels.put(key, label);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showTab(key); }
            });
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, -1, 1);
            ip.setMargins(Ui.dp(3), Ui.dp(6), Ui.dp(3), Ui.dp(6));
            pill.addView(item, ip);
        }

        final View pulse = new View(this);
        GradientDrawable pd = new GradientDrawable();
        pd.setShape(GradientDrawable.OVAL);
        pd.setColor((Theme.P.accent & 0xFFFFFF) | 0x22000000);
        pd.setStroke(Ui.dp(2), (Theme.P.accent & 0xFFFFFF) | 0xAA000000);
        pulse.setBackground(pd);
        wrap.addView(pulse, new FrameLayout.LayoutParams(Ui.dp(76), Ui.dp(76), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        android.animation.ObjectAnimator ps = android.animation.ObjectAnimator.ofFloat(pulse, View.SCALE_X, 1f, 1.45f);
        android.animation.ObjectAnimator ps2 = android.animation.ObjectAnimator.ofFloat(pulse, View.SCALE_Y, 1f, 1.45f);
        android.animation.ObjectAnimator pa = android.animation.ObjectAnimator.ofFloat(pulse, View.ALPHA, 0.9f, 0f);
        android.animation.AnimatorSet pset = new android.animation.AnimatorSet();
        pset.playTogether(ps, ps2, pa);
        pset.setDuration(2200);
        for (android.animation.ObjectAnimator o : new android.animation.ObjectAnimator[]{ps, ps2, pa}) o.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        pset.start();
        loops.add(pset);

        FrameLayout ring = new FrameLayout(this);
        ring.setBackground(Ui.glass(38, true));
        ring.setElevation(Ui.dp(9));
        wrap.addView(ring, new FrameLayout.LayoutParams(Ui.dp(76), Ui.dp(76), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        FrameLayout button = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientRadius(Ui.dp(40));
        g.setColors(new int[]{Theme.P.light, Theme.P.accent, Theme.P.deep});
        g.setStroke(Ui.dp(2), Theme.P.light);
        button.setBackground(g);
        IconView spark = new IconView(this, IconView.SPARKLE, Color.WHITE);
        button.addView(spark, new FrameLayout.LayoutParams(Ui.dp(34), Ui.dp(34), Gravity.CENTER));
        android.animation.ObjectAnimator rot = android.animation.ObjectAnimator.ofFloat(spark, View.ROTATION, 0f, 360f);
        rot.setDuration(9000); rot.setRepeatCount(android.animation.ValueAnimator.INFINITE); rot.setInterpolator(new android.view.animation.LinearInterpolator());
        rot.start(); loops.add(rot);
        ring.addView(button, new FrameLayout.LayoutParams(Ui.dp(62), Ui.dp(62), Gravity.CENTER));
        ring.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openSheet(); }
        });
    }

    private void updateNav() {
        for (String key : KEYS) {
            IconView icon = navIcons.get(key);
            TextView label = navLabels.get(key);
            if (icon == null || label == null) continue;
            boolean sel = key.equals(tab);
            int type = ICONS[java.util.Arrays.asList(KEYS).indexOf(key)];
            icon.set(type, sel ? NAV_ACTIVE : navIdle(), sel);
            label.setTextColor(sel ? Color.WHITE : navIdle());
            View itemView = (View) label.getParent();
            if (sel) {
                itemView.setBackground(null);
                moveLens(itemView, !key.equals(lastNavTab) && lensX >= 0);
                if (!key.equals(lastNavTab)) {
                    View box = ((android.view.ViewGroup) itemView).getChildAt(0);
                    box.setScaleX(0.7f); box.setScaleY(0.7f);
                    box.animate().scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start();
                }
            } else itemView.setBackground(null);
            label.setTypeface(Typeface.DEFAULT, sel ? Typeface.BOLD : Typeface.NORMAL);
        }
        lastNavTab = tab;
    }

    /** Slide the neon lens under [item]; it stretches while travelling, then settles with a small overshoot. */
    private void moveLens(final View item, final boolean animate) {
        if (lens == null) return;
        if (item.getWidth() == 0) { item.post(new Runnable() { @Override public void run() { moveLens(item, false); } }); return; }
        final float w = item.getWidth() + Ui.dp(4), x = item.getLeft() - Ui.dp(2);
        android.view.ViewGroup.LayoutParams lp = lens.getLayoutParams();
        if (lp.width != Math.round(w)) { lp.width = Math.round(w); lens.setLayoutParams(lp); }
        lens.setVisibility(View.VISIBLE);
        lens.animate().cancel();
        if (!animate) { lens.setTranslationX(x); lens.setScaleX(1f); lensX = x; return; }
        float from = lensX;
        lensX = x;
        lens.setPivotX(w / 2f);
        lens.animate().translationX(x).setDuration(460).setInterpolator(new android.view.animation.OvershootInterpolator(1.1f)).start();
        float stretch = 1f + Math.min(0.9f, Math.abs(x - from) / (w * 3f));
        android.animation.ObjectAnimator sx = android.animation.ObjectAnimator.ofFloat(lens, View.SCALE_X, 1f, stretch, 1f);
        sx.setDuration(460);
        sx.start();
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
        panel.setBackground(Ui.topSheet(new int[]{0xFF252525, 0xFF121212}, 28, 0x88656565));
        panel.setPadding(Ui.dp(18), Ui.dp(12), Ui.dp(18), Ui.dp(18) + insetBottom);
        panel.setClickable(true);

        View grab = new View(this);
        grab.setBackground(Ui.round(0x55FFFFFF, 3, 0, 0));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(4));
        gp.gravity = Gravity.CENTER_HORIZONTAL;
        panel.addView(grab, gp);

        TextView title = Ui.text(this, "Menu NexaStream", 20, Color.WHITE, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = Ui.dp(14);
        panel.addView(title, tp);
        panel.addView(Ui.text(this, "Jelajahi semua fitur komunitas NexaStream", 12, Ui.MUTED, false));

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

        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                rp.topMargin = Ui.dp(12);
                panel.addView(row, rp);
            }
            Object[] it = items.get(i);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, Ui.dp(78), 1);
            if (i % 2 == 0) tl.rightMargin = Ui.dp(6); else tl.leftMargin = Ui.dp(6);
            row.addView(tile((Integer) it[0], (String) it[1], (String) it[2], (String) it[3]), tl);
        }
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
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
        t.setPadding(Ui.dp(12), 0, Ui.dp(10), 0);
        boolean soon = "soon".equals(action);
        t.setBackground(Ui.round(soon ? 0x66242424 : 0xCC2B2B2B, 18, 1, 0x66595959));
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Ui.round(0x55636363, 14, 0, 0));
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

    private void buildSplash() {
        FrameLayout s = new FrameLayout(this);
        s.setClickable(true);
        s.addView(new Backdrop(this), new FrameLayout.LayoutParams(-1, -1));
        s.addView(new SplashArt(this, -62), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout logo = new FrameLayout(this);
        FrameLayout disc = new FrameLayout(this);
        disc.setBackground(Ui.grad(new int[]{Theme.P.accent, Theme.P.deep, Theme.P.bgBot}, GradientDrawable.Orientation.TL_BR, 40, 2, Theme.P.light));
        disc.setElevation(Ui.dp(10));
        disc.addView(new CrownMarkView(this), new FrameLayout.LayoutParams(Ui.dp(46), Ui.dp(38), Gravity.CENTER));
        logo.addView(disc, new FrameLayout.LayoutParams(Ui.dp(84), Ui.dp(84), Gravity.CENTER));
        box.addView(logo, new LinearLayout.LayoutParams(Ui.dp(150), Ui.dp(150)));
        pulse(disc, 1f, 1.07f, 1f, 1f, 1100);
        disc.setScaleX(0f); disc.setScaleY(0f);
        disc.animate().scaleX(1f).scaleY(1f).setDuration(700).setInterpolator(new android.view.animation.OvershootInterpolator(2.6f)).start();

        TextView brand = Ui.text(this, "NEXASTREAM", 36, Color.WHITE, true);
        brand.setTypeface(Typeface.create("sans-serif-black", Typeface.ITALIC));
        brand.setLetterSpacing(0.06f);
        Shimmer.text(brand, 200, Theme.P.shimmer);
        brand.setAlpha(0f); brand.setTranslationY(Ui.dp(18));
        brand.animate().alpha(1f).translationY(0f).setStartDelay(300).setDuration(700).start();
        box.addView(brand);
        TextView tag = Ui.text(this, "Anime • Friends • More ✦", 13, 0xFFBFEFE6, false);
        tag.setPadding(0, Ui.dp(4), 0, Ui.dp(28));
        tag.setAlpha(0f);
        tag.animate().alpha(1f).setStartDelay(650).setDuration(700).start();
        box.addView(tag);

        FrameLayout track = new FrameLayout(this);
        track.setBackground(Ui.round(0x2AFFFFFF, 4, 0, 0));
        final View fill = new View(this);
        fill.setBackground(Ui.grad(new int[]{Theme.P.btn[0], Theme.P.btn[1], Theme.P.gold},
                GradientDrawable.Orientation.LEFT_RIGHT, 4, 0, 0));
        final int trackW = Ui.dp(190);
        track.addView(fill, new FrameLayout.LayoutParams(Ui.dp(80), -1));
        box.addView(track, new LinearLayout.LayoutParams(trackW, Ui.dp(6)));
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(1100);
        va.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        va.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        final int fw = Ui.dp(80);
        va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(android.animation.ValueAnimator a) {
                fill.setTranslationX((trackW + fw) * (float) a.getAnimatedValue() - fw);
            }
        });
        va.start();
        splashAnims.add(va);
        final String[] tips = {"Menyiapkan dunia anime…", "Memanggil para waifu…", "Menyalakan lampu bioskop…", "Mengumpulkan serpihan salju ❄", "Hampir siap!"};
        final TextView st = Ui.text(this, tips[0], 12, 0xFFA5D8CF, false);
        st.setPadding(0, Ui.dp(14), 0, 0);
        box.addView(st);
        final Runnable[] tipRun = new Runnable[1];
        tipRun[0] = new Runnable() {
            int n = 0;
            @Override public void run() {
                if (splash == null) return;
                n = (n + 1) % tips.length;
                st.animate().alpha(0f).setDuration(160).withEndAction(new Runnable() {
                    @Override public void run() { st.setText(tips[n]); st.animate().alpha(1f).setDuration(220).start(); }
                }).start();
                handler.postDelayed(tipRun[0], 1000);
            }
        };
        handler.postDelayed(tipRun[0], 1000);
        s.addView(box, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        splash = s;
        rootFrame.addView(splash, new FrameLayout.LayoutParams(-1, -1));
    }

    private final ArrayList<android.animation.Animator> splashAnims = new ArrayList<>();

    private void pulse(View v, float s0, float s1, float a0, float a1, long ms) {
        android.animation.PropertyValuesHolder x = android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, s0, s1);
        android.animation.PropertyValuesHolder y = android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, s0, s1);
        android.animation.PropertyValuesHolder a = android.animation.PropertyValuesHolder.ofFloat(View.ALPHA, a0, a1);
        android.animation.ObjectAnimator o = android.animation.ObjectAnimator.ofPropertyValuesHolder(v, x, y, a);
        o.setDuration(ms);
        o.setRepeatCount(android.animation.ObjectAnimator.INFINITE);
        o.setRepeatMode(android.animation.ObjectAnimator.REVERSE);
        o.start();
        splashAnims.add(o);
    }

    private void maybeDismissSplash() {
        if (splash == null) return;
        if (System.currentTimeMillis() - startedAt < 1200) return;
        if (Catalog.loaded || Catalog.failed) dismissSplash();
    }

    private void dismissSplash() {
        final View s = splash;
        if (s == null) return;
        splash = null;
        s.animate().alpha(0f).setDuration(350).withEndAction(new Runnable() {
            @Override public void run() {
                rootFrame.removeView(s);
                for (android.animation.Animator a : splashAnims) a.cancel();
                splashAnims.clear();
            }
        }).start();
    }
}
