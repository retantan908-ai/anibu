package com.anibu.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import org.json.JSONObject;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/** Profile tab: sign in/up for guests; stats, bio, email verification, admin entry and logout otherwise. */
final class ProfileScreen extends Screen {
    private LinearLayout box;

    ProfileScreen(MainActivity a) { super(a); }

    private final Runnable onSession = new Runnable() { @Override public void run() { render(); } };

    @Override View create() {
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Ui.dp(2), 0, Ui.dp(16));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        LinearLayout top = Rows.topBar(act, "Profil", false);
        TextView burger = Ui.text(act, "☰", 24, Color.WHITE, true);
        burger.setGravity(Gravity.CENTER);
        burger.setBackground(Ui.round(0x33FFFFFF, 8, 1.5f, Color.WHITE));
        burger.setOnClickListener(v -> act.push(new ProfileMenuScreen(act)));
        top.addView(burger, new LinearLayout.LayoutParams(Ui.dp(44), Ui.dp(40)));
        col.addView(top);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), 0);
        col.addView(box);
        return sv;
    }

    private void render() {
        if (box == null) return;
        box.removeAllViews();
        if (!Session.available) {
            box.addView(Rows.note(act, "Server belum diatur."));
            return;
        }
        if (!Session.loggedIn() || Session.me == null) {
            LinearLayout card = new LinearLayout(act);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(Ui.dp(20), Ui.dp(24), Ui.dp(20), Ui.dp(20));
            card.setBackground(Ui.glass(22, false));
            card.addView(new ProfileAvatarView(act), new LinearLayout.LayoutParams(Ui.dp(84), Ui.dp(84)));
            TextView t = Ui.text(act, "Selamat datang di NexaStream", 19, Color.WHITE, true);
            t.setPadding(0, Ui.dp(14), 0, Ui.dp(4));
            card.addView(t);
            TextView s = Ui.text(act, "Masuk atau daftar untuk membuat profil, ikut Global Chat, dan bergabung dengan komunitas.",
                    13, Ui.MUTED, false);
            s.setGravity(Gravity.CENTER);
            s.setPadding(0, 0, 0, Ui.dp(16));
            card.addView(s);
            card.addView(Rows.button(act, "Masuk / Daftar", new Runnable() {
                @Override public void run() { act.openLogin(); }
            }));
            box.addView(card);
            if (!Net.hasBase()) box.addView(Rows.softButton(act, "Alamat server", new Runnable() {
                @Override public void run() { ServerDialog.show(act, null); }
            }));
            return;
        }

        final Session.Profile p = Session.me;
        LinearLayout hero = new LinearLayout(act);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(16), Ui.dp(22), Ui.dp(16), Ui.dp(16));
        hero.setBackground(Ui.grad(new int[]{Ui.PURPLE_DEEP, Ui.PANEL_2, Ui.PANEL},
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, 26, 1, Ui.STROKE));

        LinearLayout identity = new LinearLayout(act);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(identity, new LinearLayout.LayoutParams(-1, -2));
        FrameLayout avWrap = new FrameLayout(act);
        avWrap.setClipChildren(false);
        avWrap.addView(new AvatarView(act, 80).bind(p.username, Session.photo, p.border, p.bf),
                new FrameLayout.LayoutParams(Ui.dp(80), Ui.dp(80), Gravity.CENTER));
        identity.addView(avWrap, new LinearLayout.LayoutParams(Ui.dp(92), Ui.dp(92)));

        LinearLayout nameRow = new LinearLayout(act);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        if (!p.badge.isEmpty()) {
            android.widget.ImageView bi = new android.widget.ImageView(act);
            Remote.into(bi, p.badge, 96);
            LinearLayout.LayoutParams bip = new LinearLayout.LayoutParams(Ui.dp(22), Ui.dp(22));
            bip.rightMargin = Ui.dp(6);
            nameRow.addView(bi, bip);
        }
        TextView nmT = Ui.text(act, p.username, 22, Color.WHITE, true);
        nameRow.addView(nmT);
        Fx.apply(nmT, p.fx);
        if (p.fx.isEmpty() && Session.role.isEmpty()) RankFx.apply(nmT, p.rank);
        if (p.verified || p.premium) {
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(Ui.dp(18), Ui.dp(18));
            vp.leftMargin = Ui.dp(6);
            nameRow.addView(new IconView(act, IconView.CHECK, 0xFF8A8A8A).set(IconView.CHECK, 0xFF8A8A8A, true), vp);
        }
        nameRow.setPadding(Ui.dp(12), 0, 0, 0);
        identity.addView(nameRow, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout chips = new LinearLayout(act);
        chips.setGravity(Gravity.CENTER);
        chips.setPadding(0, Ui.dp(8), 0, 0);
        if (!Session.role.isEmpty()) chips.addView(NameTag.roleChip(act, Session.role, 11));
        else if (p.rank >= 0) chips.addView(new RankBadge(act, p.rank, 11));
        chips.addView(chip(roleLabel(), 0xFF565656));
chips.addView(chip("ID " + (p.numId > 0 ? String.valueOf(p.numId) : "—"), 0x66383838));
        if (!p.clanTag.isEmpty()) chips.addView(chip("[" + p.clanTag + "]", 0x66878787));
        android.widget.HorizontalScrollView tags = new android.widget.HorizontalScrollView(act);
        tags.setHorizontalScrollBarEnabled(false);
        tags.addView(chips);
        hero.addView(tags, new LinearLayout.LayoutParams(-1, -2));
        if (p.premiumUntil > 0) {
            final TextView prem = Ui.text(act, "", 12.5f, Color.WHITE, true);
            prem.setGravity(Gravity.CENTER);
            prem.setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(14), Ui.dp(6));
            prem.setBackground(Ui.round(0x33FFFFFF, 10, 1.5f, 0xFFFFFFFF));
            final long until = p.premiumUntil;
            final Runnable tick = new Runnable() {
                @Override public void run() {
                    long left = until - System.currentTimeMillis();
                    if (left <= 0) { prem.setText("👑 Premium habis"); prem.setAlpha(0.6f); return; }
                    long d = left / 86400000L, h = (left % 86400000L) / 3600000L, m = (left % 3600000L) / 60000L, sc = (left % 60000L) / 1000L;
                    prem.setText(String.format(java.util.Locale.US, "👑 Sisa Premium  %dh %02dj %02dm %02dd", d, h, m, sc));
                    prem.postDelayed(this, 1000);
                }
            };
            prem.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { v.removeCallbacks(tick); v.post(tick); }
                @Override public void onViewDetachedFromWindow(View v) { v.removeCallbacks(tick); }
            });
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
            pp.topMargin = Ui.dp(10);
            pp.gravity = Gravity.CENTER;
            hero.addView(prem, pp);
        }
        if (!p.bio.isEmpty()) {
            TextView bio = Ui.text(act, p.bio, 12.5f, 0xFFC4C4C4, false);
            bio.setGravity(Gravity.CENTER);
            bio.setPadding(Ui.dp(8), Ui.dp(10), Ui.dp(8), 0);
            hero.addView(bio);
        }
        LinearLayout stats = new LinearLayout(act);
        stats.addView(stat("EXP", p.exp), new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(stat("Anicoin", p.anicoin), new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(stat("Collection", p.points), new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(stat("Waktu Nonton", (p.watchMinutes / 60) + "j " + (p.watchMinutes % 60) + "m"), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = Ui.dp(16);
        hero.addView(stats, sp);
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-1, -2);
        lbp.topMargin = Ui.dp(10);
        hero.addView(LevelBar.make(act, p.exp), lbp);
        box.addView(hero);
        Rows.gap(box, 14);

        LinearLayout g1 = new LinearLayout(act);
        g1.addView(tile(IconView.USER, "Edit profil", 0xFF636363, () -> act.push(new EditProfileScreen(act))), tileLp());
        g1.addView(tile(IconView.TARGET, "Misi", 0xFFA6A6A6, () -> act.push(new MissionsScreen(act))), tileLp());
        g1.addView(tile(IconView.TROPHY, "Clan saya", 0xFF7B7B7B, () -> {
            if (p.clanTag.isEmpty()) act.push(new ClansScreen(act));
            else act.push(new ClanDetailScreen(act, p.clanTag));
        }), tileLp());
        box.addView(g1);
        LinearLayout g2 = new LinearLayout(act);
        g2.addView(tile(IconView.STAR, "Pangkat", 0xFF808080, () -> act.push(new RankScreen(act))), tileLp());
        g2.addView(tile(IconView.BOOKMARK, "Tersimpan", 0xFF808080, () -> act.push(new SavedScreen(act))), tileLp());
        g2.addView(tile(IconView.TROPHY, "Peringkat", 0xFF828282, () -> act.push(new LeaderboardScreen(act))), tileLp());
        box.addView(g2);
        Rows.gap(box, 12);
        box.addView(ProfileTabs.make(act, p.numId));
        Rows.gap(box, 8);

        box.addView(Rows.softButton(act, "Kirim saran ke admin", new Runnable() {
            @Override public void run() { suggest(); }
        }));
        box.addView(Rows.softButton(act, "Keluar", new Runnable() {
            @Override public void run() { Session.logout(); Ui.toast(act, "Kamu sudah keluar."); }
        }));
        if (Session.isStaff()) {
            box.addView(Rows.button(act, "Buka Admin Panel", new Runnable() {
                @Override public void run() { act.startActivity(new android.content.Intent(act, AdminActivity.class)); }
            }));
        }
    }

    private String roleLabel() {
        if (Session.isSuper()) return "Super Admin";
        if (Session.isAdmin()) return "Admin";
        if (Session.isStaff()) return "Moderator";
        return "Member";
    }

    private View chip(String t, int bg) {
        TextView v = Ui.text(act, t, 11.5f, Color.WHITE, true);
        v.setPadding(Ui.dp(10), Ui.dp(4), Ui.dp(10), Ui.dp(4));
        v.setBackground(Ui.round(bg, 12, 1, 0x886F6F6F));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(Ui.dp(3), 0, Ui.dp(3), 0);
        v.setLayoutParams(lp);
        return v;
    }

    private LinearLayout.LayoutParams tileLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(88), 1);
        lp.setMargins(Ui.dp(4), 0, Ui.dp(4), Ui.dp(8));
        return lp;
    }

    private View tile(int icon, String label, int color, final Runnable click) {
        LinearLayout t = new LinearLayout(act);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.glass(18, false));
        FrameLayout badge = new FrameLayout(act);
        badge.setBackground(Ui.round(color, 13, 0, 0));
        badge.addView(new IconView(act, icon, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(21), Ui.dp(21), Gravity.CENTER));
        t.addView(badge, new LinearLayout.LayoutParams(Ui.dp(40), Ui.dp(40)));
        TextView l = Ui.text(act, label, 12, Color.WHITE, true);
        l.setPadding(0, Ui.dp(7), 0, 0);
        l.setSingleLine(true);
        l.setGravity(Gravity.CENTER);
        t.addView(l);
        t.setOnClickListener(v -> click.run());
        return t;
    }

    private void daily() {
        Net.post("/daily", null, (res, err) -> {
            if (err != null) { Ui.toast(act, err); return; }
            if (res.optJSONObject("user") != null) Session.apply(res.optJSONObject("user"), true);
            JSONObject rw = res.optJSONObject("reward");
            Ui.toast(act, rw == null ? "Absen berhasil." : "Absen harian: +" + rw.optLong("anicoin") + " Anicoin, +" + rw.optLong("exp") + " EXP");
        });
    }

    private void suggest() {
        final EditText in = new EditText(act);
        in.setHint("Saran untuk NexaStream…");
        in.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
        in.setMinLines(3);
        new android.app.AlertDialog.Builder(act).setTitle("Kirim saran").setView(in)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Kirim", (d, w) -> {
                    String t = in.getText().toString().trim();
                    if (t.isEmpty()) return;
                    try {
                        Net.post("/suggestions", new org.json.JSONObject().put("text", t), (res, err) ->
                                Ui.toast(act, err == null ? "Terima kasih, saran terkirim." : "Gagal mengirim saran: " + err));
                    } catch (Exception e) { Ui.toast(act, "Gagal mengirim saran."); }
                }).show();
    }

    private View stat(String label, long v) { return stat(label, Ui.compact(v)); }

    private View stat(String label, String value) {
        LinearLayout b = new LinearLayout(act);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.dp(4), Ui.dp(10), Ui.dp(4), Ui.dp(10));
        b.setBackground(Ui.glass(14, false));
        TextView valueView = Ui.text(act, value, 15, Color.WHITE, true);
        valueView.setMaxLines(1);
        b.addView(valueView);
        TextView labelView = Ui.text(act, label, 10, 0xFFDEDEDE, false);
        labelView.setMaxLines(1);
        b.addView(labelView);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(Ui.dp(3), 0, Ui.dp(3), 0);
        b.setLayoutParams(lp);
        return b;
    }

    @Override void onShow() {
        Session.listen(onSession);
        render();
    }

    @Override void onHide() { Session.unlisten(onSession); }
}
