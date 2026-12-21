package com.anibu.app;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** Name line used in chats and comments: badge, name (with effect), check, then Lv / rank / ID / clan. */
final class NameTag {
    private NameTag() {}

    static View make(final Context c, final JSONObject m) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        View ttl = TitleChip.make(c, m);
        if (ttl != null) {
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
            tl.bottomMargin = Ui.dp(3);
            col.addView(ttl, tl);
        }
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String badge = m.optString("badge");
        if (!badge.isEmpty()) {
            ImageView b = new ImageView(c);
            b.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Remote.into(b, badge, 96);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Ui.dp(18), Ui.dp(18));
            bp.rightMargin = Ui.dp(4);
            row.addView(b, bp);
        }
        TextView name = Ui.text(c, m.optString("name"), 13, 0xFFC9A8FF, true);
        name.setSingleLine(true);
        row.addView(name);
        Fx.apply(name, m.optString("fx"));
        if (m.optString("fx").isEmpty() && m.optString("role").isEmpty()) RankFx.apply(name, m.optInt("rank", -1));
        if (m.optBoolean("verified") || m.optBoolean("premium")) {
            LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(Ui.dp(14), Ui.dp(14));
            vp.leftMargin = Ui.dp(4);
            row.addView(new IconView(c, IconView.CHECK, 0xFF3B9BFF).set(IconView.CHECK, 0xFF3B9BFF, true), vp);
        }
        col.addView(row);

        LinearLayout meta = new LinearLayout(c);
        meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.setPadding(0, Ui.dp(2), 0, Ui.dp(2));
        long lv = m.optLong("level", 1);
        meta.addView(chip(c, "Lv." + lv, 0xFF6A32DD));
        int ri = m.optInt("rank", -1);
        String role = m.optString("role");
        if (!role.isEmpty()) {
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
            rp.leftMargin = Ui.dp(4);
            meta.addView(roleChip(c, role, 9.5f), rp);
        } else if (ri >= 0) {
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2, -2);
            rp.leftMargin = Ui.dp(4);
            { RankBadge rb = new RankBadge(c, ri, 8); RankFx.pulse(rb, ri); meta.addView(rb, rp); }
        }
        if (m.optLong("numId") > 0) meta.addView(chip(c, "ID " + m.optLong("numId"), 0x66404060));
        String clan = m.optString("clan");
        if (!clan.isEmpty()) {
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = Ui.dp(4);
            meta.addView(new ClanTagView(c, clan, m.optString("clanColor"), m.optInt("clanStyle"), 9.5f), cp);
        }
        col.addView(meta);
        return col;
    }

    /** Staff show their role instead of a member rank. */
    static View roleChip(Context c, String role, float sp) {
        String label; int a, b;
        if (role.equals("superadmin")) { label = "SUPER ADMIN"; a = 0xFFE5A100; b = 0xFFB3261E; }
        else if (role.equals("admin")) { label = "ADMIN"; a = 0xFFE5365A; b = 0xFF8E1B3A; }
        else { label = "MODERATOR"; a = 0xFF2FBF71; b = 0xFF1B7F5A; }
        TextView v = Ui.text(c, label, sp, Color.WHITE, true);
        v.setPadding(Ui.dp(8), Ui.dp(2), Ui.dp(8), Ui.dp(2));
        v.setBackground(Ui.grad(new int[]{a, b}, android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, 8, 1, 0x88FFFFFF));
        return v;
    }

    private static View chip(Context c, String t, int bg) {
        TextView v = Ui.text(c, t, 9.5f, Color.WHITE, true);
        v.setPadding(Ui.dp(6), Ui.dp(1), Ui.dp(6), Ui.dp(1));
        v.setBackground(Ui.round(bg, 8, 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = Ui.dp(4);
        v.setLayoutParams(lp);
        return v;
    }
}
