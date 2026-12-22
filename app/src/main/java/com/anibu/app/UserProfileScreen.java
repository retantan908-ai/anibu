package com.anibu.app;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

/** Someone else's profile (opened by tapping an avatar in chat or comments). */
final class UserProfileScreen extends Screen {
    private final long numId;
    private LinearLayout box;

    UserProfileScreen(MainActivity a, long numId) { super(a); this.numId = numId; }

    @Override View create() {
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Rows.topBar(act, "Profil", true));
        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(16), Ui.dp(2), Ui.dp(16), Ui.dp(24));
        sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        box.addView(Rows.note(act, "Memuat profil…"));
        Net.get("/users/" + numId, (res, err) -> {
            box.removeAllViews();
            if (err != null) { box.addView(Rows.note(act, err)); return; }
            render(res.optJSONObject("user"));
        });
        return col;
    }

    private void render(JSONObject u) {
        LinearLayout hero = new LinearLayout(act);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(16), Ui.dp(22), Ui.dp(16), Ui.dp(18));
        hero.setBackground(Ui.grad(new int[]{0xF0313131, 0xF0171717, 0xF0343434}, GradientDrawable.Orientation.TOP_BOTTOM, 26, 1, Ui.STROKE));
        FrameLayout av = new FrameLayout(act);
        av.setClipChildren(false);
        av.addView(new AvatarView(act, 104).bind(u.optString("username"), u.optString("photo"), u.optString("border"), u.optString("bf")),
                new FrameLayout.LayoutParams(Ui.dp(104), Ui.dp(104), Gravity.CENTER));
        hero.addView(av, new LinearLayout.LayoutParams(Ui.dp(128), Ui.dp(128)));
        View ttl = TitleChip.make(act, u);
        if (ttl != null) {
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
            tl.bottomMargin = Ui.dp(6);
            hero.addView(ttl, tl);
        }
        LinearLayout nameRow = new LinearLayout(act);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        String badge = u.optString("badge");
        if (!badge.isEmpty()) {
            android.widget.ImageView b = new android.widget.ImageView(act);
            Remote.into(b, badge, 96);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Ui.dp(22), Ui.dp(22));
            bp.rightMargin = Ui.dp(6);
            nameRow.addView(b, bp);
        }
        TextView nm = Ui.text(act, u.optString("username"), 22, Color.WHITE, true);
        nameRow.addView(nm);
        Fx.apply(nm, u.optString("fx"));
        if (u.optBoolean("verified") || u.optBoolean("premium")) {
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(Ui.dp(18), Ui.dp(18));
            vp.leftMargin = Ui.dp(6);
            nameRow.addView(new IconView(act, IconView.CHECK, 0xFF8A8A8A).set(IconView.CHECK, 0xFF8A8A8A, true), vp);
        }
        hero.addView(nameRow);
        LinearLayout chips = new LinearLayout(act);
        chips.setGravity(Gravity.CENTER);
        chips.setPadding(0, Ui.dp(8), 0, 0);
        int ri = u.optInt("rank", -1);
        if (!u.optString("role").isEmpty()) chips.addView(NameTag.roleChip(act, u.optString("role"), 11));
        else if (ri >= 0) chips.addView(new RankBadge(act, ri, 11));
        chips.addView(chip("ID " + u.optLong("numId")));
        if (!u.optString("clanTag").isEmpty()) chips.addView(chip("[" + u.optString("clanTag") + "]"));
        hero.addView(chips);
        if (!u.optString("bio").isEmpty()) {
            TextView bio = Ui.text(act, u.optString("bio"), 12.5f, 0xFFC4C4C4, false);
            bio.setGravity(Gravity.CENTER);
            bio.setPadding(Ui.dp(8), Ui.dp(10), Ui.dp(8), 0);
            hero.addView(bio);
        }
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-1, -2);
        lbp.topMargin = Ui.dp(14);
        hero.addView(LevelBar.make(act, u.optLong("exp")), lbp);
        LinearLayout watchStat = new LinearLayout(act);
        watchStat.setGravity(Gravity.CENTER);
        watchStat.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        watchStat.setBackground(Ui.glass(16, false));
        watchStat.addView(Ui.text(act, "◷", 20, 0xFFC2C2C2, true));
        long watched = u.optLong("watchMinutes");
        TextView watchText = Ui.text(act, "Waktu nonton  " + (watched / 60) + " jam " + (watched % 60) + " menit", 13, Color.WHITE, true);
        watchText.setPadding(Ui.dp(9), 0, 0, 0);
        watchStat.addView(watchText);
        LinearLayout.LayoutParams wsp = new LinearLayout.LayoutParams(-1, -2);
        wsp.topMargin = Ui.dp(10);
        box.addView(hero);
        box.addView(watchStat, wsp);
        Rows.gap(box, 12);
        TextView seen = Ui.text(act, "Bergabung " + Ui.ago(u.optLong("createdAt")) + "  •  online " + Ui.ago(u.optLong("lastSeen")), 11.5f, Ui.MUTED, false);
        seen.setGravity(Gravity.CENTER);
        box.addView(seen);
        if (Session.loggedIn() && u.optLong("numId") != (Session.me == null ? -1 : Session.me.numId)) {
            Rows.gap(box, 10);
            final long nn = u.optLong("numId");
            box.addView(Rows.button(act, "Kirim pesan", new Runnable() {
                @Override public void run() { act.push(new DmScreen(act, nn)); }
            }));
            Rows.gap(box, 8);
            box.addView(Rows.softButton(act, "🎁 Kirim Premium", new Runnable() {
                @Override public void run() { giftDialog(nn, u.optString("username")); }
            }));
        }
        Rows.gap(box, 12);
        box.addView(ProfileTabs.make(act, u.optLong("numId")));
        final String tag = u.optString("clanTag");
        if (!tag.isEmpty()) {
            Rows.gap(box, 10);
            box.addView(Rows.softButton(act, "Lihat clan [" + tag + "]", new Runnable() {
                @Override public void run() { act.push(new ClanDetailScreen(act, tag)); }
            }));
        }
    }

    private void giftDialog(final long to, final String name) {
        Net.get("/giveaways/info", (info, err) -> {
            if (err != null || info == null) { Ui.toast(act, err == null ? "Gagal memuat." : err); return; }
            final int tax = info.optInt("tax");
            final android.widget.EditText in = new android.widget.EditText(act);
            in.setHint("Jumlah hari (1–365)");
            in.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            String msg = "Premiummu: " + info.optDouble("premiumDays") + " hari" + (info.optBoolean("free") ? " (gratis untuk role tertinggi)" : "")
                    + "\nPajak " + tax + "% dipotong dari premiummu.\nKamu dapat +" + info.optInt("expPerDay") + " EXP per hari yang dikirim.";
            new android.app.AlertDialog.Builder(act).setTitle("Kirim Premium ke " + name).setMessage(msg).setView(in)
                    .setNegativeButton("Batal", null).setPositiveButton("Kirim", (d, w) -> {
                        int days = 0;
                        try { days = Integer.parseInt(in.getText().toString().trim()); } catch (Exception ignored) { }
                        if (days < 1) { Ui.toast(act, "Isi jumlah hari."); return; }
                        try {
                            Net.post("/gift/premium", new JSONObject().put("to", to).put("days", days), (res, e2) -> {
                                if (e2 != null) Ui.toast(act, e2);
                                else { Confetti.burst(act); Ui.toast(act, "🎁 Terkirim " + res.optInt("days") + " hari (pajak " + res.optInt("tax") + ")" + (res.optInt("exp") > 0 ? " · +" + res.optInt("exp") + " EXP" : "")); }
                            });
                        } catch (Exception ignored) { }
                    }).show();
        });
    }

    private View chip(String t) {
        TextView v = Ui.text(act, t, 11.5f, Color.WHITE, true);
        v.setPadding(Ui.dp(10), Ui.dp(4), Ui.dp(10), Ui.dp(4));
        v.setBackground(Ui.round(0x66383838, 12, 1, 0x886F6F6F));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(Ui.dp(3), 0, Ui.dp(3), 0);
        v.setLayoutParams(lp);
        return v;
    }
}
