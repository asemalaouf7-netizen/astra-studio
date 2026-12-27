package com.astra.launcher;
import java.util.*;
public final class ConfigRegression{
 static int checks;
 static void ok(boolean x,String note){checks++;if(!x)throw new AssertionError(note);}
 public static void main(String[] args){
  HashMap<String,Object> p=new HashMap<>();
  LauncherConfig a=new LauncherConfig(p,false);ok(a.columns==4&&a.shape==0&&a.iconSize==52,"default grid");ok(a.dockEnabled&&a.dockLabels&&a.labels&&a.showClock&&a.showDate&&a.showBattery&&a.showSearch,"default visibility");
  ok(new LauncherConfig(p,true).arabic,"device Arabic default");
  p.put("columns",5);p.put("accent",3);p.put("shape",1);p.put("arabic",true);p.put("pins","pkg/A|pkg/B");p.put("dock_initialized",true);
  LauncherConfig old=new LauncherConfig(p,false);ok(old.columns==5&&old.accentIndex==3&&old.shape==1&&old.arabic,"v0.1 choices preserved");ok(p.get("pins").equals("pkg/A|pkg/B"),"v0.1 pins untouched");
  p.put("theme",4);p.put("accent",5);p.put("columns",6);p.put("rows",8);p.put("shape",2);p.put("icon_size",68);p.put("grid_gap",16);p.put("label_size",14);p.put("glass_opacity",85);p.put("dock_limit",6);p.put("dock_size",56);p.put("clock_format",2);p.put("sort",2);
  for(String k:new String[]{"labels","frames","outline","dock_enabled","dock_labels","show_clock","show_date","show_battery","show_search","show_count"})p.put(k,false);
  for(String k:new String[]{"show_seconds","clear_search","compact_header"})p.put(k,true);
  LauncherConfig b=new LauncherConfig(p,false);ok(b.theme==4&&b.accentIndex==5&&b.columns==6&&b.rows==8&&b.shape==2,"visual preferences");
  ok(b.iconSize==68&&b.gap==16&&b.labelSize==14&&b.opacity==85&&b.dockSize==56&&b.dockLimit==6,"sizing");
  ok(b.clockFormat==2&&b.sort==2&&b.showSeconds&&b.clearSearch&&b.compactHeader,"behavior preferences");
  ok(!b.labels&&!b.frames&&!b.outline&&!b.dockEnabled&&!b.dockLabels&&!b.showClock&&!b.showDate&&!b.showBattery&&!b.showSearch&&!b.showAppCount,"all toggles");
  p.put("columns",99);p.put("rows",-1);p.put("accent",99);p.put("icon_size",1);p.put("shape",99);p.put("glass_opacity",99);
  LauncherConfig bad=new LauncherConfig(p,false);ok(bad.columns==6&&bad.rows==3&&bad.accentIndex==5&&bad.iconSize==40&&bad.shape==2&&bad.opacity==85,"range guards");
  p.put("dock_limit","nonsense");LauncherConfig malformed=new LauncherConfig(p,false);ok(malformed.dockLimit==5,"unexpected type default");
  for(int width:new int[]{280,320,360,420,720})for(int col=3;col<=6;col++)for(int size=40;size<=68;size++){int cell=width/col;int fit=LauncherConfig.fitIcon(size,cell);ok(fit<=size&&fit<=cell&&fit>=30,"safe icon fit");}
  for(int available:new int[]{0,90,180,340,600})for(int rows=3;rows<=8;rows++)for(int gap=2;gap<=16;gap++)for(boolean labels:new boolean[]{false,true}){int actual=LauncherConfig.rowHeight(available,rows,gap,68,labels,14);ok(actual>=68+8+(labels?24:0),"row doesn't clip icon/label");}
  int[] cols=b.colors();cols[0]=0;ok(b.colors()[0]!=0,"defensive color palettes");
  ok((LauncherConfig.alpha(0xff112233,50)>>>24)==128,"alpha");ok((LauncherConfig.alpha(0xff112233,100)>>>24)==255,"alpha max");
  HashSet<String> reset=new HashSet<>(Arrays.asList(LauncherConfig.APPEARANCE_KEYS));ok(reset.size()==LauncherConfig.APPEARANCE_KEYS.length,"unique settings reset keys");ok(!reset.contains("pins")&&!reset.contains("dock_initialized"),"reset preserves pins");
  System.out.println("CONFIG_REGRESSION_PASS checks="+checks);
 }
}
