package com.anibu.app;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
/** Original illustrated face placeholder for the profile; crown remains a small badge. */
public final class ProfileAvatarView extends View {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 public ProfileAvatarView(Context c){super(c);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;c.save();c.scale(w/100f,h/100f);
 p.setShader(new android.graphics.LinearGradient(0,0,100,100,0xFF32145D,0xFF9B55E8,android.graphics.Shader.TileMode.CLAMP));c.drawCircle(50,50,49,p);p.setShader(null);
 p.setColor(0xFF24133B);c.drawOval(12,23,88,108,p);p.setColor(0xFFFFD8C7);c.drawOval(29,27,71,78,p);
 p.setColor(0xFF21102F);Path hair=new Path();hair.moveTo(20,49);hair.quadTo(12,5,50,10);hair.quadTo(92,5,81,53);hair.lineTo(72,39);hair.lineTo(67,25);hair.quadTo(47,43,27,28);hair.close();c.drawPath(hair,p);
 p.setColor(0xFF6B35A8);c.drawOval(35,48,45,54,p);c.drawOval(55,48,65,54,p);p.setColor(0xFF5A2C82);c.drawArc(43,58,57,68,0,180,false,p);c.restore();}
}