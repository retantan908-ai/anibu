package com.anibu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Original NexaStream crown mark, drawn in vector paths (no emoji or external asset). */
public final class CrownMarkView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    public CrownMarkView(Context context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w=getWidth(), h=getHeight();
        if(w<=0||h<=0)return;
        canvas.save();
        float sx=w/100f, sy=h/82f; canvas.scale(sx,sy);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new android.graphics.LinearGradient(0,0,100,82,
            new int[]{0xFFFFE6A6,0xFFB77BFF,0xFF7135D7},null,android.graphics.Shader.TileMode.CLAMP));
        Path crown=new Path();
        crown.moveTo(12,23); crown.lineTo(29,39); crown.lineTo(39,12);
        crown.lineTo(51,37); crown.lineTo(69,10); crown.lineTo(73,39);
        crown.lineTo(91,22); crown.lineTo(83,67); crown.quadTo(51,76,18,67); crown.close();
        canvas.drawPath(crown,paint);
        paint.setShader(null); paint.setColor(0xFFFFE9B8);
        canvas.drawCircle(12,20,6,paint); canvas.drawCircle(39,9,6,paint);
        canvas.drawCircle(69,7,6,paint); canvas.drawCircle(92,19,6,paint);
        paint.setColor(0xFF281342); canvas.drawRoundRect(new RectF(17,66,84,76),4,4,paint);
        paint.setColor(0xFFFFD98A); canvas.drawRoundRect(new RectF(25,69,76,72),2,2,paint);
        canvas.restore();
    }
}