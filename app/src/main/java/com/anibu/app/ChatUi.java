package com.anibu.app;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.TextPaint;
import android.text.style.ClickableSpan;
import android.text.method.LinkMovementMethod;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Shared chat pieces: message rows with reply quotes, the long-press menu, a reply bar, and incremental list updates. */
final class ChatUi {
    interface Menu {
        void reply(JSONObject m);
        void delete(JSONObject m);   // null = not offered
    }
    interface Maker { View make(JSONObject m); }

    private ChatUi() {}

    /** Appends only new messages when the list is a continuation of what is already on screen; otherwise rebuilds. Returns true if anything changed. */
    static boolean sync(LinearLayout list, ArrayList<String> shown, List<JSONObject> msgs, Maker mk) {
        ArrayList<String> ids = new ArrayList<>();
        for (JSONObject m : msgs) ids.add(m.optString("id"));
        int idx = shown.isEmpty() ? -1 : ids.indexOf(shown.get(shown.size() - 1));
        boolean append = false;
        if (idx >= 0 && list.getChildCount() == shown.size()) {
            int k = Math.min(shown.size(), idx + 1);
            append = shown.subList(shown.size() - k, shown.size()).equals(ids.subList(idx + 1 - k, idx + 1));
        }
        boolean changed = !append;
        if (!append) { list.removeAllViews(); shown.clear(); idx = -1; }
        for (int i = idx + 1; i < msgs.size(); i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(7);
            list.addView(mk.make(msgs.get(i)), lp);
            shown.add(ids.get(i));
            changed = true;
        }
        while (shown.size() > 80 && list.getChildCount() > 0) { list.removeViewAt(0); shown.remove(0); }
        return changed;
    }

