package com.astra.launcher;
public final class GesturePolicy {
 public static final int NONE=0,NEXT=1,PREV=2,DRAWER=3,HOME=4;
 public static int classify(float dx,float dy,float density,long ms,boolean inWorkspace,boolean inHandle,boolean inWidget,boolean editing,boolean drawer,boolean rtl){
  if(density<=0||ms>360||editing||inWidget)return NONE;
  float x=dx/density,y=dy/density,ax=Math.abs(x),ay=Math.abs(y);
  if(!drawer&&inWorkspace&&ax>=42&&ax>ay*1.6f){boolean next=rtl?x>0:x<0;return next?NEXT:PREV;}
  if(inHandle&&ay>=34&&ay>ax*1.45f){if(!drawer&&y<0)return DRAWER;if(drawer&&y>0)return HOME;}
  return NONE;
 }
}
