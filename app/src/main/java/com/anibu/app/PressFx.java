package com.anibu.app;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;

/** App-wide touch feedback: whatever clickable thing is pressed shrinks a little and springs back, so nothing feels dead. */
final class PressFx {
    private PressFx() {}
    private static View pressed;
    private static float sx, sy, baseAlpha = 1f;
    private static final int[] loc = new int[2];

    static void onTouch(Activity a, MotionEvent ev) { dispatch(a, ev); }

    static void dispatch(Activity a, MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                release();
                View v = hit(a.getWindow().getDecorView(), ev.getRawX(), ev.getRawY());
                if (v == null) return;
                pressed = v; sx = ev.getRawX(); sy = ev.getRawY(); baseAlpha = v.getAlpha();
                int w = v.getWidth(), h = v.getHeight(), sw = a.getResources().getDisplayMetrics().widthPixels;
                float f = (w > sw * 0.9f && h > Ui.dp(120)) ? 0.988f : (w > sw * 0.5f || h > Ui.dp(120)) ? 0.965f : 0.92f;
                if (f < 0.95f) v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                v.animate().cancel();
                v.animate().scaleX(f).scaleY(f).alpha(baseAlpha * 0.86f).setDuration(80).setInterpolator(null).start();
                break;
            }
            case MotionEvent.ACTION_MOVE:
                if (pressed != null) {
                    int slop = ViewConfiguration.get(pressed.getContext()).getScaledTouchSlop();
                    if (Math.abs(ev.getRawX() - sx) > slop || Math.abs(ev.getRawY() - sy) > slop) release();
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                release();
                break;
            default: break;
        }
    }

    private static void release() {
        View v = pressed;
        pressed = null;
        if (v == null) return;
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f).alpha(baseAlpha).setDuration(220).setInterpolator(new OvershootInterpolator(2.4f)).start();
    }

    private static View hit(View v, float x, float y) {
        if (v.getVisibility() != View.VISIBLE) return null;
        v.getLocationOnScreen(loc);
        if (x < loc[0] || x > loc[0] + v.getWidth() || y < loc[1] || y > loc[1] + v.getHeight()) return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                View r = hit(g.getChildAt(i), x, y);
                if (r != null) return r;
            }
        }
        if (v instanceof EditText || !v.isClickable() || !v.isEnabled() || v.getWidth() == 0) return null;
        return v;
    }
}
