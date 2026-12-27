package com.astra.launcher;
import java.util.*;
public final class DesktopRegression {
 static int checks;
 static void ok(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
 static String id(int n){return "com.example.app"+n+"/.Main";}
 public static void main(String[] args){
  DesktopLayout d=new DesktopLayout();ok(d.count()==0&&d.pages(20)==1,"empty desktop");
  ok(d.add(id(1),7,0)==7,"add specifically into free slot");ok(d.get(6)==null&&d.get(7).equals(id(1)),"holes retained");
  ok(d.add(id(2),15,0)==15,"add second");ok(d.add(id(1),9,0)==7&&d.count()==2,"duplicate prevented");
  ok(d.move(7,15)&&d.get(7).equals(id(2))&&d.get(15).equals(id(1)),"occupied drop swaps");
  ok(d.move(15,9)&&d.get(15)==null&&d.get(9).equals(id(1)),"drag to empty");
  ok(d.move(9,20)&&d.pages(20)==2&&d.get(20).equals(id(1)),"move across page");
  DesktopLayout reloaded=new DesktopLayout(d.encode());ok(reloaded.encode().equals(d.encode())&&reloaded.get(20).equals(id(1))&&reloaded.get(7).equals(id(2)),"persistence reload");
  ok(reloaded.remove(7)&&reloaded.find(id(2))==-1&&reloaded.find(id(1))==20,"remove only chosen shortcut");
  ok(!d.move(47,3)&&!d.move(7,-1)&&!d.move(7,DesktopLayout.MAX_SLOTS)&&!d.move(7,7),"invalid drag safe");
  ok(d.add("",0,0)==-1&&d.add("x\ny",0,0)==-1&&!d.remove(-1),"malformed input safe");
  DesktopLayout bad=new DesktopLayout("0:"+id(1)+"\n5:"+id(1)+"\n480:"+id(2)+"\n-1:"+id(3)+"\ninvalid\n9:"+id(4)+"\n9:"+id(5)+"\n");
  ok(bad.count()==2&&bad.get(0).equals(id(1))&&bad.get(9).equals(id(4)),"corrupt duplicate invalid persisted rows filtered");
  DesktopLayout full=new DesktopLayout();for(int i=0;i<DesktopLayout.MAX_SLOTS;i++)ok(full.add(id(i),i,0)==i,"fill exact slot");
  ok(full.add("more/App",-1,0)==-1&&full.count()==DesktopLayout.MAX_SLOTS,"no silent overwrite when full");
  ok(full.remove(33)&&full.add("new/App",-1,400)==33,"first free falls back to earlier page");
  ok(full.firstFree(0,DesktopLayout.MAX_SLOTS)==-1,"full page no free slot");
  Random rng=new Random(101);DesktopLayout random=new DesktopLayout();for(int step=0;step<2000;step++){
   int i=rng.nextInt(80),j=rng.nextInt(80);String x=id(rng.nextInt(140));
   if(step%3==0)random.add(x,i,0);else if(step%3==1)random.move(i,j);else random.remove(i);
   if(step%10==0){DesktopLayout copy=new DesktopLayout(random.encode());ok(copy.encode().equals(random.encode()),"persist randomized slots exactly");HashSet<String> seen=new HashSet<>();int count=0;for(int k=0;k<DesktopLayout.MAX_SLOTS;k++){String v=copy.get(k);if(v!=null){ok(seen.add(v),"no duplicate app shortcuts");ok(copy.find(v)==k,"id to position consistent");count++;}}ok(count==copy.count(),"slot count consistent");}
  }
  Map<String,Object> p=new HashMap<>();p.put("visual_style",2);p.put("icon_treatment",0);LauncherConfig c=new LauncherConfig(p,false);ok(c.visualStyle==2&&c.iconTreatment==0,"style settings");
  p.put("visual_style",999);p.put("icon_treatment",-4);c=new LauncherConfig(p,false);ok(c.visualStyle==2&&c.iconTreatment==0,"style bounds");
  ok(!Arrays.asList(LauncherConfig.APPEARANCE_KEYS).contains(DesktopLayout.KEY),"reset visual preferences preserves desktop");
  System.out.println("DESKTOP_REGRESSION_PASS checks="+checks);
 }
}
