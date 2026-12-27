package com.astra.launcher;
import java.util.Map;
/** Plain-Java preference model. Existing 0.1 keys remain valid and no user data is migrated away. */
public final class LauncherConfig {
    public static final int[] ACCENTS={0xff9bd7ff,0xffc3adff,0xff9edfc4,0xffffc99e,0xfff2c95e,0xfff5a6c8};
    public static final int[][] THEMES={
        {0xff121b32,0xff213451,0xff11192c,0xff101827},
        {0xff102823,0xff215343,0xff132c35,0xff091a23},
        {0xff29213c,0xff40244c,0xff241e37,0xff171421},
        {0xff101114,0xff26282c,0xff191b20,0xff101114},
        {0xff352719,0xff503b25,0xff2b2219,0xff191714}
    };
    public final int theme,accentIndex,accent,columns,rows,shape,iconSize,gap,labelSize,opacity,dockLimit,dockSize,clockFormat,sort,visualStyle,iconTreatment,wallpaper,wallpaperFit,wallpaperDim,dashboardClock,dashboardColor;
    public final boolean arabic,labels,frames,outline,dockEnabled,dockLabels,showClock,showDate,showBattery,showSeconds,showSearch,clearSearch,showAppCount,compactHeader;
    public LauncherConfig(Map<String,?> p,boolean arabicDevice){
        theme=num(p,"theme",0,0,THEMES.length-1);
        accentIndex=num(p,"accent",0,0,ACCENTS.length-1);accent=ACCENTS[accentIndex];
        columns=num(p,"columns",4,3,6);rows=num(p,"rows",5,3,8);
        shape=num(p,"shape",0,0,2);iconSize=num(p,"icon_size",52,40,68);
        gap=num(p,"grid_gap",6,2,16);labelSize=num(p,"label_size",11,9,14);
        opacity=num(p,"glass_opacity",35,10,85);dockLimit=num(p,"dock_limit",5,3,6);dockSize=num(p,"dock_size",44,36,56);
        clockFormat=num(p,"clock_format",0,0,2);sort=num(p,"sort",0,0,2);
        visualStyle=num(p,"visual_style",0,0,2);iconTreatment=num(p,"icon_treatment",1,0,2);
        wallpaper=num(p,"wallpaper_mode",0,0,5);wallpaperFit=num(p,"wallpaper_fit",0,0,1);wallpaperDim=num(p,"wallpaper_dim",28,0,75);dashboardClock=num(p,"dashboard_clock_style",0,0,2);dashboardColor=num(p,"dashboard_clock_color",0,0,5);
        arabic=bool(p,"arabic",arabicDevice);labels=bool(p,"labels",true);frames=bool(p,"frames",true);outline=bool(p,"outline",true);
        dockEnabled=bool(p,"dock_enabled",true);dockLabels=bool(p,"dock_labels",true);
        showClock=bool(p,"show_clock",true);showDate=bool(p,"show_date",true);showBattery=bool(p,"show_battery",true);showSeconds=bool(p,"show_seconds",false);
        showSearch=bool(p,"show_search",true);clearSearch=bool(p,"clear_search",false);showAppCount=bool(p,"show_count",true);compactHeader=bool(p,"compact_header",false);
    }
    private static int num(Map<String,?> m,String key,int def,int min,int max){Object v=m.get(key);int n=v instanceof Number?((Number)v).intValue():def;return Math.max(min,Math.min(max,n));}
    private static boolean bool(Map<String,?> m,String key,boolean def){Object v=m.get(key);return v instanceof Boolean?(Boolean)v:def;}
    public int[] colors(){return THEMES[theme].clone();}
    public static int alpha(int c,int pc){return (Math.max(0,Math.min(255,Math.round(pc*255/100f)))<<24)|(c&0xffffff);}
    /** Limit the actual icon to its cell so 6-column grids do not overlap on narrow screens. */
    public static int fitIcon(int desired,int cellWidth){return Math.max(30,Math.min(desired,Math.max(30,cellWidth-10)));}
    /** A row target never clips its icon or label; smaller screens simply scroll. */
    public static int rowHeight(int available,int rows,int gap,int icon,boolean labels,int label){
        int natural=icon+8+(labels?label+10:0);
        if(available<=0)return natural;
        return Math.max(natural,(available-gap*(rows-1))/rows);
    }
    public static final String[] APPEARANCE_KEYS={"theme","accent","columns","rows","shape","icon_size","grid_gap","label_size","glass_opacity","dock_limit","dock_size","clock_format","sort","arabic","labels","frames","outline","dock_enabled","dock_labels","show_clock","show_date","show_battery","show_seconds","show_search","clear_search","show_count","compact_header","visual_style","icon_treatment","wallpaper_mode","wallpaper_fit","wallpaper_dim","dashboard_clock_style","dashboard_clock_color"};
}
