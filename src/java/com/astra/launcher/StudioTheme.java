package com.astra.launcher;
import java.util.*;
/** Coordinated appearance only: never changes grid positions, pins, folders or widgets. */
public final class StudioTheme {
 public static final String[] EN={"Obsidian","Jade","Glacier","Champagne"},AR={"أوبسيديان","يشم","جليدي","شمبانيا"};
 private static final int[][] SPEC={{3,4,0,4,0,1,0,35,0,1,12},{1,2,1,2,1,1,0,38,1,3,12},{0,0,1,3,0,1,0,36,0,1,10},{4,4,2,1,2,1,0,30,1,2,12}};
 private static final String[] KEYS={"theme","accent","visual_style","wallpaper_mode","shape","icon_treatment","wallpaper_fit","glass_opacity","dashboard_clock_style","dashboard_clock_color","wallpaper_dim"};
 public static Map<String,Integer> values(int id){if(id<0||id>=SPEC.length)throw new IllegalArgumentException("preset"); Map<String,Integer> m=new LinkedHashMap<>();for(int i=0;i<KEYS.length;i++)m.put(KEYS[i],SPEC[id][i]);return m;}
 public static LauncherConfig preview(Map<String,?> existing,boolean ar,int id){Map<String,Object> combined=new HashMap<>(existing);combined.putAll(values(id));return new LauncherConfig(combined,ar);}
}
