package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** Kept for layout compatibility. The comic theme has no animated glow, so this is transparent (or flat black when solid). */
public final class AuroraView extends View {
    private final boolean solid;

    public AuroraView(Context c, boolean solid) {
        super(c);
        this.solid = solid;
    }

    @Override protected void onDraw(Canvas c) {
        if (solid) c.drawColor(0xFF050505);
    }
}
