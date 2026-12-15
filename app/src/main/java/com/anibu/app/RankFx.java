package com.anibu.app;

import android.animation.ValueAnimator;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

/** Glow effects for members at VIP rank (index 5) and above; stronger for higher ranks. */
final class RankFx {
    private RankFx() {}
    static final int VIP = 5;

    static void apply(final TextView name, int rank) {
        if (rank < VIP) return;
        final int tier = rank - VIP;            // 0 VIP, 1 Elite, 2 Legend, 3+ higher
        final int[] pal = {0xFFFFFFFF, 0xFFE8E8E8, 0xFFFFE27A, 0xFFFFC2F0, 0xFF9AF0FF};
        final int col = pal[Math.min(tier, pal.length - 1)];
        final float max = Ui.dp(5 + tier * 2);
        final ValueAnimator va = ValueAnimator.ofFloat(0.25f, 1f);
        va.setDuration(1100 - Math.min(tier, 3) * 150);
        va.setRepeatMode(ValueAnimator.REVERSE);
        va.setRepeatCount(ValueAnimator.INFINITE);
        va.addUpdateListener(a -> name.setShadowLayer(max * (float) a.getAnimatedValue(), 0, 0, col));
        name.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { if (!va.isStarted()) va.start(); }
            @Override public void onViewDetachedFromWindow(View v) { va.cancel(); }
        });
        if (name.isAttachedToWindow()) va.start();
        if (tier >= 1) name.setTypeface(name.getTypeface(), android.graphics.Typeface.BOLD);
    }

    /** Subtle pulse for the badge of top ranks. */
    static void pulse(final View badge, int rank) {
        if (rank < VIP + 2) return;
        final ValueAnimator va = ValueAnimator.ofFloat(1f, 1.12f);
        va.setDuration(900);
        va.setRepeatMode(ValueAnimator.REVERSE);
        va.setRepeatCount(ValueAnimator.INFINITE);
        va.addUpdateListener(a -> { float s = (float) a.getAnimatedValue(); badge.setScaleX(s); badge.setScaleY(s); });
        badge.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { if (!va.isStarted()) va.start(); }
            @Override public void onViewDetachedFromWindow(View v) { va.cancel(); }
        });
        if (badge.isAttachedToWindow()) va.start();
    }
}
