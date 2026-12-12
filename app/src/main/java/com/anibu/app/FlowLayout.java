package com.anibu.app;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Wraps children onto new lines, like a tag cloud. */
public final class FlowLayout extends ViewGroup {
    private final int hGap = Ui.dp(8), vGap = Ui.dp(8);

    public FlowLayout(Context c) { super(c); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int width = MeasureSpec.getSize(wSpec) - getPaddingLeft() - getPaddingRight();
        int x = 0, y = 0, rowH = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (c.getVisibility() == GONE) continue;
            c.measure(MeasureSpec.makeMeasureSpec(Math.max(0, width), MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
            if (x > 0 && x + cw > width) { x = 0; y += rowH + vGap; rowH = 0; }
            x += cw + hGap;
            rowH = Math.max(rowH, ch);
        }
        setMeasuredDimension(MeasureSpec.getSize(wSpec), y + rowH + getPaddingTop() + getPaddingBottom());
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l - getPaddingLeft() - getPaddingRight();
        int x = 0, y = 0, rowH = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (c.getVisibility() == GONE) continue;
            int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
            if (x > 0 && x + cw > width) { x = 0; y += rowH + vGap; rowH = 0; }
            int left = getPaddingLeft() + x, top = getPaddingTop() + y;
            c.layout(left, top, left + cw, top + ch);
            x += cw + hGap;
            rowH = Math.max(rowH, ch);
        }
    }
}
