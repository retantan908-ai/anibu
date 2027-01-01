package com.anibu.app;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;

/** A translucent material with a curved edge and a touch-position highlight.
 * Shaders are reused until the view is resized. No screen captures or per-frame bitmaps. */
final class LiquidSurface extends GradientDrawable {
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final float corner;
    private final boolean oval;
    private boolean held;
    private final int tint;
    private Shader shine, reflection, touch;
    private final Matrix location = new Matrix();

    LiquidSurface(float radius, boolean circle, int accent, boolean strong) {
        super(Orientation.TL_BR, new int[]{
                mix(Ui.PANEL_2, accent, strong ? .45f : .16f, strong ? 222 : 172),
                mix(Ui.PANEL, accent, .035f, strong ? 227 : 163),
                mix(Ui.PANEL, accent, .15f, strong ? 230 : 187)});
        tint = accent;
        corner = Ui.dp(radius);
        oval = circle;
        if (circle) setShape(OVAL); else setCornerRadius(corner);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1f, Ui.dp(10) * .105f));
    }

    private static int mix(int a, int b, float k, int alpha) {
        return Color.argb(alpha, Math.round(Color.red(a)*(1-k)+Color.red(b)*k),
                Math.round(Color.green(a)*(1-k)+Color.green(b)*k),
                Math.round(Color.blue(a)*(1-k)+Color.blue(b)*k));
    }

    @Override protected void onBoundsChange(Rect b) {
        super.onBoundsChange(b);
        if (b.isEmpty()) return;
        box.set(b);
        float half = edge.getStrokeWidth()/2;
        box.inset(half, half);
        float w=b.width(), h=b.height();
        shine = new LinearGradient(b.left,b.top,b.left+w*.18f,b.bottom,
                new int[]{0x48FFFFFF,0x12E6FBFF,0x02FFFFFF,0x12ACCCFF},
                new float[]{0,.31f,.61f,1}, Shader.TileMode.CLAMP);
        reflection = new RadialGradient(b.right-w*.07f,b.bottom,Math.max(w*.48f,h*.72f),
                (tint & 0xffffff) | 0x44000000,0,Shader.TileMode.CLAMP);
        edge.setShader(new LinearGradient(b.left,b.top,b.right,b.bottom,
                new int[]{0xDEFFFFFF,0x568DDAFF,0x26FFFFFF,0x789CAFFF,0xBEFFFFFF},
                new float[]{0,.24f,.55f,.85f,1}, Shader.TileMode.CLAMP));
        touch = new RadialGradient(0,0,Math.max(w,h)*.66f,0x6AFFFFFF,0,Shader.TileMode.CLAMP);
        setHotspot(b.exactCenterX(),b.exactCenterY());
    }

    @Override public boolean isStateful() { return true; }

    @Override protected boolean onStateChange(int[] state) {
        boolean changed = super.onStateChange(state);
        boolean down = false;
        for (int s : state) if (s == android.R.attr.state_pressed) down = true;
        if (held == down) return changed;
        held = down;
        invalidateSelf();
        return true;
    }

    @Override public void setHotspot(float x, float y) {
        if (touch == null) return;
        location.setTranslate(x,y);
        touch.setLocalMatrix(location);
        if (held) invalidateSelf();
    }

    private void layer(Canvas canvas, Paint p, Shader shader) {
        p.setShader(shader);
        p.setAlpha(getAlpha());
        if (oval) canvas.drawOval(box,p);
        else canvas.drawRoundRect(box,corner,corner,p);
    }

    @Override public void draw(Canvas c) {
        super.draw(c);
        if (box.isEmpty() || getBounds().isEmpty()) return;
        layer(c,light,shine);
        layer(c,light,reflection);
        if (held) layer(c,light,touch);
        layer(c,edge,edge.getShader());
    }
}
