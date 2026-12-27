package com.astra.launcher;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.util.AtomicFile;
import java.io.*;
import java.lang.ref.WeakReference;
/** Private launcher wallpaper, never changes the Android system wallpaper. */
public final class PersonalBackdrop extends Drawable {
 private final LauncherConfig cfg;private final int mode,fit,dim;private final Bitmap photo;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);private final AstraBackdrop fallback;
 public PersonalBackdrop(Context ctx,LauncherConfig c){this(c,c.wallpaper,c.wallpaperFit,c.wallpaperDim,c.wallpaper==5?load(ctx):null);}
 public PersonalBackdrop(LauncherConfig c,int mode,int fit,int dim,Bitmap photo){cfg=c;this.mode=mode;this.fit=fit;this.dim=dim;this.photo=photo;fallback=new AstraBackdrop(c);}
 @Override public void draw(Canvas canvas){
  Rect bounds=getBounds();float w=bounds.width(),h=bounds.height();if(w<=0||h<=0)return;
  if(mode==0||(mode==5&&(photo==null||photo.isRecycled()))){fallback.setBounds(bounds);fallback.draw(canvas);p.setShader(null);p.setColor(LauncherConfig.alpha(Color.BLACK,dim));canvas.drawRect(bounds,p);return;}
  canvas.save();canvas.translate(bounds.left,bounds.top);p.setStyle(Paint.Style.FILL);p.setShader(null);
  if(mode==5){
   p.setColor(0xff090b10);canvas.drawRect(0,0,w,h,p);
   float sx=w/photo.getWidth(),sy=h/photo.getHeight(),s=fit==0?Math.max(sx,sy):Math.min(sx,sy),pw=photo.getWidth()*s,ph=photo.getHeight()*s;
   canvas.clipRect(0,0,w,h);canvas.drawBitmap(photo,null,new RectF((w-pw)/2,(h-ph)/2,(w+pw)/2,(h+ph)/2),p);
  }else if(mode==1){
   // Midnight dunes, sweeping basalt and champagne curves.
   gradient(canvas,w,h,new int[]{0xff10121a,0xff2d2a34,0xff0a0b11});
   for(int i=0;i<4;i++){float y=h*(.31f+i*.145f);Path q=new Path();q.moveTo(0,y);q.cubicTo(w*.23f,y-h*.24f,w*.62f,y+h*.17f,w,y-h*.075f);q.lineTo(w,h);q.lineTo(0,h);q.close();p.setShader(new LinearGradient(0,y-h*.15f,w,y+h*.3f,new int[]{0xff121723+i*0x00020202,0xff3c3540-i*0x00050505,0xff12151c},null,Shader.TileMode.CLAMP));canvas.drawPath(q,p);p.setShader(null);}
  }else if(mode==2){
   gradient(canvas,w,h,new int[]{0xff050c10,0xff163a39,0xff0b1b25,0xff05080e});
   for(int i=0;i<5;i++){p.setStrokeWidth(w*.085f);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0x0e9fefe3);Path q=new Path();q.moveTo(-w*.2f,h*(.15f+i*.18f));q.cubicTo(w*.21f,h*(.06f+i*.18f),w*.74f,h*(.8f-i*.095f),w*1.2f,h*(.42f+i*.08f));canvas.drawPath(q,p);}p.setStyle(Paint.Style.FILL);
  }else if(mode==3){
   gradient(canvas,w,h,new int[]{0xff070a17,0xff182250,0xff121431,0xff06080f});
   p.setShader(new RadialGradient(w*.82f,h*.22f,Math.max(w,h)*.65f,new int[]{0x77516bb7,0x00516bb7},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w*.0018f));p.setColor(0x337fa7ea);for(int i=0;i<8;i++)canvas.drawCircle(w*.86f,h*.18f,w*(.15f+i*.105f),p);p.setStyle(Paint.Style.FILL);
  }else{
   gradient(canvas,w,h,new int[]{0xff09090b,0xff222229,0xff141013,0xff0b0b0f});
   p.setStyle(Paint.Style.STROKE);for(int i=0;i<6;i++){Path q=new Path();float a=w*(.08f+i*.13f);q.moveTo(a,-h*.2f);q.cubicTo(a+w*.5f,h*.30f,a-w*.34f,h*.55f,a+w*.5f,h*1.2f);p.setStrokeWidth(Math.max(1,w*(i%2==0?.012f:.002f)));p.setColor(i%2==0?0x205f6476:0x5aba9063);canvas.drawPath(q,p);}p.setStyle(Paint.Style.FILL);
  }
  if(mode!=5){
   p.setStyle(Paint.Style.FILL);
   p.setShader(new RadialGradient(w*.76f,h*.18f,Math.max(w,h)*.75f,new int[]{LauncherConfig.alpha(cfg.accent,23),0x00000000},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);
   p.setShader(new LinearGradient(0,0,w,h,new int[]{0x99000000,0x00000000,0x22000000,0x88000000},new float[]{0f,.29f,.68f,1f},Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);
   p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(.65f,w*.00095f));
   for(int i=0;i<20;i++){float a=i*.016f;Path q=new Path();q.moveTo(-w*.2f,h*(.49f+a));q.cubicTo(w*.26f,h*(.15f+a),w*.46f,h*(1.02f+a),w*1.07f,h*(.58f+a));p.setColor(LauncherConfig.alpha(cfg.accent,i%5==0?12:5));canvas.drawPath(q,p);}
   p.setStyle(Paint.Style.FILL);
  }
  p.setShader(null);p.setColor(LauncherConfig.alpha(Color.BLACK,dim));canvas.drawRect(0,0,w,h,p);canvas.restore();
 }
 private void gradient(Canvas c,float w,float h,int[] colors){p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,w,h,colors,null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);}
 @Override public void setAlpha(int a){p.setAlpha(a);}
 @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
 @Override public int getOpacity(){return PixelFormat.OPAQUE;}
 private static final String FILE="astra_selected_wallpaper.jpg";
 private static WeakReference<Bitmap> cache=new WeakReference<>(null);private static long cachedTimestamp=-1;
 public static File file(Context c){return new File(c.getFilesDir(),FILE);}
 public static synchronized Bitmap load(Context c){File f=file(c);Bitmap b=cache.get();if(!f.isFile())return null;if(b!=null&&!b.isRecycled()&&cachedTimestamp==f.lastModified())return b;
  b=BitmapFactory.decodeFile(f.getAbsolutePath());if(b!=null){cache=new WeakReference<>(b);cachedTimestamp=f.lastModified();}return b;}
 public static Bitmap decode(Context ctx,Uri uri)throws IOException{
  if(Build.VERSION.SDK_INT>=28){return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.getContentResolver(),uri),(decoder,info,src)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();float scale=Math.min(1f,1600f/Math.max(w,h));decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});}
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream stream=ctx.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(stream,null,o);}if(o.outWidth<=0||o.outHeight<=0)throw new IOException("Not a readable image");
  int sample=1;while(Math.max(o.outWidth,o.outHeight)/sample>2000)sample*=2;o.inJustDecodeBounds=false;o.inSampleSize=sample;Bitmap b;try(InputStream stream=ctx.getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(stream,null,o);}if(b==null)throw new IOException("Decode failed");float scale=Math.min(1f,1600f/Math.max(b.getWidth(),b.getHeight()));return scale==1f?b:Bitmap.createScaledBitmap(b,Math.max(1,Math.round(b.getWidth()*scale)),Math.max(1,Math.round(b.getHeight()*scale)),true);
 }
 public static synchronized void save(Context ctx,Bitmap b)throws IOException{AtomicFile f=new AtomicFile(file(ctx));FileOutputStream out=null;try{out=f.startWrite();if(!b.compress(Bitmap.CompressFormat.JPEG,91,out))throw new IOException("Encode failed");f.finishWrite(out);out=null;cache=new WeakReference<>(b);cachedTimestamp=file(ctx).lastModified();}catch(IOException|RuntimeException ex){if(out!=null)f.failWrite(out);throw new IOException("Photo not saved",ex);}}
}
