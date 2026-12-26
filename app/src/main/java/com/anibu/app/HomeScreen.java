package com.anibu.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


import java.util.ArrayList;
import java.util.HashSet;

/** Beranda: header, profile card, banner, Trending Anime, Clan Teratas and Global Chat. */
final class HomeScreen extends Screen {
    // eyebrow, title, subtitle, button, action
    private static final String[][] SLIDES = {
            {"Welcome to", "NEXASTREAM", "Your Ultimate Anime Hub", "Explore Now", "explore"},
            {"Lagi ramai", "Trending Anime", "Anime paling banyak ditonton", "Lihat Anime", "explore"},
            {"Komunitas", "Clan NexaStream", "Gabung, bersaing, dan naik peringkat", "Lihat Clan", "clans"},
            {"Ngobrol", "Global Chat", "Diskusi anime bareng pengguna lain", "Buka Chat", "chat"},
            {"Koleksi", "Collection Point", "Kumpulkan poin dari aktivitasmu", "Profil Saya", "profile"},
            {"Streaming", "Nonton Sekarang", "Pilih anime, pilih server, langsung putar", "Mulai", "explore"}
    };

    private LinearLayout col, profileCard, trendRow, clanBox, chatBox, dots, bannerText, avatarSlot;
    private FrameLayout clanFrame;
    private TextView chatCount, notifBadge, clanWatermark;
    private SwipeFrame banner;
    private ImageView bannerArt;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<Anime> statsList = new ArrayList<>();
    private final ArrayList<Anime> trending = new ArrayList<>();
    private final ArrayList<Object[]> clans = new ArrayList<>(); // name, tag, level
    private int slide;
    private int notifCount;
    private long statsAt, clansAt, notifAt;
    private boolean visible;
    private HomeExtras extras;

    HomeScreen(MainActivity a) { super(a); }

    private int dp(float v) { return Ui.dp(v); }

    private TextView t(String s, float sp, int color, boolean bold) { return Ui.text(act, s, sp, color, bold); }

    private final Runnable auto = new Runnable() {
        @Override public void run() {
            if (!visible) return;
            setSlide((slide + 1) % SLIDES.length, true);
            handler.postDelayed(this, 5500);
        }
    };
    private final Runnable onSession = new Runnable() {
        @Override public void run() { renderAvatar(); renderProfile(); renderChat(); }
    };
    private final Runnable onChat = new Runnable() {
        @Override public void run() { renderChat(); }
    };
    private final Runnable onCatalog = new Runnable() {
        @Override public void run() { rebuildTrending(); if (extras != null) extras.refresh(); }
    };