    static View row(final MainActivity act, final JSONObject m, final Menu menu) {
        final boolean mine = m.optString("uid").equals(Session.uid());
        LinearLayout row = new LinearLayout(act);
        row.setGravity(mine ? Gravity.END : Gravity.START);
        final long num = m.optLong("numId");
        if (!mine) {
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(38));
            ap.rightMargin = Ui.dp(8);
            ap.gravity = Gravity.TOP;
            AvatarView av = new AvatarView(act, 38).bindUid(m.optString("uid"), m.optString("name"));
            av.setOnClickListener(v -> { if (num > 0) act.push(new UserProfileScreen(act, num)); });
            row.addView(av, ap);
        }
        LinearLayout b = new LinearLayout(act);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8));
        b.setBackground(mine ? Ui.round(0xE04A2A9A, 16, 1, 0xFF8F5BFF) : Ui.glass(16, false));
        b.addView(NameTag.make(act, m));
        JSONObject rp = m.optJSONObject("reply");
        if (rp != null) {
            LinearLayout q = new LinearLayout(act);
            q.setOrientation(LinearLayout.VERTICAL);
            q.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
            q.setBackground(Ui.round(0x55000000, 8, 0, 0));
            q.addView(Ui.text(act, rp.optString("name"), 11, 0xFFB99BFF, true));
            TextView qt = Ui.text(act, rp.optString("text"), 11.5f, 0xFFD2C2F0, false);
            qt.setMaxLines(2);
            q.addView(qt);
            LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(-2, -2);
            qp.bottomMargin = Ui.dp(4);
            b.addView(q, qp);
        }
        String text = m.optString("text");
        if (!text.isEmpty()) {
            TextView body = Ui.text(act, text, 14, Color.WHITE, false);
            body.setMaxWidth(Ui.dp(250));
            SpannableString styled = new SpannableString(text);
            boolean hasLinks = false;
            java.util.regex.Matcher tags = java.util.regex.Pattern
                    .compile("(?<![A-Za-z0-9_])@([0-9]{1,9})").matcher(text);
            while (tags.find()) {
                final long userNum;
                try { userNum = Long.parseLong(tags.group(1)); } catch (NumberFormatException ex) { continue; }
                styled.setSpan(new ClickableSpan() {
                    @Override public void onClick(View widget) {
                        if (userNum > 0) act.push(new UserProfileScreen(act, userNum));
                    }
                    @Override public void updateDrawState(TextPaint paint) {
                        paint.setColor(0xFF70C8FF);
                        paint.setUnderlineText(false);
                        paint.setFakeBoldText(true);
                    }
                }, tags.start(), tags.end(), SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE);
                hasLinks = true;
            }
            java.util.regex.Matcher animeTags = java.util.regex.Pattern
                    .compile("(?<![A-Za-z0-9_])#anime:([A-Za-z0-9._~-]{1,120})").matcher(text);
            while (animeTags.find()) {
                final String animeSlug = animeTags.group(1);
                styled.setSpan(new ClickableSpan() {
                    @Override public void onClick(View widget) {
                        Anime tagged = new Anime("Anime", "", animeSlug, "", "");
                        act.push(new DetailScreen(act, tagged));
                    }
                    @Override public void updateDrawState(TextPaint paint) {
                        paint.setColor(0xFFFFD36B);
                        paint.setUnderlineText(false);
                        paint.setFakeBoldText(true);
                    }
                }, animeTags.start(), animeTags.end(), SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE);
                hasLinks = true;
            }
            if (hasLinks) {
                body.setText(styled);
                body.setMovementMethod(LinkMovementMethod.getInstance());
                body.setHighlightColor(Color.TRANSPARENT);
            }
            b.addView(body);
        }
        String st = m.optString("sticker");
        if (!st.isEmpty()) {
            ImageView iv = new ImageView(act);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Remote.into(iv, st, 320);
            b.addView(iv, new LinearLayout.LayoutParams(Ui.dp(120), Ui.dp(120)));
        }
        TextView tm = Ui.text(act, Ui.clock(m.optLong("time")), 9.5f, 0xFFB8ADC9, false);
        tm.setGravity(Gravity.END);
        tm.setPadding(0, Ui.dp(3), 0, 0);
        b.addView(tm);
        row.addView(b, new LinearLayout.LayoutParams(-2, -2));
        b.setOnLongClickListener(v -> { menu(act, m, mine, num, menu); return true; });
        b.setOnClickListener(v -> { if (menu != null) menu.reply(m); });
        return row;
    }

    private static void menu(final MainActivity act, final JSONObject m, boolean mine, final long num, final Menu menu) {
        final ArrayList<String> labels = new ArrayList<>();
        final ArrayList<Runnable> acts = new ArrayList<>();
        labels.add("Balas"); acts.add(() -> menu.reply(m));
        if (!mine && num > 0) {
            labels.add("Lihat profil"); acts.add(() -> act.push(new UserProfileScreen(act, num)));
            labels.add("Kirim pesan"); acts.add(() -> act.push(new DmScreen(act, num)));
        }
        if (Session.isStaff()) { labels.add("Hapus pesan"); acts.add(() -> menu.delete(m)); }
        else if (!mine) { labels.add("Laporkan"); acts.add(() -> Reports.report(act, "chat", m.optString("name") + ": " + m.optString("text"))); }
        new AlertDialog.Builder(act).setItems(labels.toArray(new String[0]), (d, i) -> acts.get(i).run()).show();
    }

    /** A thin bar shown above the input while replying. */
    static final class ReplyBar extends LinearLayout {
        private JSONObject target;
        private final TextView label;

        ReplyBar(Context c) {
            super(c);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(8), Ui.dp(6));
            setBackgroundColor(0x663B2A7A);
            label = Ui.text(c, "", 12, 0xFFE6DAFF, false);
            label.setMaxLines(1);
            addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            TextView x = Ui.text(c, "Batal", 12, 0xFFB99BFF, true);
            x.setPadding(Ui.dp(10), Ui.dp(4), Ui.dp(10), Ui.dp(4));
            x.setOnClickListener(v -> clear());
            addView(x);
            setVisibility(GONE);
        }
        void set(JSONObject m) {
            target = m;
            String t = m.optString("sticker").isEmpty() ? m.optString("text") : "[stiker]";
            label.setText("Membalas " + m.optString("name") + ": " + t);
            setVisibility(VISIBLE);
        }
        void clear() { target = null; setVisibility(GONE); }
        String id() { return target == null ? "" : target.optString("id"); }
    }
}
