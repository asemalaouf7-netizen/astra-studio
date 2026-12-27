package com.astra.launcher;
import java.util.*;
/** Sparse home rectangles. Positive IDs are genuine Android host IDs, negative IDs are Astra clocks. */
public final class WidgetLayout {
 public static final String KEY="desktop_widgets_v1";
 public static final int ANDROID=0,CLOCK=1;
 public static int spanForPixels(int pixels,float density,int cellDp){return Math.max(1,(int)Math.ceil(Math.max(1,pixels)/Math.max(.5f,density)/Math.max(1,cellDp)));}
 public static final class Item{
  public final int id,type; public int anchor,w,h,style,color; public boolean date;
  public Item(int id,int type,int anchor,int w,int h,int style,int color,boolean date){this.id=id;this.type=type;this.anchor=anchor;this.w=w;this.h=h;this.style=style;this.color=color;this.date=date;}
  Item copy(){return new Item(id,type,anchor,w,h,style,color,date);}
 }
 private final LinkedHashMap<Integer,Item> items=new LinkedHashMap<>();
 public WidgetLayout(){}
 public WidgetLayout(String encoded){if(encoded==null)return;for(String row:encoded.split("\\n")){String[] f=row.split(",");if(f.length!=8)continue;try{
  int id=Integer.parseInt(f[0]),type=Integer.parseInt(f[1]);if((type==ANDROID&&id<=0)||(type==CLOCK&&id>=0)||(type!=ANDROID&&type!=CLOCK)||items.containsKey(id))continue;
  int anchor=Integer.parseInt(f[2]);if(anchor< -1||anchor>=DesktopLayout.MAX_SLOTS)continue;
  Item item=new Item(id,type,anchor,bound(Integer.parseInt(f[3]),1,6),bound(Integer.parseInt(f[4]),1,8),bound(Integer.parseInt(f[5]),0,2),bound(Integer.parseInt(f[6]),0,5),"1".equals(f[7]));
  items.put(id,item);
 }catch(NumberFormatException ignored){}}}
 private static int bound(int x,int a,int b){return Math.max(a,Math.min(b,x));}
 public Collection<Item> all(){return Collections.unmodifiableCollection(items.values());}
 public Item get(int id){return items.get(id);}
 public int count(){return items.size();}
 public int nextClockId(){int id=-1;while(items.containsKey(id))id--;return id;}
 public String encode(){StringBuilder s=new StringBuilder();for(Item i:items.values())s.append(i.id).append(',').append(i.type).append(',').append(i.anchor).append(',').append(i.w).append(',').append(i.h).append(',').append(i.style).append(',').append(i.color).append(',').append(i.date?1:0).append('\n');return s.toString();}
 private boolean rectValid(int anchor,int w,int h,int cols,int rows){if(anchor<0||anchor>=DesktopLayout.MAX_SLOTS||cols<1||rows<1||w<1||h<1)return false;int cap=cols*rows,p=anchor%cap;return p%cols+w<=cols&&p/cols+h<=rows&&anchor+(h-1)*cols+w-1<DesktopLayout.MAX_SLOTS;}
 private boolean inside(Item widget,int slot,int cols,int rows){if(widget.anchor<0||slot<0||widget.anchor/(cols*rows)!=slot/(cols*rows))return false;int a=widget.anchor%(cols*rows),s=slot%(cols*rows);return s%cols>=a%cols&&s%cols<a%cols+widget.w&&s/cols>=a/cols&&s/cols<a/cols+widget.h;}
 public Item occupying(int slot,int cols,int rows){for(Item i:items.values())if(inside(i,slot,cols,rows))return i;return null;}
 public boolean fits(int exclude,int anchor,int w,int h,DesktopLayout desktop,int cols,int rows){
  if(!rectValid(anchor,w,h,cols,rows))return false;
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){int slot=anchor+y*cols+x;if(desktop.get(slot)!=null)return false;for(Item i:items.values())if(i.id!=exclude&&inside(i,slot,cols,rows))return false;}
  return true;
 }
 /** Search from the current page, then earlier pages. Never overwrite another app/widget. */
 public int findSpot(int exclude,int preferred,int w,int h,DesktopLayout desk,int cols,int rows){
  if(fits(exclude,preferred,w,h,desk,cols,rows))return preferred;
  int start=Math.max(0,Math.min(DesktopLayout.MAX_SLOTS,preferred<0?0:preferred/(cols*rows)*(cols*rows)));
  for(int i=start;i<DesktopLayout.MAX_SLOTS;i++)if(fits(exclude,i,w,h,desk,cols,rows))return i;
  for(int i=0;i<start;i++)if(fits(exclude,i,w,h,desk,cols,rows))return i;
  return -1;
 }
 public boolean add(Item item,int preferred,DesktopLayout desktop,int cols,int rows){
  if(items.containsKey(item.id)||(item.type==ANDROID&&item.id<=0)||(item.type==CLOCK&&item.id>=0)||(item.type!=CLOCK&&item.type!=ANDROID))return false;
  if(item.type==ANDROID&&(item.w>cols||item.h>rows))return false;item.w=bound(item.w,1,cols);item.h=bound(item.h,1,rows);int pos=findSpot(item.id,preferred,item.w,item.h,desktop,cols,rows);if(pos<0)return false;item.anchor=pos;items.put(item.id,item);return true;
 }
 public boolean move(int id,int pos,DesktopLayout desk,int cols,int rows){Item i=get(id);if(i==null||!fits(id,pos,i.w,i.h,desk,cols,rows))return false;i.anchor=pos;return true;}
 public boolean resize(int id,int w,int h,DesktopLayout desk,int cols,int rows){Item i=get(id);if(i==null||w<1||h<1||w>cols||h>rows)return false;int pos=findSpot(id,i.anchor,w,h,desk,cols,rows);if(pos<0)return false;i.w=w;i.h=h;i.anchor=pos;return true;}
 public boolean remove(int id){return items.remove(id)!=null;}
 public int pages(int cols,int rows){int max=0;for(Item i:items.values())if(i.anchor>=0)max=Math.max(max,i.anchor/(cols*rows));return max+1;}
 /** Reflow rectangles after grid settings change, preserving IDs and desktop apps. Unplaced items retained. */
 public boolean normalize(DesktopLayout desk,int cols,int rows){String before=encode();ArrayList<Item> original=new ArrayList<>();for(Item i:items.values())original.add(i.copy());items.clear();for(Item i:original){if(i.type==ANDROID&&(i.w>cols||i.h>rows)){i.anchor=-1;items.put(i.id,i);continue;}i.w=bound(i.w,1,cols);i.h=bound(i.h,1,rows);i.anchor=findSpot(i.id,i.anchor,i.w,i.h,desk,cols,rows);items.put(i.id,i);}return !before.equals(encode());}
}
