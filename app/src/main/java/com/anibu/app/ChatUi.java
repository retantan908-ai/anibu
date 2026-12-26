package com.anibu.app;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.ScrollView;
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
        void pin(JSONObject m);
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
        b.setBackground(mine ? Ui.round(ProfileMenuScreen.bubbleColor(act), 16, 1, 0xFF7D7D7D) : Ui.glass(16, false));
        b.setMinimumWidth((int) (act.getResources().getDisplayMetrics().widthPixels * 0.80f) - Ui.dp(mine ? 24 : 62));
        row.setTag(m.optString("id"));
        b.addView(NameTag.make(act, m));
        JSONObject rp = m.optJSONObject("reply");
        if (rp != null) {
            LinearLayout q = new LinearLayout(act);
            q.setOrientation(LinearLayout.VERTICAL);
            q.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
            q.setBackground(Ui.round(0x55000000, 8, 0, 0));
            q.addView(Ui.text(act, rp.optString("name"), 11, 0xFFAFAFAF, true));
            TextView qt = Ui.text(act, rp.optString("text"), 11.5f, 0xFFCCCCCC, false);
            // Tampilkan seluruh isi pesan yang dikutip, tanpa pemotongan baris.
            qt.setMaxLines(20000);
            qt.setSingleLine(false);
            qt.setMaxWidth((int) (act.getResources().getDisplayMetrics().widthPixels * 0.80f) - Ui.dp(70));
            q.addView(qt);
            LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(-2, -2);
            qp.bottomMargin = Ui.dp(4);
            b.addView(q, qp);
            q.setClickable(true);
            q.setFocusable(true);
            q.setOnClickListener(v -> scrollToRepliedMessage(act, q, rp.optString("id")));
        }
        String text = m.optString("text");
        if (!text.isEmpty()) {
            TextView body = Ui.text(act, text, 14, Color.WHITE, false);
            body.setMaxWidth((int) (act.getResources().getDisplayMetrics().widthPixels * 0.80f) - Ui.dp(70));
            body.setMaxLines(20000);
            body.setSingleLine(false);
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
                        paint.setColor(0xFFB4B4B4);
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
                        paint.setColor(0xFFD4D4D4);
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
            addMentionNames(act, b, text);
            addAnimeCards(act, b, text);
        }
        String st = m.optString("sticker");
        if (!st.isEmpty()) {
            ImageView iv = new ImageView(act);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Remote.into(iv, st, 320);
            b.addView(iv, new LinearLayout.LayoutParams(Ui.dp(120), Ui.dp(120)));
        }
        String img = m.optString("image");
        if (!img.isEmpty()) {
            ImageView pv = new ImageView(act);
            pv.setAdjustViewBounds(true);
            pv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            pv.setMaxHeight(Ui.dp(300));
            ApiClient.shared().loadImage(Net.absMedia(img), 720, bmp -> { if (bmp != null) pv.setImageBitmap(bmp); });
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Ui.dp(240), -2);
            ip.topMargin = Ui.dp(4);
            b.addView(pv, ip);
        }
        TextView tm = Ui.text(act, Ui.clock(m.optLong("time")), 9.5f, 0xFFB3B3B3, false);
        tm.setGravity(Gravity.END);
        tm.setPadding(0, Ui.dp(3), 0, 0);
        b.addView(tm);
        row.addView(b, new LinearLayout.LayoutParams(-2, -2));
        b.setOnLongClickListener(v -> { menu(act, m, mine, num, menu); return true; });
        b.setOnClickListener(v -> { if (menu != null) menu.reply(m); });
        return row;
    }

    /** Scrolls to the original message when its reply preview is tapped. */
    private static void scrollToRepliedMessage(MainActivity act, View quote, String messageId) {
        if (messageId == null || messageId.isEmpty()) {
            Ui.toast(act, "ID pesan asli tidak tersedia.");
            return;
        }
        View p = quote;
        ScrollView scroll = null;
        while (p != null) {
            if (p instanceof ScrollView) { scroll = (ScrollView) p; break; }
            if (!(p.getParent() instanceof View)) break;
            p = (View) p.getParent();
        }
        if (scroll == null || scroll.getChildCount() == 0 || !(scroll.getChildAt(0) instanceof LinearLayout)) {
            Ui.toast(act, "Pesan asli tidak ditemukan di chat ini.");
            return;
        }
        LinearLayout messages = (LinearLayout) scroll.getChildAt(0);
        View target = null;
        for (int i = 0; i < messages.getChildCount(); i++) {
            View child = messages.getChildAt(i);
            Object tag = child.getTag();
            if (tag != null && messageId.equals(String.valueOf(tag))) { target = child; break; }
        }
        if (target == null) {
            Ui.toast(act, "Pesan aslinya sudah tidak ada di daftar chat yang dimuat.");
            return;
        }
        final View found = target;
        final ScrollView targetScroll = scroll;
        targetScroll.post(() -> {
            targetScroll.smoothScrollTo(0, Math.max(0, found.getTop() - Ui.dp(24)));
            Drawable original = found.getBackground();
            found.setBackground(Ui.round(0x66585858, 14, 2, 0xFFD4D4D4));
            new Handler(Looper.getMainLooper()).postDelayed(() -> found.setBackground(original), 1300);
        });
    }

    private static void addMentionNames(MainActivity act, LinearLayout parent, String text) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<![A-Za-z0-9_])@([0-9]{1,9})").matcher(text);
        while (m.find()) {
            final long id;
            try { id = Long.parseLong(m.group(1)); } catch (Exception e) { continue; }
            if (id <= 0) continue;
            final TextView chip = Ui.text(act, "@"+id, 11.5f, 0xFFCACACA, true);
            chip.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
            chip.setBackground(Ui.round(0x337D7D7D, 10, 1, 0x66969696));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = Ui.dp(4);
            parent.addView(chip, lp);
            chip.setOnClickListener(v -> act.push(new UserProfileScreen(act, id)));
            Net.get("/users/" + id, (res, err) -> {
                JSONObject u = res == null ? null : res.optJSONObject("user");
                if (u != null) chip.setText("@" + u.optString("username", String.valueOf(id)));
            });
        }
    }

    private static void addAnimeCards(MainActivity act, LinearLayout parent, String text) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?<![A-Za-z0-9_])#anime:([A-Za-z0-9._~-]{1,120})").matcher(text);
        int shown = 0;
        while (m.find() && shown++ < 3) {
            final String slug = m.group(1);
            LinearLayout card = new LinearLayout(act);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(Ui.dp(8), Ui.dp(7), Ui.dp(10), Ui.dp(7));
            card.setBackground(Ui.round(0x662D2D2D, 12, 1, 0x66595959));
            ImageView poster = new ImageView(act);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackground(Ui.round(0xFF2D2D2D, 8, 0, 0));
            card.addView(poster, new LinearLayout.LayoutParams(Ui.dp(54), Ui.dp(72)));
            LinearLayout tx = new LinearLayout(act);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(Ui.dp(10), 0, 0, 0);
            TextView title = Ui.text(act, "Memuat anime…", 13, Color.WHITE, true);
            title.setMaxLines(2);
            tx.addView(title);
            tx.addView(Ui.text(act, "Buka detail anime  ›", 10.5f, 0xFFD4D4D4, false));
            card.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(6);
            parent.addView(card, lp);
            Anime fallback = new Anime("Anime", "", slug, "", "");
            card.setOnClickListener(v -> act.push(new DetailScreen(act, fallback)));
            String safe = slug.replaceAll("[^A-Za-z0-9._~-]", "");
            ApiClient.shared().get("/api/series/" + safe, 30 * 60 * 1000L, (json, err) -> {
                Anime found = null;
                if (json != null) {
                    java.util.ArrayList<Anime> foundList = new java.util.ArrayList<>();
                    Anime.collect(json.opt("data") != null ? json.opt("data") : json, foundList, new java.util.HashSet<String>(), 0);
                    for (Anime candidate : foundList) if (candidate.slug.equals(slug)) { found = candidate; break; }
                    if (found == null) {
                        JSONObject d = json.optJSONObject("data");
                        if (d != null) {
                            Anime candidate = Anime.fromJson(d);
                            if (!candidate.title.isEmpty()) found = candidate;
                        }
                    }
                }
                if (found != null) {
                    final Anime item = found.slug.isEmpty() ? new Anime(found.title, found.poster, slug, found.type, found.status) : found;
                    title.setText(item.title);
                    Ui.poster(poster, item, Ui.dp(100), false);
                    card.setOnClickListener(v -> act.push(new DetailScreen(act, item)));
                } else title.setText("Anime: " + slug);
            });
        }
    }

    private static void menu(final MainActivity act, final JSONObject m, boolean mine, final long num, final Menu menu) {
        final ArrayList<String> labels = new ArrayList<>();
        final ArrayList<Runnable> acts = new ArrayList<>();
        labels.add("Balas"); acts.add(() -> menu.reply(m));
        if (!mine && num > 0) {
            labels.add("Lihat profil"); acts.add(() -> act.push(new UserProfileScreen(act, num)));
            labels.add("Kirim pesan"); acts.add(() -> act.push(new DmScreen(act, num)));
        }
        if (!Session.role.isEmpty() && !m.optString("id").isEmpty()) { labels.add("Sematkan pesan"); acts.add(() -> menu.pin(m)); }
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
            setBackgroundColor(0x66383838);
            label = Ui.text(c, "", 12, 0xFFE2E2E2, false);
            label.setMaxLines(1);
            addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            TextView x = Ui.text(c, "Batal", 12, 0xFFAFAFAF, true);
            x.setPadding(Ui.dp(10), Ui.dp(4), Ui.dp(10), Ui.dp(4));
            x.setOnClickListener(v -> clear());
            addView(x);
            setVisibility(GONE);
        }
        void set(JSONObject m) {
            target = m;
            String t = !m.optString("image").isEmpty() ? "[foto]" : m.optString("sticker").isEmpty() ? m.optString("text") : "[stiker]";
            label.setText("Membalas " + m.optString("name") + ": " + t);
            setVisibility(VISIBLE);
        }
        void clear() { target = null; setVisibility(GONE); }
        String id() { return target == null ? "" : target.optString("id"); }
    }
}
