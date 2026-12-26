package com.anibu.app;

import android.animation.ValueAnimator;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

/** Colour gradient that slowly slides through a text, so titles feel alive. Stops by itself when the view leaves the screen. */
final class Shimmer {
    private Shimmer() {}

    static void text(final TextView t, final float widthDp, final int... colors) {
        final float w = Ui.dp(widthDp);
        int[] cc = new int[colors.length + 1];
        System.arraycopy(colors, 0, cc, 0, colors.length);
        cc[colors.length] = colors[0];
        final LinearGradient g = new LinearGradient(0, 0, w, 0, cc, null, Shader.TileMode.REPEAT);
        t.getPaint().setShader(g);
        final Matrix m = new Matrix();
        final ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(3600);
        va.setRepeatCount(ValueAnimator.INFINITE);
        va.setInterpolator(new LinearInterpolator());
        va.addUpdateListener(a -> {
            m.setTranslate(w * (float) a.getAnimatedValue(), 0);
            g.setLocalMatrix(m);
            t.invalidate();
        });
        t.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { if (!va.isStarted()) va.start(); }
            @Override public void onViewDetachedFromWindow(View v) { va.cancel(); }
        });
        if (t.isAttachedToWindow()) va.start();
    }
}
