package com.astra.launcher;
import java.util.*;
/** Fixed desktop slot positions (not a list of every installed app). No package operations. */
public final class DesktopLayout {
 public static final String KEY="desktop_slots_v1";
 public static final int MAX_SLOTS=480;
 private final TreeMap<Integer,String> slots=new TreeMap<>();
 public DesktopLayout(){}
 public DesktopLayout(String encoded){
  if(encoded==null)return;
  for(String line:encoded.split("\\n")){int colon=line.indexOf(':');if(colon<=0)continue;try{
    int slot=Integer.parseInt(line.substring(0,colon));String id=line.substring(colon+1);
    if(valid(slot)&&validId(id)&&!slots.containsKey(slot)&&!slots.containsValue(id))slots.put(slot,id);
  }catch(NumberFormatException ignored){}}
 }
 private static boolean valid(int slot){return slot>=0&&slot<MAX_SLOTS;}
 private static boolean validId(String id){return id!=null&&!id.trim().isEmpty()&&id.length()<=800&&id.indexOf('\n')<0&&id.indexOf('\r')<0;}
 public String get(int slot){return slots.get(slot);}
 public int find(String id){for(Map.Entry<Integer,String> e:slots.entrySet())if(e.getValue().equals(id))return e.getKey();return -1;}
 public int count(){return slots.size();}
 public int pages(int capacity){if(capacity<=0)throw new IllegalArgumentException("capacity");return slots.isEmpty()?1:slots.lastKey()/capacity+1;}
 public int firstFree(int start,int end){for(int i=Math.max(0,start);i<Math.min(MAX_SLOTS,end);i++)if(!slots.containsKey(i))return i;return -1;}
 /** A shortcut may occur only once; use preferred empty slot or a free slot on/after page. */
 public int add(String id,int preferred,int begin){
  if(!validId(id))return -1;int old=find(id);if(old>=0)return old;
  int pos=valid(preferred)&&!slots.containsKey(preferred)?preferred:firstFree(begin,MAX_SLOTS);
  if(pos<0)pos=firstFree(0,begin);
  if(pos>=0)slots.put(pos,id);return pos;
 }
 /** Drag to an empty position or swap two occupied positions without discarding either. */
 public boolean move(int from,int to){
  if(!valid(from)||!valid(to)||from==to||!slots.containsKey(from))return false;
  String source=slots.get(from),other=slots.get(to);
  if(other==null)slots.remove(from);else slots.put(from,other);slots.put(to,source);return true;
 }
 public boolean remove(int slot){return slots.remove(slot)!=null;}
 public String encode(){StringBuilder s=new StringBuilder();for(Map.Entry<Integer,String> e:slots.entrySet())s.append(e.getKey()).append(':').append(e.getValue()).append('\n');return s.toString();}
}
