package com.astra.launcher;
import java.util.*;
public class StudioThemeRegression {
 public static void main(String[] args){
  Set<String> unique=new HashSet<>();int n=0;
  for(int i=0;i<StudioTheme.EN.length;i++){
   Map<String,Object> input=new HashMap<>();input.put("columns",6);input.put("rows",8);input.put("pins","example");input.put("desktop_slots_v1","2:sample");input.put("widget_layout_v1","saved");
   Map<String,Integer> style=StudioTheme.values(i);for(String key:style.keySet()){if(!Arrays.asList(LauncherConfig.APPEARANCE_KEYS).contains(key)||key.equals("columns")||key.equals("rows"))throw new AssertionError(key);n++;}
   LauncherConfig c=StudioTheme.preview(input,false,i);if(c.columns!=6||c.rows!=8||c.wallpaper==5||style.size()!=11||!unique.add(style.toString()))throw new AssertionError("preset corrupts layout or overlaps");n+=5;
   if(!input.get("pins").equals("example")||!input.get("desktop_slots_v1").equals("2:sample")||!input.get("widget_layout_v1").equals("saved"))throw new AssertionError("mutated state");n+=3;
  }
  System.out.println("STUDIO_THEME_PASS checks="+n);
 }
}
