package com.astra.launcher;
import java.util.*;
public final class FolderGestureRegression{
 static int n;static void ok(boolean x,String message){n++;if(!x)throw new AssertionError(message);}
 static String app(int k){return "com.test.app"+k+"/.Main";}
 public static void main(String[] args){
  FolderLayout f=new FolderLayout();FolderLayout.Folder a=f.create("شغل, شخصي",Arrays.asList(app(1),app(2),app(1),"bad",FolderLayout.PREFIX+"4"));ok(a!=null&&a.members().size()==2,"deduplicate apps and filter malformed/nested folders");
  DesktopLayout desktop=new DesktopLayout();ok(desktop.add(a.id,7,0)==7,"place a folder in a desktop slot");ok(desktop.move(7,23)&&desktop.get(23).equals(a.id),"folder uses existing desktop drag");
  FolderLayout reload=new FolderLayout(f.encode());ok(reload.get(a.id).name.equals(a.name)&&reload.get(a.id).members().equals(a.members()),"persist Unicode and comma name and member list");
  ok(reload.rename(a.id,"شركة\nالإنتاج")&&reload.get(a.id).name.equals("شركة الإنتاج"),"valid local name");
  ArrayList<String> many=new ArrayList<>();for(int i=0;i<105;i++)many.add(app(i));reload.get(a.id).setMembers(many);ok(reload.get(a.id).members().size()==FolderLayout.MAX_MEMBERS,"member capacity");
  String encoded=reload.encode();ok(new FolderLayout(encoded+"invalid,!!!\n").encode().equals(encoded),"malformed persistence ignored");
  ok(reload.remove(a.id)&&desktop.get(23).equals(a.id),"folder registry only, desktop deletion separate");
  FolderLayout full=new FolderLayout();for(int i=0;i<FolderLayout.MAX_FOLDERS;i++)ok(full.create("Group "+i,Arrays.asList(app(i)))!=null,"folder capacity");ok(full.create("extra",null)==null,"no more than limit");
  ok(!Arrays.asList(LauncherConfig.APPEARANCE_KEYS).contains(FolderLayout.KEY),"appearance reset preserves folders");
  ok(GesturePolicy.classify(-120,5,2,130,true,false,false,false,false,false)==GesturePolicy.NEXT,"LTR page next");
  ok(GesturePolicy.classify(120,5,2,130,true,false,false,false,false,false)==GesturePolicy.PREV,"LTR page prev");
  ok(GesturePolicy.classify(120,5,2,130,true,false,false,false,false,true)==GesturePolicy.NEXT,"RTL page next");
  ok(GesturePolicy.classify(0,-100,2,100,false,true,false,false,false,false)==GesturePolicy.DRAWER,"dock upward swipe");
  ok(GesturePolicy.classify(0,100,2,100,false,true,false,false,true,false)==GesturePolicy.HOME,"drawer downward swipe");
  ok(GesturePolicy.classify(-120,100,2,100,true,false,false,false,false,false)==GesturePolicy.NONE,"diagonal scroll not intercepted");
  ok(GesturePolicy.classify(-120,0,2,600,true,false,false,false,false,false)==GesturePolicy.NONE,"long press/drag wins");
  ok(GesturePolicy.classify(-120,0,2,80,true,false,true,false,false,false)==GesturePolicy.NONE,"native widget retains touch");
  ok(GesturePolicy.classify(-120,0,2,80,true,false,false,true,false,false)==GesturePolicy.NONE,"editing drag not stolen");
  ok(GesturePolicy.classify(0,-120,2,80,true,false,false,false,false,false)==GesturePolicy.NONE,"workspace vertical scrolling stays native");
  for(int d=1;d<=4;d++)for(int x=0;x<100;x++){int gesture=GesturePolicy.classify(-x*d,0,d,100,true,false,false,false,false,false);ok(gesture==(x>=42?GesturePolicy.NEXT:GesturePolicy.NONE),"density-stable swipe threshold");}
  System.out.println("FOLDER_GESTURE_REGRESSION_PASS checks="+n);
 }
}
