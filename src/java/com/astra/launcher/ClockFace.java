package com.astra.launcher;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;
import java.text.*;
/** Local built-in clock, independently selectable color and style. No network or background service. */
public final class ClockFace extends View {
 private final LauncherConfig c;private final int style,color;private final boolean date,hero;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 public ClockFace(Context ctx,LauncherConfig c,int style,int color,boolean showDate,boolean hero){super(ctx);this.c=c;this.style=style;this.color=color;this.date=showDate;this.hero=hero;}
 public static int tint(LauncherConfig c,int index){return new int[]{c.accent,0xfff8f8fa,0xfff5d392,0xffa6e3ce,0xffcdb9ff,0xffffb3ce}[Math.max(0,Math.min(5,index))];}
 private void label(Canvas g,String str,int tint,float size,float x,float baseline,float max,Typeface type){p.setTypeface(type);p.setTextSize(Math.max(6,size));float measure=p.measureText(str);if(measure>max&&measure>0)p.setTextSize(Math.max(6,p.getTextSize()*max/measure));p.setTextAlign(Paint.Align.CENTER);p.setColor(tint);p.setStyle(Paint.Style.FILL);g.drawText(str,x,baseline,p);}
 @Override protected void onDraw(Canvas g){super.onDraw(g);float W=getWidth(),H=getHeight(),d=getResources().getDisplayMetrics().density;if(W<=0||H<=0)return;Locale locale=c.arabic?new Locale("ar"):Locale.ENGLISH;Date now=new Date();boolean use24=c.clockFormat==2||(c.clockFormat==0&&android.text.format.DateFormat.is24HourFormat(getContext()));int tint=tint(c,color);String hm=new SimpleDateFormat(use24?(c.showSeconds?"HH:mm:ss":"HH:mm"):(c.showSeconds?"h:mm:ss a":"h:mm a"),locale).format(now);String day=new SimpleDateFormat("EEE · d MMM",locale).format(now);
  if(style==2){float radius=Math.max(1,Math.min(W*.42f,H*(date?.34f:.44f))),x=W/2,y=H*(date?.40f:.50f);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(.7f,d));p.setColor(LauncherConfig.alpha(tint,35));g.drawCircle(x,y,radius,p);for(int j=0;j<12;j++){double a=Math.PI*j/6-Math.PI/2;float r1=radius*(j%3==0?.82f:.9f);p.setColor(LauncherConfig.alpha(tint,j%3==0?85:48));g.drawLine(x+r1*(float)Math.cos(a),y+r1*(float)Math.sin(a),x+radius*.96f*(float)Math.cos(a),y+radius*.96f*(float)Math.sin(a),p);}Calendar cal=Calendar.getInstance();double hours=(cal.get(Calendar.HOUR)+cal.get(Calendar.MINUTE)/60.0)*Math.PI/6-Math.PI/2,mins=(cal.get(Calendar.MINUTE)+cal.get(Calendar.SECOND)/60.0)*Math.PI/30-Math.PI/2;hand(g,x,y,radius*.57f,hours,tint,2.5f*d);hand(g,x,y,radius*.78f,mins,tint,1.8f*d);if(c.showSeconds)hand(g,x,y,radius*.82f,cal.get(Calendar.SECOND)*Math.PI/30-Math.PI/2,0xffffa8b9,d);p.setStyle(Paint.Style.FILL);p.setColor(tint);g.drawCircle(x,y,2.7f*d,p);if(date)label(g,day,0xffc3c8d4,Math.min(13*d,H*.13f),W/2,H*.94f,W*.93f,Typeface.create("sans-serif",0));
  }else if(style==1){float mid=date?H*.53f:H*.59f;label(g,hm,tint,Math.min(H*.48f,hero?35*d:54*d),W/2,mid,W*.93f,Typeface.create("sans-serif-thin",0));p.setColor(LauncherConfig.alpha(tint,35));p.setStrokeWidth(d);g.drawLine(W*.31f,mid+H*.10f,W*.69f,mid+H*.10f,p);if(date)label(g,day,0xffc3c8d4,Math.min(12*d,H*.15f),W/2,H*.87f,W*.9f,Typeface.DEFAULT);
  }else{label(g,hm,tint,Math.min(H*.54f,hero?42*d:60*d),W/2,date?H*.56f:H*.68f,W*.96f,Typeface.create("sans-serif-light",0));if(date)label(g,day,0xffc3c8d4,Math.min(13*d,H*.18f),W/2,H*.85f,W*.94f,Typeface.DEFAULT);}
  setContentDescription(hm+(date?" · "+day:""));if(isShown())postInvalidateDelayed(c.showSeconds?1000:10000);
 }
 private void hand(Canvas g,float x,float y,float len,double a,int tint,float width){p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(tint);g.drawLine(x,y,x+len*(float)Math.cos(a),y+len*(float)Math.sin(a),p);}
}
