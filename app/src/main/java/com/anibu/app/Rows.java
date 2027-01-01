package com.anibu.app;

import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Reusable pieces shared by several screens. */
final class Rows {
    private Rows() {}

    interface OnText { void on(String s); }

    /** Back arrow + title. [onBack] == null hides the arrow. */
    static LinearLayout topBar(final MainActivity act, String title, boolean back) {
        LinearLayout bar = new LinearLayout(act);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(8));
        if (back) {
            FrameLayout b = new FrameLayout(act);
            b.setBackground(Ui.glass(21, true));
            b.addView(new IconView(act, IconView.BACK, Color.WHITE), new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { act.onBackPressed(); }
            });
            bar.addView(b, new LinearLayout.LayoutParams(Ui.dp(48), Ui.dp(48)));
        }
        TextView t = Ui.text(act, title, 21, Color.WHITE, true);
        if (!back) {
            t.setTextSize(25);
            View mark = new View(act);
            mark.setBackground(Ui.round(Ui.PURPLE, 2, 0, 0));
            bar.addView(mark, new LinearLayout.LayoutParams(Ui.dp(4), Ui.dp(23)));
        }
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(Ui.dp(12), 0, 0, 0);
        bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return bar;
    }

    static View animeRow(final MainActivity act, final Anime a) {
        LinearLayout card = new LinearLayout(act);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(12), Ui.dp(10));
        card.setBackground(Ui.glass(18, false));
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.grad(new int[]{0xFF303030, 0xFF121212},
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, 0, 0, 0));
        FrameLayout pw = new FrameLayout(act);
        pw.addView(poster, new FrameLayout.LayoutParams(-1, -1));
        card.addView(pw, new LinearLayout.LayoutParams(Ui.dp(68), Ui.dp(94)));
        Ui.clip(poster, 12);
        Ui.poster(poster, a, Ui.dp(100));

        LinearLayout tx = new LinearLayout(act);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(12), 0, 0, 0);
        TextView title = Ui.text(act, a.title, 14, Color.WHITE, true);
        title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(title);
        String meta = a.type.isEmpty() ? a.status : a.status.isEmpty() ? a.type : a.type + "  •  " + a.status;
        if (!meta.isEmpty()) {
            TextView m = Ui.text(act, meta, 11.5f, Ui.MUTED, false);
            m.setPadding(0, Ui.dp(5), 0, 0);
            tx.addView(m);
        }
        TextView open = Ui.text(act, "Lihat detail  ›", 12, Ui.PURPLE, true);
        open.setPadding(0, Ui.dp(8), 0, 0);
        tx.addView(open);
        card.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(9);
        card.setLayoutParams(lp);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.openDetail(a); }
        });
        return card;
    }

    /** Poster tile for 3-column grids. */
    static View posterCard(final MainActivity act, final Anime a) {
        LinearLayout c = new LinearLayout(act);
        c.setOrientation(LinearLayout.VERTICAL);
        ImageView poster = new ImageView(act);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(Ui.grad(new int[]{0xFF303030, 0xFF121212},
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR, 0, 0, 0));
        FrameLayout pw = new FrameLayout(act);
        pw.addView(poster, new FrameLayout.LayoutParams(-1, -1));
        c.addView(pw, new LinearLayout.LayoutParams(-1, 0, 1));
        Ui.clip(poster, 14);
        Ui.poster(poster, a, Ui.dp(140));
        TextView t = Ui.text(act, a.title, 12.5f, Color.WHITE, true);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(Ui.dp(2), Ui.dp(5), Ui.dp(2), 0);
        c.addView(t, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.openDetail(a); }
        });
        return c;
    }

    static TextView button(Context c, String label, final Runnable click) {
        TextView b = Ui.text(c, label, 13.5f, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.dp(16), Ui.dp(13), Ui.dp(16), Ui.dp(13));
        b.setMinHeight(Ui.dp(48));
        b.setBackground(Ui.primary(15));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { click.run(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    static TextView softButton(Context c, String label, final Runnable click) {
        TextView b = button(c, label, click);
        b.setBackground(Ui.glass(16, false));
        return b;
    }

    static TextView note(Context c, String msg) {
        TextView t = Ui.text(c, msg, 13, Ui.MUTED, false);
        t.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(16));
        t.setBackground(Ui.glass(16, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(8);
        t.setLayoutParams(lp);
        if (msg.startsWith("Memuat")) {   // loading notes breathe so the screen never looks frozen
            final android.animation.ObjectAnimator an = android.animation.ObjectAnimator.ofFloat(t, "alpha", 1f, 0.35f);
            an.setDuration(700); an.setRepeatMode(android.animation.ValueAnimator.REVERSE); an.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            t.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { an.start(); }
                @Override public void onViewDetachedFromWindow(View v) { an.cancel(); v.setAlpha(1f); }
            });
        }
        return t;
    }

    /** Rounded search field with an icon; [cb] is called on every change. */
    static LinearLayout searchBar(Context c, String hint, final OnText cb) {
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(14), 0, Ui.dp(14), 0);
        bar.setBackground(Ui.round(Ui.PANEL, 16, 1, 0x504D81A8));
        bar.addView(new IconView(c, IconView.SEARCH, Ui.PURPLE), new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20)));
        EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setHintTextColor(Ui.MUTED);
        e.setTextColor(Color.WHITE);
        e.setTextSize(14);
        e.setBackground(null);
        e.setPadding(Ui.dp(10), 0, 0, 0);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) { cb.on(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
        bar.addView(e, new LinearLayout.LayoutParams(0, Ui.dp(48), 1));
        return bar;
    }

    static TextView chip(Context c, String label, boolean active) {
        TextView t = Ui.text(c, label, 12.5f, Color.WHITE, active);
        t.setPadding(Ui.dp(13), Ui.dp(8), Ui.dp(13), Ui.dp(8));
        t.setMinimumHeight(Ui.dp(40));
        t.setGravity(Gravity.CENTER);
        t.setBackground(active ? Ui.primary(14) : Ui.round(Ui.PANEL_2, 14, 0, 0));
        return t;
    }

    static void gap(ViewGroup g, int dp) { g.addView(new View(g.getContext()), new LinearLayout.LayoutParams(1, Ui.dp(dp))); }
}
