package com.astra.launcher;
import java.util.*;
public final class WidgetRegression{
 static int n;static void ok(boolean test,String desc){n++;if(!test)throw new AssertionError(desc);}
 static String app(int i){return "com.test.app"+i+"/.Main";}
 static WidgetLayout.Item clock(int n,int w,int h){return new WidgetLayout.Item(n,WidgetLayout.CLOCK,-1,w,h,2,3,true);}
 static WidgetLayout.Item nativeW(int n,int w,int h){return new WidgetLayout.Item(n,WidgetLayout.ANDROID,-1,w,h,0,0,false);}
 static void valid(WidgetLayout layout,DesktopLayout desktop,int cols,int rows){
  HashSet<Integer> occupied=new HashSet<>(),ids=new HashSet<>();
  for(WidgetLayout.Item item:layout.all()){
   ok(ids.add(item.id),"unique ID");if(item.anchor<0)continue;ok(layout.fits(item.id,item.anchor,item.w,item.h,desktop,cols,rows),"fits no collision");
   for(int y=0;y<item.h;y++)for(int x=0;x<item.w;x++){int slot=item.anchor+y*cols+x;ok(desktop.get(slot)==null&&occupied.add(slot),"does not cover app or other widget");ok(layout.occupying(slot,cols,rows)==item,"lookup matches placement");}
  }
 }
 public static void main(String[] args){
  DesktopLayout desk=new DesktopLayout();desk.add(app(0),0,0);desk.add(app(1),5,0);String original=desk.encode();
  WidgetLayout l=new WidgetLayout();WidgetLayout.Item a=clock(l.nextClockId(),2,2);ok(l.add(a,0,desk,4,5),"place clock");ok(a.anchor!=0&&a.id<0,"find free rectangle");
  WidgetLayout.Item b=nativeW(91,3,2);ok(l.add(b,0,desk,4,5),"place native");valid(l,desk,4,5);
  int old=b.anchor;ok(!l.move(b.id,0,desk,4,5)&&b.anchor==old,"no overwrite app");ok(!l.move(b.id,a.anchor,desk,4,5),"no overwrite widget");ok(l.move(b.id,40,desk,4,5)&&b.anchor==40,"cross-page move");ok(l.pages(4,5)>=3,"widget pages count");
  ok(l.resize(a.id,4,2,desk,4,5),"resize clock");valid(l,desk,4,5);ok(desk.encode().equals(original),"apps preserved");
  WidgetLayout copy=new WidgetLayout(l.encode());ok(copy.encode().equals(l.encode()),"exact roundtrip IDs/spans/style/color/date");ok(copy.get(a.id).color==3&&copy.get(a.id).style==2&&copy.get(a.id).date,"clock customization survives");
  ok(!copy.add(nativeW(91,1,1),0,desk,4,5),"duplicate host id rejected");ok(copy.remove(a.id)&&copy.get(91)!=null,"remove only selected widget");
  WidgetLayout l2=new WidgetLayout();WidgetLayout.Item large=nativeW(7,4,2);ok(l2.add(large,20,desk,4,5),"large native");l2.normalize(desk,3,5);ok(l2.get(7).anchor==-1&&l2.get(7).w==4,"too-small grid preserves native ID and original span unplaced");l2.normalize(desk,4,5);ok(l2.get(7).anchor>=0&&l2.get(7).w==4,"restored when grid enlarged");valid(l2,desk,4,5);
  ok(!l2.add(nativeW(8,5,1),1,desk,4,5),"reject native too-wide");
  WidgetLayout invalid=new WidgetLayout("2,1,0,2,2,0,0,1\n-1,0,0,2,2,0,0,1\n8,0,3,9,99,7,8,0\n8,0,0,1,1,0,0,0\n99,0,500,1,1,0,0,0\n");ok(invalid.count()==1&&invalid.get(8).w==6&&invalid.get(8).h==8,"malformed rows sanitized");
  DesktopLayout full=new DesktopLayout();for(int i=0;i<DesktopLayout.MAX_SLOTS;i++)full.add(app(i),i,0);ok(!new WidgetLayout().add(clock(-1,1,1),0,full,4,5),"full desktop safely rejects");
  ok(WidgetLayout.spanForPixels(300,3f,75)==2&&WidgetLayout.spanForPixels(300,1f,75)==4&&WidgetLayout.spanForPixels(0,3f,90)==1,"metadata pixels converted to dp");
  Random rng=new Random(404);WidgetLayout rnd=new WidgetLayout();int sw=4,sh=5;
  for(int k=0;k<600;k++){int id=rng.nextInt(60)+1,slot=rng.nextInt(100),w=rng.nextInt(4)+1,h=rng.nextInt(4)+1;switch(k%5){
  case 0:rnd.add(nativeW(id,w,h),slot,desk,sw,sh);break;
  case 1:rnd.move(id,slot,desk,sw,sh);break;
  case 2:rnd.resize(id,w,h,desk,sw,sh);break;
  case 3:rnd.remove(id);break;
  case 4:sw=3+rng.nextInt(4);sh=3+rng.nextInt(5);rnd.normalize(desk,sw,sh);break;}
  if(k%5==0){valid(rnd,desk,sw,sh);WidgetLayout reload=new WidgetLayout(rnd.encode());ok(reload.encode().equals(rnd.encode()),"random persistence");}}
  ok(desk.encode().equals(original),"random widget changes preserve all shortcuts");ok(!Arrays.asList(LauncherConfig.APPEARANCE_KEYS).contains(WidgetLayout.KEY),"reset does not remove widget placements");
  Map<String,Object> conf=new HashMap<>();conf.put("wallpaper_mode",5);conf.put("wallpaper_fit",1);conf.put("wallpaper_dim",75);conf.put("dashboard_clock_style",2);conf.put("dashboard_clock_color",5);LauncherConfig cfg=new LauncherConfig(conf,false);
  ok(cfg.wallpaper==5&&cfg.wallpaperFit==1&&cfg.wallpaperDim==75&&cfg.dashboardClock==2&&cfg.dashboardColor==5,"all new visual settings persist");
  System.out.println("WIDGET_REGRESSION_PASS checks="+n);
 }
}
