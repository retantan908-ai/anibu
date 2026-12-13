package com.anibu.app;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;

/** App-wide press feedback: whatever clickable view is touched shrinks a little and springs back. Call from Activity.dispatchTouchEvent. */
final class PressFx {
    private static View pressed;

    private PressFx() {}

    static void onTouch(Activity a, MotionEvent e) {
        int act = e.getActionMasked();
        if (act == MotionEvent.ACTION_DOWN) {
            release();
            View root = a.getWindow().getDecorView();
            View v = hit(root, (int) e.getRawX(), (int) e.getRawY());
            if (v != null && v.isEnabled()) {
                pressed = v;
                v.animate().cancel();
                v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start();
            }
        } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
            release();
        }
    }

    private static void release() {
        if (pressed == null) return;
        View v = pressed;
        pressed = null;
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(new OvershootInterpolator(2.2f)).start();
    }

    private static View hit(View v, int x, int y) {
        if (v.getVisibility() != View.VISIBLE) return null;
        int[] l = new int[2];
        v.getLocationOnScreen(l);
        if (x < l[0] || x > l[0] + v.getWidth() || y < l[1] || y > l[1] + v.getHeight()) return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                View r = hit(g.getChildAt(i), x, y);
                if (r != null) return r;
            }
        }
        if (!v.hasOnClickListeners()) return null;
        View root = v.getRootView();
        if (v.getWidth() > root.getWidth() * 0.97f && v.getHeight() > Ui.dp(260)) return null; // big containers stay still
        return v;
    }
}
