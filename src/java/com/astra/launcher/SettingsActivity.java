package com.astra.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class SettingsActivity extends Activity {
    private static final int INK=0xfff0f5ff,MUTE=0xffa1b2cc;
    private SharedPreferences prefs;
    private LauncherConfig c;
    private LinearLayout root,body,previewCard;
    private ScrollView scroll;
    private Preview preview;
    private TextView previewCaption, status;
    private int category;
    private final String[] EN={"Style","App grid","Dock","Dashboard","Behavior","System"};
    private final String[] AR={"المظهر","التطبيقات","المفضلة","لوحة البداية","السلوك","النظام"};
    private final String[] SYMBOL={"01","02","03","04","05","06"};
    @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("astra_local_preferences",MODE_PRIVATE);category=state==null?0:state.getInt("category",0);read();screen();}
    @Override protected void onSaveInstanceState(Bundle s){s.putInt("category",category);super.onSaveInstanceState(s);}
    @Override protected void onResume(){super.onResume();if(status!=null)status.setText(homeActive()?tr("Astra is your active Home app","Astra واجهتك الرئيسية الحالية"):tr("Astra is in preview mode","Astra تعمل بوضع المعاينة"));}
    private void read(){c=new LauncherConfig(prefs.getAll(),"ar".equals(Locale.getDefault().getLanguage()));}
    private String tr(String en,String ar){return c.arabic?ar:en;}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void pad(View v,int a,int b,int d,int e){v.setPadding(dp(a),dp(b),dp(d),dp(e));}
    private TextView txt(String s,float size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;}
    private GradientDrawable bg(float radius,int color){GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(radius));g.setColor(color);if(c.outline)g.setStroke(dp(1),0x24ffffff);return g;}
    private Drawable gradient(){return new AstraBackdrop(c);}
    private int panel(){return LauncherConfig.alpha(c.visualStyle==1?c.colors()[1]:0xff4f5969,Math.max(12,(c.opacity+1)/2));}
    private TextView smallButton(String text,Runnable cb){TextView t=txt(text,12,c.accent,true);t.setGravity(Gravity.CENTER);pad(t,11,9,11,9);t.setMinHeight(dp(42));t.setBackground(bg(14,0x244f6d92));t.setOnClickListener(v->cb.run());t.setFocusable(true);return t;}
    private void screen(){
        root=col();root.setLayoutDirection(c.arabic?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);root.setBackground(gradient());pad(root,16,8,16,8);setContentView(root);
        getWindow().setStatusBarColor(0xff090b10);getWindow().setNavigationBarColor(0xff090b10);getWindow().getDecorView().setSystemUiVisibility(0);
        LinearLayout head=row();LinearLayout name=col();
        name.addView(txt("A S T R A   S T U D I O  /  0.6.1",10,c.accent,true),lp(-1,-2));
        TextView title=txt(tr("Personalization","التخصيص"),24,INK,false);title.setTypeface(Typeface.create("sans-serif-medium",0));pad(title,0,6,0,0);name.addView(title,lp(-1,-2));
        head.addView(name,new LinearLayout.LayoutParams(0,-2,1));head.addView(smallButton(tr("Done","تم"),()->finish()),lp(-2,44));root.addView(head,lp(-1,62));
        HorizontalScrollView tabs=new HorizontalScrollView(this);tabs.setHorizontalScrollBarEnabled(false);tabs.setFillViewport(false);
        LinearLayout tabRow=row();pad(tabRow,0,5,0,9);
        for(int i=0;i<EN.length;i++){final int index=i;TextView t=txt((c.arabic?AR[i]:EN[i]),13,i==category?c.colors()[0]:MUTE,true);t.setGravity(Gravity.CENTER);pad(t,14,11,14,11);t.setBackground(bg(17,i==category?c.accent:0x18ffffff));t.setContentDescription((c.arabic?AR[i]:EN[i])+(i==category?tr(" selected"," محدد"):""));t.setOnClickListener(v->{category=index;screen();});LinearLayout.LayoutParams r=lp(-2,42);r.setMarginEnd(dp(6));tabRow.addView(t,r);}
        tabs.addView(tabRow,new HorizontalScrollView.LayoutParams(-2,-2));root.addView(tabs,lp(-1,-2));
        tabs.post(()->{View selected=tabRow.getChildAt(category);if(selected!=null)tabs.smoothScrollTo(Math.max(0,selected.getLeft()-dp(8)),0);});
        scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);body=col();pad(body,0,0,0,16);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        status=null;preview=null;previewCard=null;previewCaption=null;
        if(category<=3)addPreview();
        switch(category){case 0:stylePage();break;case 1:gridPage();break;case 2:dockPage();break;case 3:dashboardPage();break;case 4:behaviorPage();break;default:systemPage();}
    }
    private void addPreview(){
        previewCard=col();previewCard.setBackground(bg(24,panel()));pad(previewCard,12,11,12,11);
        LinearLayout top=row();TextView p=txt(tr("YOUR HOME","معاينة مكتبك"),10,c.accent,true);top.addView(p,new LinearLayout.LayoutParams(0,-2,1));
        previewCaption=txt("",10,MUTE,false);top.addView(previewCaption,lp(-2,-2));previewCard.addView(top,lp(-1,23));
        preview=new Preview(this);previewCard.addView(preview,lp(-1,177));
        body.addView(previewCard,lp(-1,-2));updatePreview();
    }
    private void updatePreview(){
        if(previewCaption!=null)previewCaption.setText(c.columns+" × "+c.rows+" · "+c.iconSize+"dp");
        if(preview!=null)preview.invalidate();
        if(previewCard!=null)previewCard.setBackground(bg(24,panel()));
    }
    private void changed(String key,int val){prefs.edit().putInt(key,val).apply();read();root.setBackground(gradient());getWindow().setStatusBarColor(0xff090b10);getWindow().setNavigationBarColor(0xff090b10);updatePreview();}
    private void changed(String key,boolean val){prefs.edit().putBoolean(key,val).apply();read();updatePreview();}
    private void heading(String title,String sub){LinearLayout l=col();pad(l,2,22,2,9);l.addView(txt(title,19,INK,true),lp(-1,-2));if(!sub.isEmpty()){TextView t=txt(sub,12,MUTE,false);pad(t,0,5,0,1);l.addView(t,lp(-1,-2));}body.addView(l,lp(-1,-2));}
    private LinearLayout card(){LinearLayout l=col();l.setBackground(bg(20,panel()));pad(l,13,4,13,6);LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=dp(9);body.addView(l,p);return l;}
    private LinearLayout label(String title,String detail){LinearLayout text=col();TextView top=txt(title,14,INK,true);text.addView(top,lp(-1,-2));if(!detail.isEmpty()){TextView d=txt(detail,11,MUTE,false);d.setLineSpacing(dp(1),1.1f);pad(d,0,5,0,1);text.addView(d,lp(-1,-2));}return text;}
    private void divider(LinearLayout parent){View v=new View(this);v.setBackgroundColor(0x17ffffff);parent.addView(v,lp(-1,1));}
    private void toggle(LinearLayout box,String title,String detail,String key,boolean val){
        LinearLayout r=row();pad(r,0,12,0,12);r.addView(label(title,detail),new LinearLayout.LayoutParams(0,-2,1));
        Switch sw=new Switch(this);sw.setChecked(val);sw.setContentDescription(title);sw.setShowText(false);sw.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{c.accent,0xffa1b2cc}));sw.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{LauncherConfig.alpha(c.accent,38),0xff526079}));
        sw.setOnCheckedChangeListener((button,on)->changed(key,on));r.addView(sw,lp(-2,-2));box.addView(r,lp(-1,-2));divider(box);
    }
    private void select(LinearLayout box,String title,String detail,String key,int current,String[] choices){
        LinearLayout r=row();pad(r,0,12,0,12);r.addView(label(title,detail),new LinearLayout.LayoutParams(0,-2,1));
        TextView selected=txt(choices[Math.max(0,Math.min(choices.length-1,current))]+"  ›",12,c.accent,true);selected.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);selected.setMaxWidth(dp(128));r.addView(selected,lp(-2,-2));
        r.setContentDescription(title);r.setFocusable(true);r.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(choices,prefs.getInt(key,current),(dialog,index)->{changed(key,index);selected.setText(choices[index]+"  ›");dialog.dismiss();if("theme".equals(key)||"accent".equals(key)||"visual_style".equals(key))screen();}).setNegativeButton(tr("Cancel","إلغاء"),null).show());
        box.addView(r,lp(-1,-2));divider(box);
    }
    private void slider(LinearLayout box,String title,String detail,String key,int min,int max,int value,String units){
        LinearLayout h=row();pad(h,0,12,0,1);h.addView(label(title,detail),new LinearLayout.LayoutParams(0,-2,1));
        TextView num=txt(value+units,13,c.accent,true);h.addView(num,lp(-2,-2));box.addView(h,lp(-1,-2));
        SeekBar seek=new SeekBar(this);seek.setMax(max-min);seek.setProgress(Math.max(0,Math.min(max-min,value-min)));seek.setContentDescription(title);seek.setProgressTintList(ColorStateList.valueOf(c.accent));seek.setThumbTintList(ColorStateList.valueOf(c.accent));pad(seek,2,2,2,4);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int progress,boolean fromUser){if(fromUser){int n=progress+min;changed(key,n);num.setText(n+units);}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        box.addView(seek,lp(-1,42));divider(box);
    }
    private void action(LinearLayout box,String title,String detail,Runnable cb){LinearLayout r=row();pad(r,0,13,0,13);r.addView(label(title,detail),new LinearLayout.LayoutParams(0,-2,1));r.addView(txt("›",20,c.accent,true),lp(-2,-2));r.setFocusable(true);r.setOnClickListener(v->cb.run());box.addView(r,lp(-1,-2));divider(box);}
    private void themeGallery(){
        heading(tr("Studio collection","مجموعة Studio"),tr("Four coordinated looks · your layout stays untouched","أربع هويات متناسقة · ترتيب التطبيقات لا يتغير"));
        for(int i=0;i<StudioTheme.EN.length;i+=2){LinearLayout line=row();for(int j=i;j<Math.min(i+2,StudioTheme.EN.length);j++){
          final int id=j;LauncherConfig look=StudioTheme.preview(prefs.getAll(),c.arabic,id);
          LinearLayout item=col();pad(item,6,6,6,9);item.setBackground(bg(20,0x224f5969));
          FrameLayout canvas=new FrameLayout(this);canvas.setBackground(new PersonalBackdrop(this,look));canvas.setClipToOutline(true);
          TextView sample=txt("09:41",25,ClockFace.tint(look,look.dashboardColor),false);sample.setTypeface(Typeface.create("sans-serif-light",0));sample.setGravity(Gravity.CENTER);
          canvas.addView(sample,new FrameLayout.LayoutParams(-1,-1));item.addView(canvas,lp(-1,115));
          TextView title=txt((c.arabic?StudioTheme.AR:StudioTheme.EN)[id],14,INK,true);pad(title,6,9,0,3);item.addView(title,lp(-1,-2));
          item.addView(smallButton(tr("Apply look","تطبيق الهوية"),()->{SharedPreferences.Editor e=prefs.edit();for(Map.Entry<String,Integer> value:StudioTheme.values(id).entrySet())e.putInt(value.getKey(),value.getValue());e.apply();read();screen();}),lp(-1,43));
          LinearLayout.LayoutParams m=new LinearLayout.LayoutParams(0,-2,1);m.setMargins(dp(3),dp(5),dp(3),dp(5));line.addView(item,m);
        }body.addView(line,lp(-1,-2));}
    }
    private void stylePage(){
        themeGallery();
        heading(tr("Identity & color","الهوية والألوان"),tr("Choose the atmosphere for your home screen.","اختار طابع الواجهة الرئيسية."));
        LinearLayout b=card();
        select(b,tr("Visual identity","هوية الواجهة"),tr("Three distinct layouts, materials and artwork.","ثلاث هويات مختلفة بالمواد والرسم والطباعة."),"visual_style",c.visualStyle,new String[]{tr("Studio Noir","استوديو نوار"),tr("Orbit","مدار"),tr("Editorial","تحريري")});
        String[] wall={tr("Astra identity","هوية Astra"),tr("Midnight dunes","كثبان الليل"),tr("Jade silk","حرير أخضر"),tr("Blue orbit","مدار أزرق"),tr("Noir marble","رخام أسود")};if(PersonalBackdrop.file(this).isFile()){wall=Arrays.copyOf(wall,6);wall[5]=tr("My saved photo","صورتي المحفوظة");}
        select(b,tr("Wallpaper","خلفية سطح المكتب"),tr("Choose your photo from Home → Customize.","لاختيار صورة، من المكتب اضغط تخصيص."),"wallpaper_mode",Math.min(c.wallpaper,wall.length-1),wall);
        select(b,tr("Photo scaling","قياس الصورة"),"","wallpaper_fit",c.wallpaperFit,new String[]{tr("Crop to fill","ملء مع قص"),tr("Fit complete photo","احتواء كامل")});
        slider(b,tr("Wallpaper darkness","تعتيم الخلفية"),"","wallpaper_dim",0,75,c.wallpaperDim,"%");
        select(b,tr("Theme preset","قالب الألوان"),tr("Original dark gradients; no wallpaper access.","تدرجات داكنة أصلية دون الوصول لخلفية الهاتف."),"theme",c.theme,new String[]{tr("Midnight","منتصف الليل"),tr("Aurora","الشفق"),tr("Violet","بنفسجي"),tr("Graphite","غرافيت"),tr("Sand","رملي")});
        select(b,tr("Accent","لون التفاصيل"),tr("Highlights, buttons and indicators.","الأزرار والمؤشرات والعناصر البارزة."),"accent",c.accentIndex,new String[]{tr("Glacier","جليدي"),tr("Lavender","لافندر"),tr("Mint","نعناعي"),tr("Peach","خوخي"),tr("Gold","ذهبي"),tr("Rose","وردي")});
        slider(b,tr("Glass opacity","كثافة الزجاج"),tr("Translucent simulated glass, not system blur.","زجاج شفاف بمحاكاة لونية، وليس تمويهاً للنظام."),"glass_opacity",10,85,c.opacity,"%");
        toggle(b,tr("Panel outlines","حدود البطاقات"),tr("Thin edges on glass panels.","حواف رفيعة حول البطاقات."),"outline",c.outline);
        heading(tr("Icon system","نظام الأيقونات"),tr("Your original app logos, styled locally.","شعارات تطبيقاتك الأصلية ضمن نمط مخصص."));
        b=card();
        select(b,tr("Icon geometry","شكل الأيقونات"),"","shape",c.shape,new String[]{tr("Rounded","مربع مستدير"),tr("Circle","دائري"),tr("Squircle","مربع ناعم")});
        select(b,tr("Icon tone","معالجة ألوان الأيقونات"),tr("Original, softer color, or monochrome. Logos remain intact.","ألوان أصلية أو ناعمة أو أحادية، دون تغيير الشعارات."),"icon_treatment",c.iconTreatment,new String[]{tr("Original","أصلي"),tr("Soft color","ألوان ناعمة"),tr("Monochrome","أحادي اللون")});
        toggle(b,tr("Glass icon frames","إطارات الأيقونات الزجاجية"),tr("Turn off to show unframed app icons.","إلغاء الإطار لإظهار الأيقونات الأصلية."),"frames",c.frames);
        slider(b,tr("Icon size","حجم الأيقونة"),tr("Fits the available grid width.","يتكيف مع عرض الأعمدة المتاح."),"icon_size",40,68,c.iconSize," dp");
    }
    private void gridPage(){
        heading(tr("App layout","توزيع التطبيقات"),tr("Set the density and readability of your app grid.","تحكم بالكثافة ووضوح الشبكة."));
        LinearLayout b=card();
        slider(b,tr("Columns","الأعمدة"),"","columns",3,6,c.columns,"");
        slider(b,tr("Visible rows target","عدد الصفوف المستهدف"),tr("Icons never shrink below their safe size; scroll on smaller screens.","الأيقونات لا تُضغط بشكل مخل؛ الشاشة الصغيرة قابلة للتمرير."),"rows",3,8,c.rows,"");
        slider(b,tr("Grid spacing","المسافة بين الأيقونات"),"","grid_gap",2,16,c.gap," dp");
        toggle(b,tr("App labels","أسماء التطبيقات"),"","labels",c.labels);
        slider(b,tr("Label size","حجم اسم التطبيق"),"","label_size",9,14,c.labelSize," sp");
        select(b,tr("Sort apps","ترتيب التطبيقات"),"","sort",c.sort,new String[]{tr("A to Z","أبجدي"),tr("Z to A","عكسي"),tr("Favorites first","المفضلة أولاً")});
    }
    private void dockPage(){
        heading(tr("Favorites dock","شريط المفضلة"),tr("Keep the apps you use most within reach.","خلي تطبيقاتك المفضلة قدامك دائماً."));
        LinearLayout b=card();
        toggle(b,tr("Show dock","إظهار شريط المفضلة"),"","dock_enabled",c.dockEnabled);
        slider(b,tr("Slots","عدد الخانات"),tr("Reducing slots hides overflow without deleting pins.","تقليل العدد يخفي الزائد دون حذف التثبيت."),"dock_limit",3,6,c.dockLimit,"");
        slider(b,tr("Dock icon size","حجم أيقونات الشريط"),"","dock_size",36,56,c.dockSize," dp");
        toggle(b,tr("Dock labels","أسماء تطبيقات الشريط"),"","dock_labels",c.dockLabels);
        action(b,tr("Manage pinned apps","إدارة التطبيقات المثبتة"),tr("Add, reorder or remove locally.","إضافة وترتيب وإزالة بشكل محلي."),()->managePins());
    }
    private void dashboardPage(){
        heading(tr("Dashboard widgets","عناصر لوحة البداية"),tr("Only on-device information. No cloud or fake AI quotas.","المعلومات من الهاتف نفسه فقط، دون خدمات سحابية أو أرصدة وهمية."));
        LinearLayout b=card();
        toggle(b,tr("Show clock","إظهار الساعة"),"","show_clock",c.showClock);
        select(b,tr("Clock style","شكل الساعة"),"","dashboard_clock_style",c.dashboardClock,new String[]{tr("Digital","رقمية"),tr("Minimal","مينيمال"),tr("Analog","عقارب")});
        select(b,tr("Clock color","لون الساعة"),"","dashboard_clock_color",c.dashboardColor,new String[]{tr("Accent","لون الواجهة"),tr("White","أبيض"),tr("Champagne","ذهبي"),tr("Mint","نعناعي"),tr("Lavender","لافندر"),tr("Rose","وردي")});
        toggle(b,tr("Show date","إظهار التاريخ"),"","show_date",c.showDate);
        toggle(b,tr("Show battery","إظهار البطارية"),"","show_battery",c.showBattery);
        select(b,tr("Clock format","نظام الساعة"),"","clock_format",c.clockFormat,new String[]{tr("System","حسب الهاتف"),tr("12 hour","12 ساعة"),tr("24 hour","24 ساعة")});
        toggle(b,tr("Show seconds","إظهار الثواني"),"","show_seconds",c.showSeconds);
        toggle(b,tr("Compact dashboard","لوحة أصغر"),tr("Reclaim vertical app space.","مساحة عمودية أكبر للتطبيقات."),"compact_header",c.compactHeader);
    }
    private void behaviorPage(){
        heading(tr("Home behavior","سلوك الواجهة"),tr("Useful controls without background services or extra permissions.","خيارات مفيدة دون خدمات خلفية أو صلاحيات إضافية."));
        LinearLayout b=card();
        toggle(b,tr("Search bar","شريط البحث"),"","show_search",c.showSearch);
        toggle(b,tr("Clear search on launch","مسح البحث عند فتح تطبيق"),"","clear_search",c.clearSearch);
        toggle(b,tr("Show app count","إظهار عدد التطبيقات"),"","show_count",c.showAppCount);
        heading(tr("Interface language","لغة الواجهة"),tr("Arabic supports right-to-left layout.","العربية تدعم اتجاه الواجهة من اليمين لليسار."));
        b=card();action(b,tr("Language","اللغة"),c.arabic?"العربية":"English",()->new AlertDialog.Builder(this).setTitle(tr("Language","اللغة")).setSingleChoiceItems(new String[]{"English","العربية"},c.arabic?1:0,(d,i)->{changed("arabic",i==1);d.dismiss();screen();}).setNegativeButton(tr("Cancel","إلغاء"),null).show());
    }
    private void systemPage(){
        heading(tr("Launcher role","الواجهة الافتراضية"),tr("Your original launcher stays installed and available.","تبقى واجهة هاتفك الأصلية مثبتة ومتاحة."));
        LinearLayout b=card();
        status=txt(homeActive()?tr("Astra is your active Home app","Astra واجهتك الرئيسية الحالية"):tr("Astra is in preview mode","Astra تعمل بوضع المعاينة"),12,c.accent,true);pad(status,0,13,0,13);b.addView(status,lp(-1,-2));divider(b);
        action(b,tr("Choose default Home app","اختيار الواجهة الرئيسية"),tr("Android asks for your choice; change back anytime.","أندرويد يطلب اختيارك، ويمكن العودة بأي وقت."),()->chooseHome());
        heading(tr("Privacy & maintenance","الخصوصية والصيانة"),tr("Every preference is saved immediately on this phone.","كل تعديل يُحفظ فوراً على الهاتف."));
        b=card();
        action(b,tr("Privacy information","معلومات الخصوصية"),tr("No network, no root. Android asks for widget binding.","دون إنترنت أو روت؛ ربط الويدجت بإذن أندرويد."),()->new AlertDialog.Builder(this).setTitle(tr("Local only","محلي فقط")).setMessage(tr("Astra never sends installed app lists or settings anywhere. It uses Android's regular app discovery, system photo picker and Home chooser. Native widgets use the Android widget host declaration and OS-mediated binding consent. AI limits, lock screen and notification shade replacement are not connected. Version 0.5.0 is independent of Smooth.","لا ترسل Astra قائمة التطبيقات أو الإعدادات لأي جهة. تستخدم طريقة أندرويد العادية لاكتشاف التطبيقات ومنتقي الصور واختيار الواجهة. ربط الويدجت الحقيقية يحتاج موافقة أندرويد. أرصدة AI واستبدال شاشة القفل وشريط الإشعارات غير متصلة. الإصدار 0.5.0 مستقل عن Smooth.")).setPositiveButton(tr("OK","حسناً"),null).show());
        action(b,tr("Reset appearance & behavior","إعادة ضبط المظهر والسلوك"),tr("Favorites, widgets and desktop shortcuts are preserved.","المفضلة والويدجت واختصارات سطح المكتب محفوظة."),()->new AlertDialog.Builder(this).setTitle(tr("Restore defaults?","استعادة الإعدادات الافتراضية؟")).setMessage(tr("Only Astra interface settings are reset. Dock pins, folders, widgets and desktop shortcuts stay.","ستعود إعدادات واجهة Astra فقط للوضع الافتراضي. تبقى المفضلة والمجلدات والويدجت والاختصارات كما هي.")).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Reset","استعادة"),(d,n)->{SharedPreferences.Editor e=prefs.edit();for(String k:LauncherConfig.APPEARANCE_KEYS)e.remove(k);e.apply();read();screen();}).show());
        action(b,tr("Export layout","تصدير ترتيب المكتب"),tr("Private file: appearance, shortcuts, folders and pins. No widgets or photos.","ملف محلي: المظهر والاختصارات والمجلدات والمفضلة؛ بدون ويدجت أو صور."),()->backupPicker(true));
        action(b,tr("Import layout","استيراد ترتيب المكتب"),tr("Choose a previously exported Astra Studio file.","اختر ملف نسخة احتياطية من Astra Studio."),()->backupPicker(false));
        action(b,tr("About Astra","حول Astra"),"v0.6.1 preview · API 26+",()->new AlertDialog.Builder(this).setTitle("Astra Studio 0.6.1 preview").setMessage(tr("Created by Asem Alaouf | عاصم العوف\n\nIndependent Android launcher prototype. No ads, no paid services, no background network. Return to your original Home app in Android Settings → Default apps → Home app.","تطوير عاصم العوف | Asem Alaouf\n\nواجهة أندرويد مستقلة تجريبية. دون إعلانات أو خدمات مدفوعة أو اتصال خلفي. للعودة إلى الواجهة الأصلية: إعدادات أندرويد ← التطبيقات الافتراضية ← التطبيق الرئيسي.")).setPositiveButton(tr("OK","حسناً"),null).show());
    }
    private void backupPicker(boolean export){
        Intent intent=new Intent(export?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("application/json");
        if(export)intent.putExtra(Intent.EXTRA_TITLE,"astra-studio-layout.json");
        try{startActivityForResult(intent,export?61:62);}catch(Exception ex){Toast.makeText(this,tr("File picker unavailable","منتقي الملفات غير متاح"),Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if((request!=61&&request!=62)||result!=RESULT_OK||data==null||data.getData()==null)return;
        try{
          if(request==61){
            org.json.JSONObject payload=new org.json.JSONObject();payload.put("format","astra-studio-layout-1");org.json.JSONObject appearance=new org.json.JSONObject();
            Map<String,?> all=prefs.getAll();for(String key:LauncherConfig.APPEARANCE_KEYS){Object value=all.get(key);if(value instanceof Number||value instanceof Boolean)appearance.put(key,value);}
            payload.put("appearance",appearance);payload.put("desktop",prefs.getString(DesktopLayout.KEY,""));payload.put("folders",prefs.getString(FolderLayout.KEY,""));payload.put("pins",prefs.getString("pins",""));
            try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new java.io.IOException();out.write(payload.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
            Toast.makeText(this,tr("Layout exported","تم تصدير الترتيب"),Toast.LENGTH_SHORT).show();
          }else{
            if(new WidgetLayout(prefs.getString(WidgetLayout.KEY,"")).count()>0)throw new IllegalStateException(tr("Remove your current desktop widgets before importing a layout.","أزل ويدجت سطح المكتب الحالي قبل استيراد الترتيب."));
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){if(in==null)throw new java.io.IOException();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(bytes.size()+n>1048576)throw new java.io.IOException("File too large");bytes.write(buf,0,n);}}
            org.json.JSONObject payload=new org.json.JSONObject(bytes.toString("UTF-8"));if(!"astra-studio-layout-1".equals(payload.optString("format")))throw new java.io.IOException("Unsupported format");
            org.json.JSONObject appearance=payload.getJSONObject("appearance");Map<String,Object> accepted=new HashMap<>();
            for(String key:LauncherConfig.APPEARANCE_KEYS){Object v=appearance.opt(key);boolean flag=Arrays.asList("arabic","labels","frames","outline","dock_enabled","dock_labels","show_clock","show_date","show_battery","show_seconds","show_search","clear_search","show_count","compact_header").contains(key);if(flag?v instanceof Boolean:v instanceof Integer)accepted.put(key,v);}
            String desk=new DesktopLayout(payload.getString("desktop")).encode(),fold=new FolderLayout(payload.getString("folders")).encode(),raw=payload.getString("pins");ArrayList<String> validPins=new ArrayList<>();
            for(String id:raw.split("\\|"))if(ComponentName.unflattenFromString(id)!=null&&id.length()<800&&!validPins.contains(id)&&validPins.size()<6)validPins.add(id);
            new AlertDialog.Builder(this).setTitle(tr("Replace Studio layout?","استبدال ترتيب Studio؟")).setMessage(tr("This replaces only the current Studio's appearance, icons, folders and favorites. Widgets and photos are not imported; original Astra Launcher is untouched.","يُستبدل فقط مظهر Studio وترتيب الأيقونات والمجلدات والمفضلة. لا يتم استيراد الويدجت أو الصور؛ Astra Launcher الأصلية لا تتغير.")).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Import","استيراد"),(d,n)->{
             SharedPreferences.Editor e=prefs.edit();for(String key:LauncherConfig.APPEARANCE_KEYS){Object v=accepted.get(key);if(v instanceof Boolean)e.putBoolean(key,(Boolean)v);else if(v instanceof Integer)e.putInt(key,(Integer)v);}
             if(Integer.valueOf(5).equals(accepted.get("wallpaper_mode"))&&!PersonalBackdrop.file(this).isFile())e.putInt("wallpaper_mode",0);
             e.putString(DesktopLayout.KEY,desk).putString(FolderLayout.KEY,fold).putString("pins",android.text.TextUtils.join("|",validPins)).putBoolean("dock_initialized",true).apply();read();screen();
            }).show();
          }
        }catch(Exception ex){Toast.makeText(this,tr("Could not process layout file. Check format and remove existing widgets if importing.","تعذر معالجة الملف. تحقق من الصيغة وأزل الويدجت الحالي إذا كنت تستورد."),Toast.LENGTH_LONG).show();}
    }
    private boolean homeActive(){if(Build.VERSION.SDK_INT>=29){RoleManager rm=getSystemService(RoleManager.class);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME))return rm.isRoleHeld(RoleManager.ROLE_HOME);}ResolveInfo r=getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);return r!=null&&r.activityInfo!=null&&getPackageName().equals(r.activityInfo.packageName);}
    private void chooseHome(){if(Build.VERSION.SDK_INT>=29){RoleManager rm=getSystemService(RoleManager.class);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME)&&!rm.isRoleHeld(RoleManager.ROLE_HOME)){try{startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),7);return;}catch(Exception ignored){}}}try{startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));}catch(Exception ex){Toast.makeText(this,tr("Open Android default app settings.","افتح إعدادات التطبيقات الافتراضية في أندرويد."),Toast.LENGTH_SHORT).show();}}
    private ArrayList<String> pins(){ArrayList<String> p=new ArrayList<>();for(String s:prefs.getString("pins","").split("\\|"))if(!s.isEmpty()&&!p.contains(s))p.add(s);return p;}
    private void savePins(ArrayList<String> p){prefs.edit().putBoolean("dock_initialized",true).putString("pins",android.text.TextUtils.join("|",p)).apply();}
    private String appLabel(String id){try{ComponentName n=ComponentName.unflattenFromString(id);if(n!=null)return getPackageManager().getActivityInfo(n,0).loadLabel(getPackageManager()).toString();}catch(Exception ignored){}return id;}
    private AlertDialog manager;
    private void managePins(){
        if(manager!=null)manager.dismiss();ArrayList<String> p=pins();
        ScrollView sc=new ScrollView(this);LinearLayout list=col();pad(list,14,5,14,8);sc.addView(list,new ScrollView.LayoutParams(-1,-2));
        TextView cap=txt(p.size()+" / "+c.dockLimit+"  •  "+tr("Pins beyond the limit remain saved.","العناصر الزائدة تبقى محفوظة."),12,MUTE,false);pad(cap,0,8,0,8);list.addView(cap,lp(-1,-2));
        for(int i=0;i<p.size();i++){final int pos=i;LinearLayout r=row();pad(r,0,6,0,6);r.addView(label(appLabel(p.get(i)),i>=c.dockLimit?tr("Hidden until more slots","مخفي إلى أن تزيد الخانات"):""),new LinearLayout.LayoutParams(0,-2,1));
            TextView up=smallButton("↑",()->{if(pos>0){Collections.swap(p,pos,pos-1);savePins(p);managePins();}});up.setContentDescription(tr("Move earlier","تحريك للأعلى"));r.addView(up,lp(40,42));
            TextView down=smallButton("↓",()->{if(pos+1<p.size()){Collections.swap(p,pos,pos+1);savePins(p);managePins();}});down.setContentDescription(tr("Move later","تحريك للأسفل"));r.addView(down,lp(40,42));
            TextView rem=smallButton("×",()->{p.remove(pos);savePins(p);managePins();});rem.setContentDescription(tr("Remove favorite","إزالة المفضلة"));r.addView(rem,lp(40,42));list.addView(r,lp(-1,-2));divider(list);
        }
        if(p.size()<c.dockLimit)list.addView(smallButton(tr("+ Add app","+ إضافة تطبيق"),()->pickPin(p)),lp(-1,48));
        manager=new AlertDialog.Builder(this).setTitle(tr("Pinned apps","التطبيقات المثبتة")).setView(sc).setPositiveButton(tr("Done","تم"),null).create();manager.show();
    }
    private void pickPin(ArrayList<String> p){
        ArrayList<String> ids=new ArrayList<>(),names=new ArrayList<>();HashSet<String> seen=new HashSet<>();
        List<ResolveInfo> rs=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        Collections.sort(rs,(a,b)->a.loadLabel(getPackageManager()).toString().compareToIgnoreCase(b.loadLabel(getPackageManager()).toString()));
        for(ResolveInfo r:rs){if(r.activityInfo==null||getPackageName().equals(r.activityInfo.packageName))continue;String id=new ComponentName(r.activityInfo.packageName,r.activityInfo.name).flattenToString();if(p.contains(id)||!seen.add(id))continue;ids.add(id);names.add(r.loadLabel(getPackageManager()).toString());}
        if(ids.isEmpty()){Toast.makeText(this,tr("No more apps","لا توجد تطبيقات إضافية"),Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setTitle(tr("Choose app","اختر تطبيقاً")).setItems(names.toArray(new String[0]),(d,n)->{p.add(ids.get(n));savePins(p);managePins();}).setNegativeButton(tr("Cancel","إلغاء"),null).show();
    }
    /** Style preview is deliberately illustrative; no invented usage data. */
    private class Preview extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);Preview(Context a){super(a);setContentDescription(tr("Live sample layout","معاينة نموذجية للمظهر"));}
        private void fill(Canvas g,int color,float l,float t,float r,float b,float rad){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);g.drawRoundRect(l,t,r,b,rad,rad,p);}
        private void text(Canvas g,String s,int color,float size,float x,float y,boolean center){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextSize(size);p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);g.drawText(s,x,y,p);}
        private void tile(Canvas g,float x,float y,float size,int index,boolean label){float rad=c.shape==1?size/2:c.shape==2?size*.39f:size*.28f;int[] colors={c.accent,0xffb2c8e9,0xffb8ddc5,0xffebbd92,0xffc4b0ea,0xffeca9b9};
            if(c.frames){fill(g,LauncherConfig.alpha(colors[index%colors.length],c.opacity+10),x,y,x+size,y+size,rad);}
            float inset=c.frames?size*.16f:0;float r=(size-inset*2)*.31f;int tone=colors[index%colors.length];if(c.iconTreatment!=0){float[] hsv=new float[3];Color.colorToHSV(tone,hsv);hsv[1]*=c.iconTreatment==1?.68f:0f;tone=Color.HSVToColor(hsv);}fill(g,tone,x+inset,y+inset,x+size-inset,y+size-inset,r);
            p.setColor(c.colors()[0]);p.setTextSize(size*.36f);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-medium",0));p.setStyle(Paint.Style.FILL);g.drawText(new String[]{"A","B","C","D","E","F"}[index%6],x+size/2,y+size*.63f,p);
            if(label)text(g,tr("App","تطبيق"),INK,Math.min(dp(10),size*.19f),x+size/2,y+size+dp(10),true);
        }
        @Override protected void onDraw(Canvas g){super.onDraw(g);float W=getWidth(),H=getHeight(),pad=dp(9);if(W<=0||H<=0)return;
            PersonalBackdrop backdrop=new PersonalBackdrop(SettingsActivity.this,c);backdrop.setBounds(0,0,(int)W,(int)H);g.save();Path clip=new Path();clip.addRoundRect(0,0,W,H,dp(18),dp(18),Path.Direction.CW);g.clipPath(clip);backdrop.draw(g);g.restore();p.setShader(null);
            float y=pad;
            if(c.showClock||c.showDate||c.showBattery){float hh=c.compactHeader?dp(32):dp(45);fill(g,LauncherConfig.alpha(0xff9ba9c0,c.opacity),pad,y,W-pad,y+hh,dp(11));
                if(c.showClock){boolean use24=c.clockFormat==2||(c.clockFormat==0&&android.text.format.DateFormat.is24HourFormat(SettingsActivity.this));String fmt=use24?(c.showSeconds?"HH:mm:ss":"HH:mm"):(c.showSeconds?"h:mm:ss a":"h:mm a");text(g,new SimpleDateFormat(fmt,Locale.getDefault()).format(new Date()),INK,dp(c.compactHeader?14:17),pad+dp(8),y+dp(18),false);}
                if(c.showDate)text(g,new SimpleDateFormat("EEE d MMM",Locale.getDefault()).format(new Date()),MUTE,dp(9),pad+dp(8),y+hh-dp(6),false);
                if(c.showBattery){Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int lev=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b==null?100:b.getIntExtra(BatteryManager.EXTRA_SCALE,100);String label=lev<0||scale<=0?"—":Math.round(100f*lev/scale)+"%";text(g,label,c.accent,dp(13),W-pad-dp(27),y+hh/2+dp(4),true);}
                y+=hh+dp(5);
            }
            if(c.showSearch){fill(g,LauncherConfig.alpha(0xffa9b4c8,18),pad,y,W-pad,y+dp(20),dp(8));text(g,tr("Search","بحث"),MUTE,dp(10),pad+dp(8),y+dp(14),false);y+=dp(25);}
            float dockH=c.dockEnabled?dp(36):0;
            float cell=(W-2*pad)/c.columns;
            float room=Math.max(dp(25),H-y-dockH-pad-(c.labels?dp(12):0));
            float size=Math.min(cell-dp(6),Math.min(dp(c.iconSize*.55f),room));
            for(int i=0;i<c.columns;i++)tile(g,pad+i*cell+(cell-size)/2,y,size,i,c.labels);
            if(c.dockEnabled){float top=H-pad-dockH;fill(g,LauncherConfig.alpha(0xff859bbd,c.opacity),pad,top,W-pad,H-pad,dp(12));float dw=(W-2*pad)/c.dockLimit,ds=Math.min(dw-dp(8),Math.min(dp(c.dockSize*.49f),dp(26)));for(int i=0;i<c.dockLimit;i++)tile(g,pad+i*dw+(dw-ds)/2,top+dp(3),ds,i,c.dockLabels);}
        }
    }
}