    // ----------------------------------------------------------------- build

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(2), dp(16), dp(10));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));

        buildHeader();
        buildProfileCard();
        buildBanner();
        buildAnnouncement();
        buildShortcuts();
        buildTrendingSection();
        extras = new HomeExtras(act, col);
        buildBottomCards();
        FrameLayout root = new FrameLayout(act);
        root.addView(new AuroraView(act, false), new FrameLayout.LayoutParams(-1, -1));
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        return root;
    }

    private void gap(int h) { col.addView(new View(act), new LinearLayout.LayoutParams(1, dp(h))); }

    private View circleButton(int icon, final Runnable click) {
        FrameLayout b = new FrameLayout(act);
        b.setBackground(Ui.circle(0xB01F1F1F, 1, 0x66595959));
        b.addView(new IconView(act, icon, Color.WHITE), new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { click.run(); }
        });
        return b;
    }

    private void buildHeader() {
        FrameLayout h = new FrameLayout(act);

        FrameLayout logo = new FrameLayout(act);
        CrownMarkView crown = new CrownMarkView(act);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(24), dp(20), Gravity.TOP | Gravity.START);
        cp.leftMargin = dp(38);
        logo.addView(crown, cp);
        TextView brand = t("NEXASTREAM", 24, Color.WHITE, true);
        brand.setTypeface(Typeface.create("sans-serif-black", Typeface.ITALIC));
        brand.setLetterSpacing(0.02f);
        Shimmer.text(brand, 150, Theme.P.shimmer);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        bp.topMargin = dp(14);
        logo.addView(brand, bp);
        TextView tag = t("Anime • Friends • More ✦", 11, Theme.P.light, false);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        tp.topMargin = dp(52);
        logo.addView(tag, tp);
        h.addView(logo, new FrameLayout.LayoutParams(dp(190), dp(70), Gravity.START | Gravity.CENTER_VERTICAL));

        LinearLayout right = new LinearLayout(act);
        right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        right.addView(circleButton(IconView.SEARCH, new Runnable() {
            @Override public void run() { act.showTab("explore"); }
        }), new LinearLayout.LayoutParams(dp(46), dp(46)));

        FrameLayout bellBox = new FrameLayout(act);
        bellBox.setClipChildren(false);
        bellBox.addView(circleButton(IconView.BELL, new Runnable() {
            @Override public void run() { act.push(new AnnouncementsScreen(act)); }
        }), new FrameLayout.LayoutParams(dp(46), dp(46)));
        notifBadge = t("", 10, Color.WHITE, true);
        notifBadge.setGravity(Gravity.CENTER);
        notifBadge.setPadding(dp(4), 0, dp(4), 0);
        notifBadge.setBackground(Ui.round(0xFF676767, 9, 0, 0));
        notifBadge.setVisibility(View.GONE);
        FrameLayout.LayoutParams nb = new FrameLayout.LayoutParams(-2, dp(18), Gravity.TOP | Gravity.END);
        nb.setMargins(0, -dp(2), -dp(4), 0);
        bellBox.addView(notifBadge, nb);
        LinearLayout.LayoutParams bellLp = new LinearLayout.LayoutParams(dp(46), dp(46));
        bellLp.leftMargin = dp(10);
        right.addView(bellBox, bellLp);

        avatarSlot = new LinearLayout(act);
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        avLp.leftMargin = dp(10);
        right.addView(avatarSlot, avLp);
        h.addView(right, new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.CENTER_VERTICAL));
        col.addView(h, new LinearLayout.LayoutParams(-1, dp(72)));
        gap(8);
    }

    private void renderAvatar() {
        avatarSlot.removeAllViews();
        FrameLayout box = new FrameLayout(act);
        box.setClipChildren(false);
        if (Session.loggedIn() && Session.me != null) {
            box.addView(new AvatarView(act, 46).bind(Session.me.username, Session.photo, Session.me.border, Session.me.bf),
                    new FrameLayout.LayoutParams(dp(46), dp(46), Gravity.CENTER));
        } else {
            box.setBackground(Ui.circle(0xFF303030, 2, 0xFFCCCCCC));
            box.addView(new ProfileAvatarView(act), new FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER));
        }
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.showTab("profile"); }
        });
        avatarSlot.addView(box, new LinearLayout.LayoutParams(-1, -1));
    }

    private void buildProfileCard() {
        profileCard = new LinearLayout(act);
        profileCard.setOrientation(LinearLayout.VERTICAL);
        profileCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        profileCard.setBackground(Ui.grad(new int[]{0xE6262626, 0xE6151515, 0xE6282828},
                GradientDrawable.Orientation.TL_BR, 22, 1, Ui.STROKE));
        profileCard.setElevation(dp(4));
        profileCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.showTab("profile"); }
        });
        col.addView(profileCard, new LinearLayout.LayoutParams(-1, -2));
        gap(14);
    }

    private void renderProfile() {
        profileCard.removeAllViews();
        boolean in = Session.loggedIn() && Session.me != null;
        Session.Profile p = in ? Session.me : null;

        LinearLayout top = new LinearLayout(act);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout av = new FrameLayout(act);
        av.setClipChildren(false);
        if (in) {
            av.addView(new AvatarView(act, 76).bind(p.username, Session.photo, p.border, p.bf),
                    new FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER));
        } else {
            av.setBackground(Ui.circle(0xFF171717, 3, 0xFFA7A7A7));
            av.addView(new ProfileAvatarView(act), new FrameLayout.LayoutParams(dp(68), dp(68), Gravity.CENTER));
        }
        top.addView(av, new LinearLayout.LayoutParams(dp(84), dp(84)));

        LinearLayout info = new LinearLayout(act);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(14), 0, dp(6), 0);

        LinearLayout nameRow = new LinearLayout(act);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = t(in ? p.username : "Tamu NexaStream", 22, Color.WHITE, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        nameRow.addView(name, new LinearLayout.LayoutParams(-2, -2));
        if (in && p.verified) {
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(dp(20), dp(20));
            vp.leftMargin = dp(6);
            nameRow.addView(new IconView(act, IconView.CHECK, Color.WHITE), vp);
        }
        info.addView(nameRow);

        LinearLayout lvRow = new LinearLayout(act);
        lvRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout pill = new LinearLayout(act);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(8), dp(4), dp(10), dp(4));
        pill.setBackground(Ui.round(0x66383838, 12, 1, 0x886F6F6F));
        pill.addView(new IconView(act, IconView.STAR, Color.WHITE), new LinearLayout.LayoutParams(dp(14), dp(14)));
        TextView lv = t("Lv. " + (in ? p.level() : 1), 13, Color.WHITE, true);
        lv.setPadding(dp(5), 0, 0, 0);
        pill.addView(lv);
        lvRow.addView(pill);
        if (in && !p.clanTag.isEmpty()) {
            TextView dot = t("•", 14, Ui.MUTED, false);
            dot.setPadding(dp(8), 0, dp(8), 0);
            lvRow.addView(dot);
            lvRow.addView(new CrownMarkView(act), new LinearLayout.LayoutParams(dp(18), dp(15)));
            TextView tag = t(p.clanTag, 14, Ui.GOLD, true);
            tag.setPadding(dp(4), 0, 0, 0);
            lvRow.addView(tag);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(6);
        info.addView(lvRow, lp);

        String bioText = in ? (p.bio.isEmpty() ? "Belum ada bio" : p.bio) : "Masuk untuk membuat profilmu";
        TextView bio = t("「" + bioText + "」", 13, 0xFFC4C4C4, false);
        bio.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
        bio.setSingleLine(true);
        bio.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams bpp = new LinearLayout.LayoutParams(-2, -2);
        bpp.topMargin = dp(7);
        info.addView(bio, bpp);
        top.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(new IconView(act, IconView.CHEVRON, Ui.PURPLE), new LinearLayout.LayoutParams(dp(22), dp(22)));
        profileCard.addView(top);

        LinearLayout stats = new LinearLayout(act);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(statBox(IconView.STAR, "EXP", in ? p.exp : 0, 1f, false));
        stats.addView(statBox(IconView.COIN, "Anicoin", in ? p.anicoin : 0, 1f, true));
        stats.addView(statBox(IconView.DIAMOND, "Collection Point", in ? p.points : 0, 1.3f, true));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(12);
        profileCard.addView(stats, sp);
        if (in) {
            LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-1, -2);
            lbp.topMargin = dp(12);
            profileCard.addView(LevelBar.make(act, p.exp), lbp);
        }
    }

    private View statBox(int icon, String label, long value, float weight, boolean leftGap) {
        LinearLayout b = new LinearLayout(act);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(9), dp(9), dp(6), dp(9));
        b.setBackground(Ui.round(0x662C2C2C, 16, 1, 0x55484848));
        b.addView(new IconView(act, icon, Color.WHITE), new LinearLayout.LayoutParams(dp(26), dp(26)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(7), 0, 0, 0);
        TextView l = t(label, 10.5f, 0xFFDEDEDE, false);
        l.setSingleLine(true);
        tx.addView(l);
        TextView v = t(Ui.compact(value), 19, Color.WHITE, true);
        v.setPadding(0, dp(2), 0, 0);
        tx.addView(v);
        b.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, weight);
        if (leftGap) p.leftMargin = dp(7);
        b.setLayoutParams(p);
        return b;
    }

    // ---------------------------------------------------------------- banner

    /** Latest announcement shown right on Beranda. */
    private void buildAnnouncement() {
        final LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(Ui.glass(10, false));
        card.setVisibility(View.GONE);
        col.addView(card, new LinearLayout.LayoutParams(-1, -2));
        gap(12);
        annCard = card;
        loadAnnouncement();
    }

    private LinearLayout annCard;

    /** (Re)loads the announcement card; hides it when there is none left (e.g. staff deleted it). */
    private void loadAnnouncement() {
        final LinearLayout card = annCard;
        if (card == null) return;
        Net.get("/announcements", (res, err) -> {
            if (res == null) return;
            org.json.JSONArray a = res.optJSONArray("items");
            if (a == null || a.length() == 0) { card.removeAllViews(); card.setVisibility(View.GONE); return; }
            org.json.JSONObject o = a.optJSONObject(0);
            card.removeAllViews();
            LinearLayout head = new LinearLayout(act);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(t("📢  Pengumuman", 15, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
            TextView info = t("Info", 11, 0xFFDDDDDD, true);
            info.setPadding(dp(10), dp(4), dp(10), dp(4));
            info.setBackground(Ui.round(0x33FFFFFF, 12, 0, 0));
            head.addView(info);
            card.addView(head);
            TextView ti = t(o.optString("title"), 14, Color.WHITE, true);
            ti.setPadding(0, dp(8), 0, dp(2));
            card.addView(ti);
            TextView bd = t(o.optString("body"), 13, 0xFFD0D0D0, false);
            bd.setMaxLines(3);
            bd.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(bd);
            TextView more = t("Selengkapnya ›", 12.5f, 0xFFFFFFFF, true);
            more.setPadding(0, dp(8), 0, 0);
            card.addView(more);
            card.setOnClickListener(v -> act.push(new AnnouncementsScreen(act)));
            card.setVisibility(View.VISIBLE);
        });
    }

    private void buildBanner() {
        banner = new SwipeFrame(act, new SwipeFrame.OnSwipe() {
            @Override public void swipe(int dir) {
                setSlide((slide + dir + SLIDES.length) % SLIDES.length, true);
                restartAuto();
            }
        });
        banner.setBackground(Ui.grad(new int[]{0xFF232323, 0xFF161616, 0xFF2F2F2F},
                GradientDrawable.Orientation.TL_BR, 22, 1, Ui.STROKE));
        Ui.clip(banner, 22);
        bannerArt = new ImageView(act);
        bannerArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        banner.addView(bannerArt, new FrameLayout.LayoutParams(dp(200), -1, Gravity.END));
        View fade = new View(act);
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF1A1A1A, 0xF01A1A1A, 0x001A1A1A}));
        banner.addView(fade, new FrameLayout.LayoutParams(dp(270), -1, Gravity.START));
        bannerText = new LinearLayout(act);
        bannerText.setOrientation(LinearLayout.VERTICAL);
        bannerText.setGravity(Gravity.CENTER_VERTICAL);
        bannerText.setPadding(dp(20), dp(14), dp(20), dp(14));
        banner.addView(bannerText, new FrameLayout.LayoutParams(-1, -1));
        col.addView(banner, new LinearLayout.LayoutParams(-1, dp(176)));

        dots = new LinearLayout(act);
        dots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dp1 = new LinearLayout.LayoutParams(-1, dp(14));
        dp1.topMargin = dp(10);
        col.addView(dots, dp1);
        gap(14);
        fillSlide(0);
        renderDots();
    }

    private void setSlide(int i, boolean animate) {
        slide = i;
        if (animate) {
            bannerText.setAlpha(0f);
            bannerArt.setAlpha(0.2f);
        }
        fillSlide(i);
        renderDots();
        applyArt();
        if (animate) {
            bannerText.animate().alpha(1f).setDuration(240).start();
            bannerArt.animate().alpha(0.95f).setDuration(320).start();
        }
    }

    private void applyArt() {
        ArrayList<Anime> withArt = new ArrayList<>();
        for (Anime a : trending) withArt.add(a);
        if (withArt.isEmpty()) { bannerArt.setImageDrawable(null); return; }
        Anime a = withArt.get(slide % withArt.size());
        Ui.poster(bannerArt, a, dp(300), false);
    }

    private void renderDots() {
        dots.removeAllViews();
        for (int i = 0; i < SLIDES.length; i++) {
            View d = new View(act);
            boolean on = i == slide;
            d.setBackground(Ui.round(on ? 0xFF7D7D7D : 0x55FFFFFF, 4, 0, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(on ? dp(22) : dp(7), dp(7));
            lp.setMargins(dp(3), 0, dp(3), 0);
            dots.addView(d, lp);
        }
    }

    private void fillSlide(int i) {
        bannerText.removeAllViews();
        final String[] s = SLIDES[i];
        if (i == 0) {
            bannerText.addView(t("Welcome to", 18, Color.WHITE, true));
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.TOP);
            TextView brand = t("NEXASTREAM", 32, Color.WHITE, true);
            brand.setTypeface(Typeface.create("sans-serif-black", Typeface.ITALIC));
            Ui.gradientText(brand, 150, 0xFF8B8B8B, 0xFF4A4A4A);
            row.addView(brand);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(36), dp(29));
            cp.leftMargin = dp(2);
            row.addView(new CrownMarkView(act), cp);
            bannerText.addView(row);
            TextView sub = t("→  Your Ultimate Anime Hub  ←", 13, Color.WHITE, false);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
            sp.topMargin = dp(6);
            bannerText.addView(sub, sp);
        } else {
            bannerText.addView(t(s[0].toUpperCase(), 11, 0xFFCCCCCC, true));
            TextView title = t(s[1], 26, Color.WHITE, true);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
            tp.topMargin = dp(4);
            bannerText.addView(title, tp);
            TextView sub = t(s[2], 13, 0xFFDEDEDE, false);
            sub.setMaxWidth(dp(200));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
            sp.topMargin = dp(6);
            bannerText.addView(sub, sp);
        }
        TextView btn = t(s[3] + "   →", 14, Color.WHITE, true);
        btn.setPadding(dp(18), dp(10), dp(18), dp(10));
        btn.setBackground(Ui.grad(new int[]{0xFF646464, 0xFF4A4A4A}, GradientDrawable.Orientation.LEFT_RIGHT,
                22, 1, 0xFFAFAFAF));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.topMargin = dp(14);
        bannerText.addView(btn, bp);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runAction(s[4]); }
        });
    }

    private void runAction(String a) {
        if ("clans".equals(a)) act.push(new ClansScreen(act));
        else act.showTab(a);
    }

    private void restartAuto() {
        handler.removeCallbacks(auto);
        if (visible) handler.postDelayed(auto, 5500);
    }

    // -------------------------------------------------------------- trending

    private View tile(int icon, String label, int iconDp, final Runnable go, int idx) {
        LinearLayout tile = new LinearLayout(act);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(4), dp(10), dp(4), dp(10));
        tile.setBackground(Ui.glass(16, false));
        final IconView em = new IconView(act, icon, 0xFFFFFFFF);
        tile.addView(em, new LinearLayout.LayoutParams(dp(iconDp), dp(iconDp)));
        TextView lb = t(label, 11, Theme.P.light, true);
        lb.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(5);
        tile.addView(lb, lp);
        tile.setOnClickListener(v -> go.run());
        tile.setScaleX(0f); tile.setScaleY(0f); tile.setAlpha(0f);
        tile.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(100L + idx * 70L).setDuration(420)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
        final android.animation.ObjectAnimator bob = android.animation.ObjectAnimator.ofFloat(em, View.TRANSLATION_Y, 0f, -dp(3), 0f);
        bob.setDuration(2400 + idx * 170L);
        bob.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        em.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { if (!bob.isStarted()) bob.start(); }
            @Override public void onViewDetachedFromWindow(View v) { bob.cancel(); }
        });
        return tile;
    }

    /** Bento layout: one big Chat tile beside two stacked tiles, then a row of five small ones. */
    private void buildShortcuts() {
        gap(6);
        col.addView(t("Jelajahi", 17, Color.WHITE, true), new LinearLayout.LayoutParams(-2, -2));
        gap(10);
        int unread = Session.loggedIn() ? ChatRepo.unread(act) : 0;
        LinearLayout top = new LinearLayout(act);
        View big = tile(IconView.CHAT, unread > 0 ? "Global Chat · " + unread + " baru" : "Global Chat", 46, () -> act.showTab("chat"), 0);
        top.addView(big, new LinearLayout.LayoutParams(0, dp(150), 1.25f));
        LinearLayout side = new LinearLayout(act);
        side.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(-1, 0, 1);
        s1.bottomMargin = dp(4);
        side.addView(tile(IconView.PEOPLE, "Nobar", 28, () -> act.push(new RoomsScreen(act)), 1), s1);
        LinearLayout.LayoutParams s2 = new LinearLayout.LayoutParams(-1, 0, 1);
        s2.topMargin = dp(4);
        side.addView(tile(IconView.BOOK, "Komik", 28, () -> act.push(new MangaListScreen(act)), 2), s2);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(150), 1);
        sp.leftMargin = dp(8);
        top.addView(side, sp);
        col.addView(top, new LinearLayout.LayoutParams(-1, -2));
        gap(8);
        LinearLayout bot = new LinearLayout(act);
        int[] smallIc = {IconView.FILM, IconView.CLAPPER, IconView.TARGET, IconView.TROPHY, IconView.HEART, IconView.BAG};
        String[] smallLb = {"Film", "Drama", "Misi", "Rank", "Afinitas", "Market"};
        for (int i = 0; i < smallLb.length; i++) {
            final int k = i;
            View tl = tile(smallIc[i], smallLb[i], 24, () -> {
                switch (k) {
                    case 0: act.push(new FilmScreen(act)); break;
                    case 1: act.push(new ShortDramaScreen(act)); break;
                    case 2: act.push(new MissionsScreen(act)); break;
                    case 3: act.push(new LeaderboardScreen(act)); break;
                    case 4: act.push(new AffinityScreen(act)); break;
                    default: act.showTab("market");
                }
            }, 3 + i);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, -2, 1);
            bp.setMargins(i == 0 ? 0 : dp(3), 0, i == smallLb.length - 1 ? 0 : dp(3), 0);
            bot.addView(tl, bp);
        }
        col.addView(bot, new LinearLayout.LayoutParams(-1, -2));
        gap(14);
    }

    private void buildQuickActions() {
        gap(14);
        LinearLayout card = new LinearLayout(act);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(Ui.grad(new int[]{0xEE232323, 0xEE161616, 0xEE2D2D2D},
                GradientDrawable.Orientation.LEFT_RIGHT, 22, 1.2f, 0x88727272));
        FrameLayout icon = new FrameLayout(act);
        icon.setBackground(Ui.round(0xFF646464, 14, 1, 0xFFAFAFAF));
        icon.addView(new IconView(act, IconView.CHAT, Color.WHITE),
                new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        card.addView(icon, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(13), 0, dp(8), 0);
        tx.addView(t("Global Chat", 17, Color.WHITE, true));
        tx.addView(t("Ngobrol dengan semua pengguna NexaStream", 12, 0xFFCCCCCC, false));
        card.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        int unreadChat = Session.loggedIn() ? ChatRepo.unread(act) : 0;
        if (unreadChat > 0) {
            TextView dot = t(unreadChat > 99 ? "99+" : unreadChat + " baru", 11, Color.WHITE, true);
            dot.setGravity(Gravity.CENTER);
            dot.setPadding(dp(8), dp(3), dp(8), dp(3));
            dot.setBackground(Ui.round(0xFFE53935, 10, 0, 0));
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2);
            dl.rightMargin = dp(8);
            card.addView(dot, dl);
        }
        card.addView(new IconView(act, IconView.CHEVRON, 0xFFDFDFDF),
                new LinearLayout.LayoutParams(dp(22), dp(22)));
        card.setOnClickListener(v -> act.showTab("chat"));
        col.addView(card, new LinearLayout.LayoutParams(-1, dp(86)));
        gap(16);
    }

    private void buildTrendingSection() {
        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(new IconView(act, IconView.SPARKLE, 0xFFA5A5A5), new LinearLayout.LayoutParams(dp(26), dp(26)));
        TextView title = t("Trending Anime", 20, Color.WHITE, true);
        title.setPadding(dp(8), 0, 0, 0);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView all = t("Lihat Semua", 14, 0xFFB2B2B2, false);
        head.addView(all);
        head.addView(new IconView(act, IconView.CHEVRON, 0xFFB2B2B2), new LinearLayout.LayoutParams(dp(18), dp(18)));
        head.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.showTab("explore"); }
        });
        col.addView(head, new LinearLayout.LayoutParams(-1, dp(32)));
        gap(10);

        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        trendRow = new LinearLayout(act);
        trendRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(trendRow, new ViewGroup.LayoutParams(-2, -2));
        col.addView(hs, new LinearLayout.LayoutParams(-1, dp(156)));
        gap(16);
        rebuildTrending();
    }

    private void rebuildTrending() {
        if (trendRow == null) return;
        trending.clear();
        HashSet<String> have = new HashSet<>();
        for (Anime a : statsList) { if (Catalog.isHidden(a.slug)) continue; trending.add(a); have.add(a.slug); }
        if (trending.size() < 12) trending.addAll(Catalog.dailyPick(12 - trending.size(), have));
        trendRow.removeAllViews();
        if (trending.isEmpty()) {
            if (Catalog.failed) trendRow.addView(messageCard("Katalog belum bisa dimuat.  Ketuk untuk coba lagi", new Runnable() {
                @Override public void run() { Catalog.load(true); rebuildTrending(); }
            }));
            else for (int i = 0; i < 4; i++) trendRow.addView(skeleton());
            applyArt();
            return;
        }
        for (Anime a : trending) trendRow.addView(trendCard(a));
        applyArt();
    }

    private View messageCard(String msg, final Runnable click) {
        TextView m = t(msg, 13, Ui.MUTED, false);
        m.setGravity(Gravity.CENTER);
        m.setPadding(dp(16), dp(12), dp(16), dp(12));
        m.setBackground(Ui.round(0x66242424, 16, 1, 0x55595959));
        m.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { click.run(); }
        });
        return m;
    }

    private View skeleton() {
        View v = new View(act);
        v.setBackground(Ui.round(0x66242424, 15, 1, 0x55595959));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(102), dp(152));
        lp.rightMargin = dp(10);
        v.setLayoutParams(lp);
        return v;
    }

    private View trendCard(final Anime a) {
        FrameLayout card = new FrameLayout(act);
        card.setBackground(Ui.round(0xFF181818, 15, 1.2f, 0xAA727272));
        FrameLayout.LayoutParams inset = new FrameLayout.LayoutParams(-1, -1);
        inset.setMargins(dp(1), dp(1), dp(1), dp(1));
        ImageView iv = new ImageView(act);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(Ui.grad(new int[]{0xFF303030, 0xFF121212}, GradientDrawable.Orientation.TL_BR, 0, 0, 0));
        card.addView(iv, inset);
        Ui.clip(iv, 14);
        View shade = new View(act);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00000000, 0x22000000, 0xEE0A0A0A}));
        card.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        Ui.clip(shade, 15);

        LinearLayout info = new LinearLayout(act);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(9), 0, dp(8), dp(9));
        TextView title = t(a.title, 12.5f, Color.WHITE, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(title);
        LinearLayout views = new LinearLayout(act);
        views.setGravity(Gravity.CENTER_VERTICAL);
        views.addView(new IconView(act, IconView.PLAY, 0xFF949494), new LinearLayout.LayoutParams(dp(13), dp(13)));
        TextView count = t(Ui.compact(a.views), 12.5f, 0xFFA5A5A5, true);
        count.setPadding(dp(4), 0, 0, 0);
        views.addView(count);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-2, -2);
        vp.topMargin = dp(4);
        info.addView(views, vp);
        card.addView(info, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(102), dp(152));
        lp.rightMargin = dp(10);
        card.setLayoutParams(lp);
        Ui.poster(iv, a, dp(140));
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.openDetail(a); }
        });
        return card;
    }

    private void loadStats() {
        if (System.currentTimeMillis() - statsAt < 60000) return;
        statsAt = System.currentTimeMillis();
        Net.get("/stats/top", (res, err) -> {
            if (err != null || res == null) return;
            org.json.JSONArray arr = res.optJSONArray("items");
            statsList.clear();
            for (int i = 0; arr != null && i < arr.length(); i++) {
                org.json.JSONObject d = arr.optJSONObject(i);
                String slug = d.optString("slug"), title = d.optString("title");
                if (slug.isEmpty() || title.isEmpty() || Catalog.isHidden(slug)) continue;
                Anime a = new Anime(title, d.optString("poster"), slug, "", "");
                a.views = d.optLong("views");
                statsList.add(a);
            }
            if (visible) rebuildTrending();
        });
    }

    // --------------------------------------------------------- clan + chat

    private void buildBottomCards() {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);

        clanFrame = new FrameLayout(act);
        clanFrame.setBackground(Ui.round(0xD91F1F1F, 22, 1, Ui.STROKE));
        Ui.clip(clanFrame, 22);
        LinearLayout clanCol = new LinearLayout(act);
        clanCol.setOrientation(LinearLayout.VERTICAL);
        clanCol.setPadding(dp(12), dp(12), dp(10), dp(10));
        LinearLayout ch = new LinearLayout(act);
        ch.setGravity(Gravity.CENTER_VERTICAL);
        ch.addView(new CrownMarkView(act), new LinearLayout.LayoutParams(dp(20), dp(16)));
        TextView ct = t("Clan Teratas", 12.5f, Color.WHITE, true);
        ct.setPadding(dp(6), 0, 0, 0);
        ct.setSingleLine(true);
        ch.addView(ct, new LinearLayout.LayoutParams(0, -2, 1));
        ch.addView(t("Lihat Semua", 10.5f, 0xFFB2B2B2, false));
        ch.addView(new IconView(act, IconView.CHEVRON, 0xFFB2B2B2), new LinearLayout.LayoutParams(dp(13), dp(13)));
        clanCol.addView(ch);
        clanBox = new LinearLayout(act);
        clanBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cb = new LinearLayout.LayoutParams(-1, -2);
        cb.topMargin = dp(8);
        clanCol.addView(clanBox, cb);
        clanFrame.addView(clanCol, new FrameLayout.LayoutParams(-1, -1));
        clanWatermark = t("", 18, 0xFF6B6B6B, true);
        clanWatermark.setTypeface(Typeface.create("sans-serif-black", Typeface.ITALIC));
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        wp.setMargins(0, 0, dp(12), dp(12));
        clanFrame.addView(clanWatermark, wp);
        clanFrame.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.push(new ClansScreen(act)); }
        });
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, -1, 1);
        l.rightMargin = dp(5);
        row.addView(clanFrame, l);

        LinearLayout chat = new LinearLayout(act);
        chat.setOrientation(LinearLayout.VERTICAL);
        chat.setPadding(dp(12), dp(12), dp(10), dp(10));
        chat.setBackground(Ui.round(0xD91F1F1F, 22, 1, Ui.STROKE));
        LinearLayout gh = new LinearLayout(act);
        gh.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout ib = new FrameLayout(act);
        ib.setBackground(Ui.round(0x66636363, 8, 0, 0));
        ib.addView(new IconView(act, IconView.CHAT, 0xFFD1D1D1), new FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER));
        gh.addView(ib, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView gt = t("Global Chat", 12.5f, Color.WHITE, true);
        gt.setPadding(dp(6), 0, 0, 0);
        gt.setSingleLine(true);
        gh.addView(gt, new LinearLayout.LayoutParams(0, -2, 1));
        View dot = new View(act);
        dot.setBackground(Ui.circle(0xFFA2A2A2, 0, 0));
        gh.addView(dot, new LinearLayout.LayoutParams(dp(7), dp(7)));
        chatCount = t("0", 12, Color.WHITE, true);
        chatCount.setPadding(dp(4), 0, 0, 0);
        gh.addView(chatCount);
        chat.addView(gh);
        chatBox = new LinearLayout(act);
        chatBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gb = new LinearLayout.LayoutParams(-1, -2);
        gb.topMargin = dp(8);
        chat.addView(chatBox, gb);
        chat.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.showTab("chat"); }
        });
        LinearLayout.LayoutParams r = new LinearLayout.LayoutParams(0, -1, 1);
        r.leftMargin = dp(5);
        row.addView(chat, r);

        col.addView(row, new LinearLayout.LayoutParams(-1, dp(206)));
        renderClans();
        renderChat();
    }

    private void renderClans() {
        clanBox.removeAllViews();
        if (clans.isEmpty()) {
            TextView e = t("Belum ada clan.\nBuat clan pertama dari menu Clan.", 11.5f, Ui.MUTED, false);
            clanBox.addView(e);
            clanWatermark.setText("");
            return;
        }
        int[][] medal = {{0xFFD4D4D4, 0xFF939393}, {0xFFE6E6F0, 0xFFA1A1A1}, {0xFFAFAFAF, 0xFF696969}};
        for (int i = 0; i < clans.size() && i < 3; i++) {
            Object[] c = clans.get(i);
            LinearLayout r = new LinearLayout(act);
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView m = t(String.valueOf(i + 1), 12, 0xFF222222, true);
            m.setGravity(Gravity.CENTER);
            m.setBackground(Ui.grad(medal[i], GradientDrawable.Orientation.TL_BR, 14, 1.5f, 0x88FFFFFF));
            r.addView(m, new LinearLayout.LayoutParams(dp(28), dp(28)));
            LinearLayout tx = new LinearLayout(act);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(9), 0, 0, 0);
            TextView n = t((String) c[0], 13.5f, Color.WHITE, true);
            n.setSingleLine(true);
            n.setEllipsize(TextUtils.TruncateAt.END);
            tx.addView(n);
            tx.addView(t("Lv. " + c[2], 11, Ui.MUTED, false));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(44));
            clanBox.addView(r, lp);
        }
        clanWatermark.setText((String) clans.get(0)[1]);
    }

    private void renderChat() {
        if (chatBox == null) return;
        chatBox.removeAllViews();
        if (!Session.loggedIn()) {
            chatCount.setText("0");
            chatBox.addView(t("Masuk untuk melihat obrolan dan ikut ngobrol.", 11.5f, Ui.MUTED, false));
            return;
        }
        chatCount.setText(Ui.compact(ChatRepo.activeSenders()));
        if (!ChatRepo.error.isEmpty()) {
            chatBox.addView(t("Chat belum bisa dimuat.", 11.5f, Ui.MUTED, false));
            return;
        }
        if (ChatRepo.messages.isEmpty()) {
            chatBox.addView(t("Belum ada pesan. Jadi yang pertama menyapa!", 11.5f, Ui.MUTED, false));
            return;
        }
        int n = ChatRepo.messages.size();
        for (int i = n - 1; i >= 0 && i >= n - 3; i--) {
            ChatRepo.Msg m = ChatRepo.messages.get(i);
            LinearLayout r = new LinearLayout(act);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(new AvatarView(act, 30).bindUid(m.uid, m.name), new LinearLayout.LayoutParams(dp(30), dp(30)));
            LinearLayout tx = new LinearLayout(act);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(7), 0, 0, 0);
            LinearLayout top = new LinearLayout(act);
            String who = m.clan.isEmpty() ? m.name : m.clan + "|" + m.name;
            TextView nm = t(who, 11.5f, 0xFFA5A5A5, true);
            nm.setSingleLine(true);
            nm.setEllipsize(TextUtils.TruncateAt.END);
            top.addView(nm, new LinearLayout.LayoutParams(0, -2, 1));
            top.addView(t(Ui.clock(m.time), 9.5f, Ui.MUTED, false));
            tx.addView(top);
            TextView body = t(m.text, 11.5f, Color.WHITE, false);
            body.setSingleLine(true);
            body.setEllipsize(TextUtils.TruncateAt.END);
            tx.addView(body);
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            chatBox.addView(r, new LinearLayout.LayoutParams(-1, dp(46)));
        }
    }

    private void loadClans() {
        if (System.currentTimeMillis() - clansAt < 60000) return;
        clansAt = System.currentTimeMillis();
        Net.get("/clans", (res, err) -> {
            if (err != null || res == null) return;
            org.json.JSONArray arr = res.optJSONArray("clans");
            clans.clear();
            for (int i = 0; arr != null && i < arr.length() && i < 3; i++) {
                org.json.JSONObject d = arr.optJSONObject(i);
                clans.add(new Object[]{d.optString("name"), d.optString("tag"), d.optLong("level", 1)});
            }
            renderClans();
        });
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private void loadNotifs() {
        if (System.currentTimeMillis() - notifAt < 60000) return;
        notifAt = System.currentTimeMillis();
        AnnouncementsScreen.countUnread(act, new AnnouncementsScreen.CountCallback() {
            @Override public void onCount(int n) {
                notifCount = n;
                notifBadge.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
                notifBadge.setText(n > 99 ? "99+" : String.valueOf(n));
            }
        });
    }

    // -------------------------------------------------------------- lifecycle

    @Override void onShow() {
        visible = true;
        Session.listen(onSession);
        ChatRepo.listen(onChat);
        Catalog.listen(onCatalog);
        Catalog.load(false);
        renderAvatar();
        renderProfile();
        renderChat();
        loadAnnouncement();
        rebuildTrending();
        if (extras != null) extras.refresh();
        setSlide(slide, false);
        loadStats();
        loadClans();
        loadNotifs();
        restartAuto();
    }

    @Override void onHide() {
        visible = false;
        Session.unlisten(onSession);
        ChatRepo.unlisten(onChat);
        Catalog.unlisten(onCatalog);
        handler.removeCallbacksAndMessages(null);
    }

    // ----------------------------------------------------------- swipe frame

    static final class SwipeFrame extends FrameLayout {
        interface OnSwipe { void swipe(int dir); }

        private final OnSwipe cb;
        private final int slop;
        private float downX, downY;
        private boolean dragging;

        SwipeFrame(Context c, OnSwipe cb) {
            super(c);
            this.cb = cb;
            this.slop = ViewConfiguration.get(c).getScaledTouchSlop();
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    dragging = false;
                    break;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                        dragging = true;
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                        return true;
                    }
                    break;
                default:
                    break;
            }
            return false;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP && dragging) {
                float dx = e.getX() - downX;
                if (Math.abs(dx) > Ui.dp(40)) cb.swipe(dx < 0 ? 1 : -1);
                dragging = false;
                return true;
            }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) dragging = false;
            return dragging;
        }
    }
}
