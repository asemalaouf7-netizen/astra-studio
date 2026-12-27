package com.astra.launcher;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** Original procedural artwork, no wallpaper read or image transmission. */
public final class AstraBackdrop extends Drawable {
 private final LauncherConfig c;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 public AstraBackdrop(LauncherConfig config){c=config;}
 @Override public void draw(Canvas canvas){
  Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;canvas.save();canvas.translate(b.left,b.top);
  int[] theme=c.colors();p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff090b10,Color.rgb(Color.red(theme[0])/2,Color.green(theme[0])/2,Color.blue(theme[0])/2),0xff090b10},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);
  float r=Math.max(w,h)*.65f;
  p.setShader(new RadialGradient(w*.88f,h*.13f,r,new int[]{LauncherConfig.alpha(theme[1],c.visualStyle==1?53:32),0x00101010},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);p.setShader(null);
  if(c.visualStyle==1){
    // Orbit: luminous concentric arcs and a low glow at the bottom.
    p.setShader(new RadialGradient(w*.06f,h*.89f,r,new int[]{LauncherConfig.alpha(c.accent,15),0x00000000},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);p.setShader(null);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w/380f));p.setColor(LauncherConfig.alpha(c.accent,11));for(int i=0;i<4;i++){float d=w*(.28f+i*.13f);canvas.drawCircle(w*.92f,h*.11f,d,p);}
    p.setColor(LauncherConfig.alpha(c.accent,17));canvas.drawCircle(w*.26f,h*.83f,w*.55f,p);
  }else if(c.visualStyle==2){
    // Editorial: architectural bands, understated fine rules rather than glass waves.
    p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(w*.15f,h*.15f,w*.85f,h*.75f,new int[]{0x002c2538,0x151b2534,LauncherConfig.alpha(theme[1],12)},null,Shader.TileMode.CLAMP));Path q=new Path();q.moveTo(w*.24f,0);q.lineTo(w,0);q.lineTo(w,h*.8f);q.close();canvas.drawPath(q,p);p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w/500f));p.setColor(LauncherConfig.alpha(c.accent,12));canvas.drawLine(w*.94f,0,w*.94f,h,p);canvas.drawLine(0,h*.29f,w,h*.29f,p);
  }else{
    // Studio noir: a soft curved highlight, deliberately away from text.
    p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(w*.02f,h*.02f,w*.82f,h*.8f,new int[]{0x00ffffff,LauncherConfig.alpha(c.accent,5),0x00000000},null,Shader.TileMode.CLAMP));Path q=new Path();q.moveTo(w,0);q.cubicTo(w*.23f,h*.16f,w*.84f,h*.48f,w*.33f,h);q.lineTo(w,h);q.close();canvas.drawPath(q,p);p.setShader(null);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w/650f));p.setColor(LauncherConfig.alpha(c.accent,8));canvas.drawPath(q,p);
  }
  p.setStyle(Paint.Style.FILL);canvas.restore();
 }
 @Override public void setAlpha(int alpha){p.setAlpha(alpha);}
 @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
 @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
