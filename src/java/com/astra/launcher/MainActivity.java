package com.astra.launcher;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.appwidget.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.*;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int WHITE=0xfff3f4f8,MUTE=0xffa6acbc;
    private LauncherConfig cfg;private int accent,columns,shape,cellHeight,page=0,targetSlot=-1;
    private boolean arabic,dockInitialized,drawer,editing,receiving;
    private String query="";
    private final ArrayList<Entry> apps=new ArrayList<>(),visible=new ArrayList<>();
    private final ArrayList<String> pins=new ArrayList<>();
    private final HashMap<String,Drawable.ConstantState> icons=new HashMap<>();
    private SharedPreferences prefs;private DesktopLayout desktop;private WidgetLayout widgets;private FolderLayout folders;
    private View rootView,workspaceView,drawerHandle;private int renderedPage=-1,rememberedScroll=0,rememberedDrawer=0;private String renderedQuery="";private final ArrayList<View> widgetSurfaces=new ArrayList<>();
    private float touchX,touchY;private long touchAt;private boolean touchWorkspace,touchHandle,touchWidget,touchBlocked;private int activeGesture;
    private AppWidgetHost widgetHost;private AppWidgetManager widgetManager;private int pendingWidget=-1,pendingAnchor=-1;
    private static final int WIDGET_HOST=11701,REQ_PICK=401,REQ_BIND=402,REQ_CONFIG=403,REQ_RECONFIG=404,REQ_PHOTO=405;
    private GridView grid;private GridAdapter adapter;private EditText search;
    private LinearLayout dock;private TextView clock,date,count,batteryNumber,homeStatus,empty;private Arc batteryArc;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){@Override public void run(){refreshHeader();handler.postDelayed(this,cfg!=null&&cfg.showSeconds?1000:15000);}};
    private final BroadcastReceiver watcher=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){icons.clear();loadApps();render();}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("astra_local_preferences",MODE_PRIVATE);readPrefs();initPins();loadApps();
        desktop=new DesktopLayout(prefs.getString(DesktopLayout.KEY,""));widgets=new WidgetLayout(prefs.getString(WidgetLayout.KEY,""));folders=new FolderLayout(prefs.getString(FolderLayout.KEY,""));widgetManager=AppWidgetManager.getInstance(this);widgetHost=new AppWidgetHost(this,WIDGET_HOST);pendingWidget=prefs.getInt("pending_widget",-1);pendingAnchor=prefs.getInt("pending_anchor",-1);normalizeWidgets();
        if(state!=null){page=state.getInt("page",0);drawer=state.getBoolean("drawer");editing=state.getBoolean("editing");query=state.getString("query","");targetSlot=state.getInt("target",-1);}
        render();
        IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_PACKAGE_ADDED);f.addAction(Intent.ACTION_PACKAGE_REMOVED);f.addAction(Intent.ACTION_PACKAGE_CHANGED);f.addDataScheme("package");
        if(Build.VERSION.SDK_INT>=33)registerReceiver(watcher,f,Context.RECEIVER_EXPORTED);else registerReceiver(watcher,f);receiving=true;
    }
    @Override public void onResume(){super.onResume();if(prefs==null)return;readPrefs();initPins();loadApps();desktop=new DesktopLayout(prefs.getString(DesktopLayout.KEY,""));widgets=new WidgetLayout(prefs.getString(WidgetLayout.KEY,""));folders=new FolderLayout(prefs.getString(FolderLayout.KEY,""));normalizeWidgets();render();handler.removeCallbacks(tick);handler.post(tick);}
    @Override public void onStart(){super.onStart();if(widgetHost!=null)try{widgetHost.startListening();}catch(RuntimeException ignored){}}
    @Override public void onStop(){if(widgetHost!=null)try{widgetHost.stopListening();}catch(RuntimeException ignored){}super.onStop();}
    @Override public void onPause(){handler.removeCallbacks(tick);super.onPause();}
    @Override public void onDestroy(){handler.removeCallbacks(tick);if(receiving)unregisterReceiver(watcher);super.onDestroy();}
    @Override protected void onSaveInstanceState(Bundle b){b.putInt("page",page);b.putBoolean("drawer",drawer);b.putBoolean("editing",editing);b.putString("query",query);b.putInt("target",targetSlot);super.onSaveInstanceState(b);}
    @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(i.hasCategory(Intent.CATEGORY_HOME)){hideKeyboard();drawer=false;editing=false;targetSlot=-1;query="";render();}}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);render();}
    private void readPrefs(){cfg=new LauncherConfig(prefs.getAll(),"ar".equals(Locale.getDefault().getLanguage()));arabic=cfg.arabic;accent=cfg.accent;columns=cfg.columns;shape=cfg.shape;}
    private int capacity(){return columns*cfg.rows;}
    private int pageMax(){return (DesktopLayout.MAX_SLOTS-1)/capacity();}
    private void clampPage(){page=Math.max(0,Math.min(page,pageMax()));if(!editing)page=Math.min(page,homePages()-1);}
    private void saveDesktop(){prefs.edit().putString(DesktopLayout.KEY,desktop.encode()).apply();}
    private boolean saveFolderState(){boolean ok=prefs.edit().putString(FolderLayout.KEY,folders.encode()).putString(DesktopLayout.KEY,desktop.encode()).commit();if(!ok)toast(tr("Could not save folder","تعذر حفظ المجلد"));return ok;}
    private boolean saveWidgets(){boolean ok=prefs.edit().putString(WidgetLayout.KEY,widgets.encode()).commit();if(!ok)toast(tr("Widget state could not be saved","تعذر حفظ وضع الويدجت"));return ok;}
    private void normalizeWidgets(){if(widgets.normalize(desktop,columns,cfg.rows))saveWidgets();}
    private int homePages(){return Math.max(desktop.pages(capacity()),widgets.pages(columns,cfg.rows));}
    private boolean freeSlot(int slot){return slot>=0&&slot<DesktopLayout.MAX_SLOTS&&desktop.get(slot)==null&&widgets.occupying(slot,columns,cfg.rows)==null;}
    private int available(int start,int end){for(int i=Math.max(0,start);i<Math.min(end,DesktopLayout.MAX_SLOTS);i++)if(freeSlot(i))return i;return -1;}
    private void initPins(){dockInitialized=prefs.getBoolean("dock_initialized",false);pins.clear();for(String s:prefs.getString("pins","").split("\\|"))if(!s.isEmpty()&&!pins.contains(s))pins.add(s);}
    private void savePins(){prefs.edit().putBoolean("dock_initialized",true).putString("pins",TextUtils.join("|",pins)).apply();}
    private void loadApps(){
        apps.clear();HashSet<String> seen=new HashSet<>();PackageManager pm=getPackageManager();
        for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
            if(r.activityInfo==null||getPackageName().equals(r.activityInfo.packageName))continue;
            ComponentName component=new ComponentName(r.activityInfo.packageName,r.activityInfo.name);String id=component.flattenToString();if(!seen.add(id))continue;
            CharSequence name=r.loadLabel(pm);apps.add(new Entry(component,name==null?r.activityInfo.packageName:name.toString(),r));
        }
        if(!dockInitialized){String[] hints={"dialer","contacts","messaging","chrome","camera","settings"};for(String h:hints){for(Entry e:apps){if(e.comp.getPackageName().toLowerCase(Locale.ROOT).contains(h)&&!pins.contains(e.id)){pins.add(e.id);break;}}if(pins.size()>=5)break;}for(Entry e:apps){if(pins.size()>=4)break;if(!pins.contains(e.id))pins.add(e.id);}dockInitialized=true;savePins();}
        sortApps();
    }
    private void sortApps(){Collator cmp=Collator.getInstance();Collections.sort(apps,(a,b)->{if(cfg.sort==2){int x=pins.contains(a.id)?0:1,y=pins.contains(b.id)?0:1;if(x!=y)return Integer.compare(x,y);}return cfg.sort==1?cmp.compare(b.label,a.label):cmp.compare(a.label,b.label);});}
    private Entry find(String id){if(id==null)return null;for(Entry e:apps)if(e.id.equals(id))return e;return null;}
    private String tr(String en,String ar){return arabic?ar:en;}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private TextView txt(String s,float size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setIncludeFontPadding(false);return t;}
    private void pad(View v,int a,int b,int c,int d){v.setPadding(dp(a),dp(b),dp(c),dp(d));}
    private GradientDrawable flat(float radius,int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(Math.max(1,dp(.7f)),stroke);return d;}
    private GradientDrawable glass(float radius,int intensity){
        int strength=Math.max(4,Math.min(84,cfg.opacity+intensity));int back=cfg.colors()[3];int base=cfg.visualStyle==2?0xff33313a:cfg.visualStyle==1?cfg.colors()[1]:0xff697381;
        int first=LauncherConfig.alpha(base,Math.max(5,strength/2)),last=LauncherConfig.alpha(back,Math.min(90,strength+18));
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{first,last});d.setCornerRadius(dp(radius));
        if(cfg.outline)d.setStroke(Math.max(1,dp(.65f)),LauncherConfig.alpha(WHITE,cfg.visualStyle==1?17:11));return d;
    }
    private void press(View v,Drawable d){GradientDrawable mask=flat(20,Color.WHITE,0);v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22ffffff),d,mask));}
    private TextView action(String label,Runnable r,boolean selected){TextView t=txt(label,12,selected?0xff10151e:WHITE,true);t.setGravity(Gravity.CENTER);pad(t,12,8,12,8);press(t,selected?flat(17,accent,0):glass(17,-8));t.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);r.run();});t.setFocusable(true);t.setMinHeight(dp(42));return t;}
    private int cellWidth(boolean compact){float physical=getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density;int window=getResources().getConfiguration().screenWidthDp;float width=Math.min(physical,window>0?window:physical)-(compact?48:32);int docks=Math.min(cfg.dockLimit,Math.max(1,pins.size()))+1+(editing&&pins.size()<cfg.dockLimit?1:0);return (int)(width/Math.max(1,compact?docks:columns));}
    private boolean tiny(){return getResources().getConfiguration().screenHeightDp<430;}
    private void render(){if(desktop==null)return;clampPage();rememberedScroll=workspaceView instanceof ScrollView&&renderedPage==page?((ScrollView)workspaceView).getScrollY():0;rememberedDrawer=grid!=null&&query.equals(renderedQuery)?grid.getFirstVisiblePosition():0;renderedPage=page;renderedQuery=query;widgetSurfaces.clear();workspaceView=null;drawerHandle=null;clock=null;date=null;batteryArc=null;batteryNumber=null;homeStatus=null;search=null;grid=null;adapter=null;dock=null;count=null;empty=null;if(drawer)buildDrawer();else buildHome();}
    private LinearLayout base(){
        getWindow().setStatusBarColor(0xff090b10);getWindow().setNavigationBarColor(0xff090b10);getWindow().getDecorView().setSystemUiVisibility(0);if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(true);if(Build.VERSION.SDK_INT>=28){WindowManager.LayoutParams p=getWindow().getAttributes();p.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER;getWindow().setAttributes(p);}
        LinearLayout r=col();r.setLayoutDirection(arabic?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);r.setBackground(drawer?new AstraBackdrop(cfg):new PersonalBackdrop(this,cfg));pad(r,16,tiny()?3:7,16,tiny()?3:7);setContentView(r);rootView=r;return r;
    }
    private void topBrand(LinearLayout root,String small,String title,boolean onDrawer){
        LinearLayout brand=row();LinearLayout text=col();TextView mark=txt(onDrawer?small:"✦  A S T R A",onDrawer?9:11,accent,true);mark.setLetterSpacing(.10f);text.addView(mark,lp(-1,-2));
        if(onDrawer){TextView name=txt(title,23,WHITE,true);name.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));pad(name,0,4,0,0);text.addView(name,lp(-1,-2));}
        brand.addView(text,new LinearLayout.LayoutParams(0,-2,1));
        TextView control=action(onDrawer?tr("Home","المكتب"):tr("Customize","تخصيص"),()->{if(onDrawer)home();else customize();},false);brand.addView(control,lp(-2,40));
        if(!onDrawer){TextView edit=action(editing?tr("Done","تم"):tr("Edit","ترتيب"),()->{editing=!editing;render();},editing);LinearLayout.LayoutParams e=lp(-2,40);e.setMarginStart(dp(6));brand.addView(edit,e);}
        root.addView(brand,lp(-1,onDrawer?(tiny()?42:58):44));
        if(onDrawer)drawerHandle=brand;
    }
    private void buildHome(){
        LinearLayout root=base();
        topBrand(root,"A S T R A  /  0.5",tr("Desktop","سطح المكتب"),false);
        boolean compact=cfg.compactHeader||tiny();
        if(cfg.showClock||cfg.showDate||cfg.showBattery){
            LinearLayout hero=row();if(cfg.visualStyle==1)hero.setBackground(glass(26,-14));pad(hero,8,compact?3:8,8,compact?3:8);
            LinearLayout stack=col();stack.setGravity(Gravity.CENTER_VERTICAL);
            
            clock=null;if(cfg.showClock){if(cfg.dashboardClock==0){clock=txt("--:--",compact?33:(cfg.showSeconds?44:58),ClockFace.tint(cfg,cfg.dashboardColor),false);clock.setTypeface(Typeface.create(cfg.visualStyle==2?"serif":"sans-serif-light",0));stack.addView(clock,lp(-1,-2));}else stack.addView(new ClockFace(this,cfg,cfg.dashboardClock,cfg.dashboardColor,false,true),lp(-1,compact?38:64));}
            date=txt("",14,WHITE,false);pad(date,0,5,0,0);stack.addView(date,lp(-1,-2));date.setVisibility(cfg.showDate?View.VISIBLE:View.GONE);
            if(cfg.showClock||cfg.showDate)hero.addView(stack,new LinearLayout.LayoutParams(0,-1,1));
            if(cfg.showBattery){LinearLayout b=col();b.setGravity(Gravity.CENTER);batteryArc=new Arc(this);b.addView(batteryArc,lp(compact?35:47,compact?35:47));batteryNumber=txt("",11,WHITE,true);batteryNumber.setGravity(Gravity.CENTER);b.addView(batteryNumber,lp(-1,-2));if(!compact){TextView bl=txt(tr("BATTERY","البطارية"),8,MUTE,true);bl.setGravity(Gravity.CENTER);pad(bl,0,3,0,0);b.addView(bl,lp(-1,-2));}hero.addView(b,lp(74,-1));if(!cfg.showClock&&!cfg.showDate)hero.setGravity(Gravity.CENTER);}
            LinearLayout.LayoutParams hp=lp(-1,tiny()?68:compact?82:100);hp.topMargin=dp(2);hp.bottomMargin=dp(tiny()?4:7);root.addView(hero,hp);
        }
        if(editing){LinearLayout tools=row();pad(tools,0,3,0,5);TextView title=txt(tr("Arrange desktop","رتّب سطح المكتب"),12,accent,true);tools.addView(title,new LinearLayout.LayoutParams(0,-2,1));tools.addView(action(tr("+ Widget","+ ويدجت"),()->widgetPicker(page*capacity()),false),lp(-2,40));LinearLayout.LayoutParams fp=lp(-2,40);fp.setMarginStart(dp(5));tools.addView(action(tr("+ Folder","+ مجلد"),()->createFolderDialog(page*capacity()),false),fp);root.addView(tools,lp(-1,48));}
        else if(cfg.showAppCount){TextView line=txt(desktop.count()+" "+tr("shortcuts","اختصار")+" · "+widgets.count()+" "+tr("widgets","ويدجت"),10,0xffc0c7d3,false);pad(line,4,3,4,5);root.addView(line,lp(-1,22));}
        ScrollView work=new ScrollView(this);workspaceView=work;work.setVerticalScrollBarEnabled(false);work.setFillViewport(true);LinearLayout rows=col();pad(rows,0,2,0,3);rows.setOnLongClickListener(v->{editing=true;render();return true;});
        int start=page*capacity(),end=Math.min(DesktopLayout.MAX_SLOTS,start+capacity());boolean occupied=false;
        for(int i=start;i<end;i++)if(desktop.get(i)!=null||widgets.occupying(i,columns,cfg.rows)!=null){occupied=true;break;}
        if(!occupied&&!editing){
            rows.setGravity(Gravity.CENTER);LinearLayout welcome=col();welcome.setGravity(Gravity.CENTER);pad(welcome,12,15,12,15);
            TextView mark=txt("✦",33,accent,false);mark.setGravity(Gravity.CENTER);welcome.addView(mark,lp(-1,48));
            TextView headline=txt(tr("Make it yours.","خلّيه مكتبك."),25,WHITE,true);headline.setGravity(Gravity.CENTER);welcome.addView(headline,lp(-1,-2));
            TextView instruction=txt(tr("A clean canvas. Add your apps, folders and widgets.","مساحتك الخاصة. ضيف تطبيقاتك، مجلداتك والويدجت."),13,WHITE,false);instruction.setGravity(Gravity.CENTER);pad(instruction,0,9,0,14);welcome.addView(instruction,lp(-1,-2));
            welcome.addView(action(tr("+ Add shortcuts"," + إضافة اختصارات"),()->openDrawer(start,false),true),lp(-2,44));LinearLayout.LayoutParams wp=lp(-2,44);wp.topMargin=dp(7);welcome.addView(action(tr("+ Add widget","+ إضافة ويدجت"),()->widgetPicker(start),false),wp);welcome.setOnLongClickListener(v->{editing=true;render();return true;});rows.addView(welcome,lp(-1,-2));
        }else{
            int icon=LauncherConfig.fitIcon(cfg.iconSize,cellWidth(false));int height=LauncherConfig.rowHeight(0,cfg.rows,cfg.gap,icon,cfg.labels,cfg.labelSize)+Math.max(3,cfg.gap/2);
            WorkspaceGrid layout=new WorkspaceGrid(this,dp(height));
            for(int i=start;i<end;i++){
                WidgetLayout.Item item=widgets.occupying(i,columns,cfg.rows);
                if(item!=null){if(item.anchor==i)layout.addSlot(widgetCell(item),i-start,item.w,item.h);}
                else layout.addSlot(desktopCell(i),i-start,1,1);
            }
            rows.addView(layout,lp(-1,-2));work.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{int available=Math.max(0,b-t-dp(5));layout.setRowHeight(Math.max(dp(height),available/Math.max(1,cfg.rows)));});
        }
        work.addView(rows,new ScrollView.LayoutParams(-1,-2));root.addView(work,new LinearLayout.LayoutParams(-1,0,1));if(rememberedScroll>0)work.post(()->work.scrollTo(0,rememberedScroll));
        pageBar(root);
        if(cfg.showSearch){
            LinearLayout s=row();pad(s,15,0,13,0);press(s,glass(24,-6));s.addView(new Magnify(this),lp(19,19));
            TextView hint=txt(tr("Search apps","ابحث عن تطبيق"),13,MUTE,false);pad(hint,11,0,3,0);s.addView(hint,new LinearLayout.LayoutParams(0,-2,1));s.addView(txt("›",20,accent,true),lp(-2,-2));s.setOnClickListener(v->openDrawer(-1,true));
            LinearLayout.LayoutParams q=lp(-1,36);q.bottomMargin=dp(4);root.addView(s,q);
        }
        if(cfg.dockEnabled)addDock(root);
        else{LinearLayout bottom=row();bottom.setGravity(Gravity.CENTER);View button=drawerButton(false);bottom.addView(button,lp(148,48));drawerHandle=bottom;root.addView(bottom,lp(-1,50));}
        refreshHeader();
    }
    private void pageBar(LinearLayout root){
        LinearLayout p=row();int total=Math.max(page+1,homePages());pad(p,0,1,0,2);
        if(editing||total>1){TextView prev=action(arabic?"›":"‹",()->pageTurn(-1),false);prev.setContentDescription(tr("Previous desktop page","الصفحة السابقة"));prev.setAlpha(page>0?1f:.45f);p.addView(prev,lp(42,38));if(editing)dropPage(prev,-1);}
        PageDots dots=new PageDots(this,total,page);p.addView(dots,new LinearLayout.LayoutParams(0,dp(22),1));
        if(editing&&page<pageMax()){TextView plus=action(tr("+ Page","+ صفحة"),()->{page=Math.min(pageMax(),Math.max(page+1,homePages()));render();},false);p.addView(plus,lp(-2,38));}
        if(editing||total>1){TextView next=action(arabic?"‹":"›",()->pageTurn(1),false);next.setContentDescription(tr("Next desktop page","الصفحة التالية"));next.setAlpha(page+1<total||editing?1f:.45f);p.addView(next,lp(42,38));if(editing)dropPage(next,1);}
        root.addView(p,lp(-1,editing||total>1?42:14));
    }
    private void pageTurn(int delta){int p=page+delta;if(p<0||p>pageMax()||(!editing&&p>=homePages()))return;page=p;render();animateRoot((arabic?-delta:delta)*dp(14),0);}
    private class PageDots extends View{
        final int total,current;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        PageDots(Context c,int total,int current){super(c);this.total=total;this.current=current;setContentDescription(tr("Page ","صفحة ")+(current+1)+tr(" of "," من ")+total);}
        @Override protected void onDraw(Canvas g){float y=getHeight()/2f;if(total>12){p.setColor(WHITE);p.setTextSize(dp(11));p.setTextAlign(Paint.Align.CENTER);g.drawText((current+1)+" / "+total,getWidth()/2f,y+dp(3),p);return;}float gap=dp(10),start=getWidth()/2f-(total-1)*gap/2;for(int i=0;i<total;i++){int j=arabic?total-i-1:i;float x=start+i*gap;p.setColor(j==current?accent:0x55ffffff);g.drawCircle(x,y,dp(j==current?3.2f:2f),p);}}
    }
    private FrameLayout desktopCell(final int slot){
        FrameLayout cell=new FrameLayout(this);pad(cell,2,2,2,2);String id=desktop.get(slot);Entry app=find(id);FolderLayout.Folder folder=folders.get(id);
        cell.setBackground(cellBackground(false,editing));
        if(id!=null){
            View v=folder!=null?folderTile(folder):app==null?missingTile(id):tile(app,false);cell.addView(v,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
            cell.setContentDescription(folder!=null?folder.name:app==null?tr("Unavailable shortcut","اختصار غير متاح"):app.label);
            cell.setOnClickListener(x->{if(editing)homeOptions(slot);else if(folder!=null)openFolder(folder);else if(app!=null)launch(app);else homeOptions(slot);});
            cell.setOnLongClickListener(x->{return startDrag(cell,slot);});
            if(editing){TextView remove=txt("×",15,WHITE,true);remove.setGravity(Gravity.CENTER);remove.setBackground(flat(14,0xff5c3341,0x40ffffff));remove.setContentDescription(tr("Remove shortcut only","إزالة الاختصار فقط"));FrameLayout.LayoutParams rm=new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.TOP|Gravity.END);cell.addView(remove,rm);remove.setOnClickListener(x->removeShortcut(slot));}
        }else{
            if(editing){TextView plus=txt("+",24,0x99a6acbc,false);plus.setGravity(Gravity.CENTER);cell.addView(plus,new FrameLayout.LayoutParams(-1,-1));cell.setContentDescription(tr("Add shortcut here","أضف اختصاراً هنا"));cell.setOnClickListener(x->slotMenu(slot));}
            cell.setOnLongClickListener(v->{if(!editing){editing=true;render();}else slotMenu(slot);return true;});
        }
        cell.setOnDragListener((v,event)->{
            Object state=event.getLocalState();if(!(state instanceof DragToken)&&!(state instanceof WidgetDrag))return false;
            switch(event.getAction()){
                case DragEvent.ACTION_DRAG_STARTED:cell.setBackground(cellBackground(false,true));return true;
                case DragEvent.ACTION_DRAG_ENTERED:cell.setBackground(cellBackground(true,true));return true;
                case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:cell.setBackground(cellBackground(false,editing));return true;
                case DragEvent.ACTION_DROP:
                    if(state instanceof DragToken){DragToken token=(DragToken)state;if(desktop.move(token.slot,slot)){saveDesktop();handler.post(()->render());}}else if(widgets.move(((WidgetDrag)state).id,slot,desktop,columns,cfg.rows)){saveWidgets();handler.post(()->render());}else toast(tr("Widget needs a larger empty area","الويدجت بحاجة لمساحة فارغة أكبر"));return true;
                default:return true;
            }
        });return cell;
    }
    private Drawable cellBackground(boolean highlight,boolean guide){return flat(17,highlight?LauncherConfig.alpha(accent,18):0x00000000,highlight?accent:guide?0x29ffffff:0);}
    private boolean startDrag(View v,int slot){if(desktop.get(slot)==null)return false;ClipData data=ClipData.newPlainText("Astra shortcut","");boolean ok=v.startDragAndDrop(data,new View.DragShadowBuilder(v),new DragToken(slot),0);return ok;}
    private void dropPage(View v,int delta){v.setOnDragListener((target,event)->{Object state=event.getLocalState();if(!(state instanceof DragToken)&&!(state instanceof WidgetDrag))return false;
        switch(event.getAction()){case DragEvent.ACTION_DRAG_STARTED:return true;case DragEvent.ACTION_DRAG_ENTERED:target.setAlpha(.55f);return true;case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:target.setAlpha(1f);return true;
        case DragEvent.ACTION_DROP:int p=page+delta;if(p<0||p>pageMax()){toast(tr("No page there","لا توجد صفحة"));return false;}
            int slot=-1;if(state instanceof DragToken){slot=available(p*capacity(),(p+1)*capacity());if(slot>=0&&desktop.move(((DragToken)state).slot,slot)){saveDesktop();page=p;editing=true;handler.post(()->render());return true;}}
            else {WidgetLayout.Item widget=widgets.get(((WidgetDrag)state).id);if(widget!=null){for(int n=p*capacity();n<Math.min(DesktopLayout.MAX_SLOTS,(p+1)*capacity());n++)if(widgets.fits(widget.id,n,widget.w,widget.h,desktop,columns,cfg.rows)){slot=n;break;}if(slot>=0&&widgets.move(widget.id,slot,desktop,columns,cfg.rows)){saveWidgets();page=p;editing=true;handler.post(()->render());return true;}}}
            toast(tr("No empty area on that page","ما في مساحة فارغة بهالصفحة"));return false;
        default:return true;}});}
    private View missingTile(String id){LinearLayout l=col();l.setGravity(Gravity.CENTER);TextView q=txt("?",26,MUTE,true);q.setGravity(Gravity.CENTER);q.setBackground(glass(17,-6));l.addView(q,lp(42,42));if(cfg.labels){TextView t=txt(tr("Unavailable","غير متاح"),10,MUTE,false);t.setGravity(Gravity.CENTER);l.addView(t,lp(-1,-2));}return l;}
    private void homeOptions(int slot){String id=desktop.get(slot);FolderLayout.Folder folder=folders.get(id);Entry app=find(id);
        if(folder!=null){new AlertDialog.Builder(this).setTitle(folder.name).setItems(new String[]{tr("Open folder","فتح المجلد"),tr("Edit apps & name","تعديل التطبيقات والاسم"),tr("Move","نقل"),tr("Remove folder","إزالة المجلد")},(d,n)->{if(n==0)openFolder(folder);else if(n==1)folderNameDialog(folder,slot);else if(n==2)moveDialog(slot);else removeShortcut(slot);}).show();return;}
        new AlertDialog.Builder(this).setTitle(app!=null?app.label:tr("Shortcut","اختصار")).setItems(new String[]{tr("Open app","فتح التطبيق"),tr("Remove shortcut only","إزالة الاختصار فقط"),tr("Move to empty slot","نقل لخانة فارغة"),tr("App info","معلومات التطبيق")},(d,n)->{if(n==0&&app!=null)launch(app);else if(n==1)removeShortcut(slot);else if(n==2)moveDialog(slot);else if(n==3&&app!=null)appInfo(app);}).show();
    }
    private void moveDialog(int slot){ArrayList<Integer> places=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();int max=Math.min(DesktopLayout.MAX_SLOTS,Math.min(pageMax()+1,homePages()+1)*capacity());for(int i=0;i<max;i++)if(freeSlot(i)){places.add(i);labels.add(tr("Page ","صفحة ")+(i/capacity()+1)+tr(" • slot "," • خانة ")+(i%capacity()+1));}if(places.isEmpty()){toast(tr("Desktop full","المكتب ممتلئ"));return;}new AlertDialog.Builder(this).setTitle(tr("Move shortcut","نقل الاختصار")).setItems(labels.toArray(new String[0]),(d,n)->{if(desktop.move(slot,places.get(n))){page=places.get(n)/capacity();saveDesktop();render();}}).show();}
    private void addDock(LinearLayout root){
        LinearLayout card=col();pad(card,8,7,8,6);card.setBackground(glass(cfg.visualStyle==2?20:32,18));dock=row();dock.setGravity(Gravity.CENTER);card.addView(dock,lp(-1,cfg.dockSize+(cfg.dockLabels?23:11)));drawDock();drawerHandle=card;root.addView(card,lp(-1,-2));
    }
    private View drawerButton(boolean compact){LinearLayout b=col();b.setGravity(Gravity.CENTER);int size=compact?Math.max(32,LauncherConfig.fitIcon(cfg.dockSize,cellWidth(true))):36;FrameLayout shell=new FrameLayout(this);shell.setBackground(flat(size/2f,accent,0));shell.addView(new DotGrid(this,0xff10151b),new FrameLayout.LayoutParams(dp(19),dp(19),Gravity.CENTER));b.addView(shell,lp(size,size));TextView name=txt(tr("Apps","التطبيقات"),10,WHITE,true);name.setGravity(Gravity.CENTER);pad(name,0,4,0,0);b.addView(name,lp(-1,-2));b.setOnClickListener(v->openDrawer(-1,false));b.setContentDescription(tr("Open all apps drawer","افتح درج كل التطبيقات"));b.setFocusable(true);return b;}
    private void drawDock(){if(dock==null)return;dock.removeAllViews();int shown=0;for(String id:pins){if(shown>=cfg.dockLimit)break;Entry e=find(id);if(e==null)continue;View item=tile(e,true);item.setOnClickListener(v->launch(e));item.setOnLongClickListener(v->{options(e);return true;});dock.addView(item,new LinearLayout.LayoutParams(0,-1,1));shown++;}if(editing&&pins.size()<cfg.dockLimit){TextView add=action("+",()->chooseFavorite(),false);add.setContentDescription(tr("Add favorite","أضف للمفضلة"));dock.addView(add,new LinearLayout.LayoutParams(0,dp(40),1));}dock.addView(drawerButton(true),new LinearLayout.LayoutParams(0,-1,1));}
    private void chooseFavorite(){ArrayList<Entry> choices=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();for(Entry e:apps)if(!pins.contains(e.id)){choices.add(e);labels.add(e.label);}if(choices.isEmpty())return;new AlertDialog.Builder(this).setTitle(tr("Favorite","تطبيق مفضل")).setItems(labels.toArray(new String[0]),(d,n)->{pin(choices.get(n));}).show();}
    private void pin(Entry e){if(pins.contains(e.id))return;if(pins.size()>=cfg.dockLimit){toast(tr("Dock full; increase slots or unpin an app.","المفضلة ممتلئة، زد الخانات أو أزل أحد التطبيقات."));return;}pins.add(e.id);savePins();sortApps();if(drawer)filter(query);else drawDock();}
    private void unpin(Entry e){pins.remove(e.id);savePins();sortApps();if(drawer)filter(query);else drawDock();}
    private void openDrawer(int slot,boolean focus){drawer=true;targetSlot=slot;query="";render();animateRoot(0,dp(16));if(focus&&cfg.showSearch&&search!=null){search.requestFocus();handler.postDelayed(()->{if(drawer&&search!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);},150);}}
    private void home(){hideKeyboard();drawer=false;targetSlot=-1;query="";render();animateRoot(0,-dp(12));}
    private void buildDrawer(){
        LinearLayout root=base();topBrand(root,"A S T R A  /  "+tr("LIBRARY","المكتبة"),targetSlot>=0?tr("Choose an app","اختر تطبيقاً"):tr("All applications","كل التطبيقات"),true);
        if(cfg.showSearch){LinearLayout wrap=row();pad(wrap,14,0,7,0);wrap.setBackground(glass(26,8));wrap.addView(new Magnify(this),lp(21,21));search=new EditText(this);search.setTextColor(WHITE);search.setHintTextColor(MUTE);search.setHint(tr("Find an app","ابحث عن تطبيق"));search.setSingleLine(true);search.setTextSize(15);search.setBackgroundColor(Color.TRANSPARENT);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);pad(search,12,0,5,0);wrap.addView(search,new LinearLayout.LayoutParams(0,-1,1));TextView clear=action("×",()->{search.setText("");hideKeyboard();},false);clear.setContentDescription(tr("Clear search","مسح البحث"));wrap.addView(clear,lp(40,39));root.addView(wrap,lp(-1,49));root.setFocusableInTouchMode(true);root.requestFocus();}
        LinearLayout heading=row();pad(heading,2,13,2,8);TextView instruction=txt(targetSlot>=0?tr("Tap an app to place it","اضغط على تطبيق لإضافته"):tr("Hold an app to add a shortcut","اضغط مطوّلاً لتضيف اختصار"),11,accent,true);heading.addView(instruction,new LinearLayout.LayoutParams(0,-2,1));count=txt("",11,MUTE,false);heading.addView(count,lp(-2,-2));count.setVisibility(cfg.showAppCount?View.VISIBLE:View.GONE);root.addView(heading,lp(-1,-2));
        FrameLayout holder=new FrameLayout(this);grid=new GridView(this);grid.setNumColumns(columns);grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);grid.setGravity(Gravity.CENTER);grid.setVerticalSpacing(dp(cfg.gap));grid.setHorizontalSpacing(dp(Math.max(1,cfg.gap/3)));grid.setVerticalScrollBarEnabled(false);grid.setSelector(android.R.color.transparent);cellHeight=0;
        adapter=new GridAdapter();grid.setAdapter(adapter);grid.setOnItemClickListener((p,v,i,id)->{if(targetSlot>=0)addDesktop(visible.get(i));else launch(visible.get(i));});grid.setOnItemLongClickListener((p,v,i,id)->{options(visible.get(i));return true;});
        grid.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{int w=r-l,h=b-t;if(w<=0||h<=0)return;int icon=LauncherConfig.fitIcon(cfg.iconSize,cellWidth(false));float density=getResources().getDisplayMetrics().density;int ts=Math.round(cfg.labelSize*getResources().getDisplayMetrics().scaledDensity/density);int rh=dp(LauncherConfig.rowHeight(Math.round(h/density),cfg.rows,cfg.gap,icon,cfg.labels,ts));if(rh!=cellHeight){cellHeight=rh;adapter.notifyDataSetChanged();}});
        holder.addView(grid,new FrameLayout.LayoutParams(-1,-1));empty=txt("",14,MUTE,false);empty.setGravity(Gravity.CENTER);holder.addView(empty,new FrameLayout.LayoutParams(-1,-1));root.addView(holder,new LinearLayout.LayoutParams(-1,0,1));filter(query);if(rememberedDrawer>0)grid.post(()->{if(grid!=null&&adapter!=null&&adapter.getCount()>0)grid.setSelection(Math.min(rememberedDrawer,adapter.getCount()-1));});
        if(search!=null){search.setText(query);search.setSelection(search.length());search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){query=s.toString();filter(query);}public void afterTextChanged(Editable e){}});search.setOnEditorActionListener((v,id,event)->{if(visible.size()==1){if(targetSlot>=0)addDesktop(visible.get(0));else launch(visible.get(0));return true;}hideKeyboard();return true;});}
        TextView back=action(tr("‹   Return to desktop","العودة إلى سطح المكتب   ›"),()->home(),false);root.addView(back,lp(-1,42));drawerHandle=back;
    }
    private void filter(String q){String key=q.trim().toLowerCase(Locale.ROOT);visible.clear();for(Entry e:apps)if(e.label.toLowerCase(Locale.ROOT).contains(key)||e.comp.getPackageName().toLowerCase(Locale.ROOT).contains(key))visible.add(e);if(adapter!=null)adapter.notifyDataSetChanged();if(count!=null)count.setText(visible.size()+" "+tr("apps","تطبيق"));if(empty!=null){empty.setText(tr("No matching apps","لا توجد نتائج"));empty.setVisibility(visible.isEmpty()?View.VISIBLE:View.GONE);}}
    private void addDesktop(Entry app){
        int existing=desktop.find(app.id);int safe=freeSlot(targetSlot)?targetSlot:available(page*capacity(),DesktopLayout.MAX_SLOTS);if(safe<0)safe=available(0,page*capacity());int pos=existing>=0?existing:safe<0?-1:desktop.add(app.id,safe,page*capacity());
        if(pos<0){toast(tr("Desktop is full","المكتب ممتلئ"));return;}
        saveDesktop();page=pos/capacity();editing=true;drawer=false;targetSlot=-1;query="";hideKeyboard();render();toast(existing>=0?tr("Shortcut already on desktop","الاختصار موجود على المكتب"):tr("Added to desktop","تمت الإضافة للمكتب"));
    }
    private void options(Entry e){
        int slot=desktop.find(e.id);boolean pinned=pins.contains(e.id);String[] opts={slot>=0?tr("Show on desktop","عرض على المكتب"):tr("Add to desktop","إضافة إلى سطح المكتب"),pinned?tr("Remove from dock","إزالة من المفضلة"):tr("Pin to dock","تثبيت في المفضلة"),tr("App info","معلومات التطبيق"),tr("Open","فتح")};
        new AlertDialog.Builder(this).setTitle(e.label).setItems(opts,(d,n)->{if(n==0)addDesktop(e);else if(n==1){if(pinned)unpin(e);else pin(e);}else if(n==2)appInfo(e);else launch(e);}).show();
    }
    private Drawable icon(Entry e){Drawable.ConstantState cs=icons.get(e.id);if(cs!=null)return cs.newDrawable(getResources()).mutate();try{Drawable d=e.resolve.loadIcon(getPackageManager());if(d.getConstantState()!=null)icons.put(e.id,d.getConstantState());return d;}catch(Exception x){return getPackageManager().getDefaultActivityIcon();}}
    private View tile(Entry e,boolean compact){
        LinearLayout item=col();item.setGravity(Gravity.CENTER);int size=LauncherConfig.fitIcon(compact?cfg.dockSize:cfg.iconSize,cellWidth(compact));boolean hasLabel=compact?cfg.dockLabels:cfg.labels;
        FrameLayout shell=new FrameLayout(this);float radius=shape==1?size/2f:shape==2?size*.39f:size*.26f;
        if(cfg.frames){int a=cfg.visualStyle==1?LauncherConfig.alpha(accent,23):LauncherConfig.alpha(WHITE,14);GradientDrawable frame=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,LauncherConfig.alpha(0xff121724,72)});frame.setCornerRadius(dp(radius));if(cfg.outline)frame.setStroke(Math.max(1,dp(.65f)),LauncherConfig.alpha(WHITE,20));shell.setBackground(frame);shell.setElevation(dp(cfg.visualStyle==1?3:1));}
        ImageView iv=new ImageView(this);iv.setImageDrawable(icon(e));iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if(cfg.iconTreatment!=0){ColorMatrix matrix=new ColorMatrix();matrix.setSaturation(cfg.iconTreatment==1?.80f:0f);if(cfg.iconTreatment==2){ColorMatrix light=new ColorMatrix(new float[]{.9f,0,0,0,13,0,.94f,0,0,16,0,0,1f,0,22,0,0,0,1,0});matrix.postConcat(light);}iv.setColorFilter(new ColorMatrixColorFilter(matrix));}
        if(cfg.frames){iv.setBackground(flat(Math.max(6,radius-5),0xff161c29,0));iv.setClipToOutline(true);}
        int inner=cfg.frames?size-10:size;shell.addView(iv,new FrameLayout.LayoutParams(dp(inner),dp(inner),Gravity.CENTER));item.addView(shell,lp(size,size));
        if(hasLabel){TextView label=txt(e.label,compact?Math.max(9,cfg.labelSize-1):cfg.labelSize,WHITE,false);label.setGravity(Gravity.CENTER);label.setShadowLayer(dp(2),0,dp(1),0x99000000);label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);pad(label,2,5,2,0);item.addView(label,lp(-1,-2));}
        pad(item,1,3,1,4);item.setContentDescription(e.label);return item;
    }
    private void launch(Entry e){hideKeyboard();if(cfg.clearSearch){query="";if(search!=null)search.setText("");}Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(e.comp).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);openIntent(i);}
    private void appInfo(Entry e){openIntent(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+e.comp.getPackageName())));}
    private void openIntent(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException ex){toast(tr("This action is not available","هذا الإجراء غير متاح"));}}
    private void openSettings(){hideKeyboard();openIntent(new Intent(this,SettingsActivity.class));}
    private void hideKeyboard(){if(search!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();}}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private boolean isHome(){if(Build.VERSION.SDK_INT>=29){RoleManager rm=getSystemService(RoleManager.class);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME))return rm.isRoleHeld(RoleManager.ROLE_HOME);}ResolveInfo r=getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);return r!=null&&r.activityInfo!=null&&getPackageName().equals(r.activityInfo.packageName);}
    private void refreshHeader(){
        if(drawer||cfg==null)return;
        Locale locale=arabic?new Locale("ar"):Locale.ENGLISH;Date now=new Date();
        boolean use24=cfg.clockFormat==2||(cfg.clockFormat==0&&android.text.format.DateFormat.is24HourFormat(this));String format=use24?(cfg.showSeconds?"HH:mm:ss":"HH:mm"):(cfg.showSeconds?"h:mm:ss":"h:mm");
        if(clock!=null)clock.setText(new SimpleDateFormat(!use24&&!cfg.showDate?format+" a":format,locale).format(now));
        if(date!=null){String day=new SimpleDateFormat("EEEE · d MMMM",locale).format(now);if(!use24)day+="  /  "+new SimpleDateFormat("a",locale).format(now);date.setText(day);}
        if(batteryArc!=null){Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b==null?100:b.getIntExtra(BatteryManager.EXTRA_SCALE,100);int pct=level<0||scale<=0?-1:Math.max(0,Math.min(100,Math.round(100f*level/scale)));batteryArc.level=pct;batteryArc.invalidate();if(batteryNumber!=null)batteryNumber.setText(pct<0?"—":pct+"%");batteryArc.setContentDescription(tr("Battery ","البطارية ")+(pct<0?"—":pct+"%"));}
        if(homeStatus!=null)homeStatus.setText(isHome()?tr("HOME ACTIVE","الواجهة مفعلة"):tr("PREVIEW","معاينة"));
    }
    private void customize(){
        ScrollView scroll=new ScrollView(this);LinearLayout box=col();pad(box,14,7,14,10);scroll.addView(box,new ScrollView.LayoutParams(-1,-2));
        String[] labels={tr("Wallpaper","الخلفية"),tr("My photo","صورتي"),tr("Widgets","الويدجت"),tr("Folder","مجلد"),tr("Clock","الساعة"),tr("Manage widgets","إدارة الويدجت"),tr("Settings","الإعدادات"),tr("Arrange","ترتيب المكتب")};
        String[] marks={"◈","▧","⊞","▣","◷","▦","✦","⋮"};
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(tr("Personalize","خصّص مكتبك")).setView(scroll).setNegativeButton(tr("Close","إغلاق"),null).create();
        for(int i=0;i<labels.length;i+=2){LinearLayout row=row();for(int j=i;j<Math.min(i+2,labels.length);j++){final int n=j;LinearLayout card=col();card.setGravity(Gravity.CENTER);pad(card,7,11,7,8);press(card,glass(20,14));TextView m=txt(marks[j],28,accent,true);m.setGravity(Gravity.CENTER);card.addView(m,lp(-1,36));TextView name=txt(labels[j],13,WHITE,true);name.setGravity(Gravity.CENTER);card.addView(name,lp(-1,26));card.setOnClickListener(v->{dialog.dismiss();if(n==0)wallpapers();else if(n==1)pickPhoto();else if(n==2)widgetPicker(page*capacity());else if(n==3)createFolderDialog(page*capacity());else if(n==4)dashboardClock();else if(n==5)manageWidgets();else if(n==6)openSettings();else{editing=true;render();}});LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(86),1);p.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(card,p);}box.addView(row,lp(-1,-2));}
        dialog.show();
    }
    private String[] colors(){return new String[]{tr("Accent","لون الواجهة"),tr("White","أبيض"),tr("Champagne","ذهبي"),tr("Mint","نعناعي"),tr("Lavender","لافندر"),tr("Rose","وردي")};}
    private String[] clockStyles(){return new String[]{tr("Digital","رقمية"),tr("Minimal","مينيمال"),tr("Analog","عقارب")};}
    private void dashboardClock(){
        LinearLayout box=col();pad(box,18,7,18,8);TextView st=txt(tr("Shape","الشكل"),12,MUTE,true);box.addView(st,lp(-1,24));
        Spinner style=new Spinner(this);style.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,clockStyles()));style.setSelection(cfg.dashboardClock);box.addView(style,lp(-1,48));
        Spinner color=new Spinner(this);color.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,colors()));color.setSelection(cfg.dashboardColor);box.addView(color,lp(-1,48));
        new AlertDialog.Builder(this).setTitle(tr("Dashboard clock","ساعة لوحة البداية")).setView(box).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Apply","تطبيق"),(d,n)->{prefs.edit().putInt("dashboard_clock_style",style.getSelectedItemPosition()).putInt("dashboard_clock_color",color.getSelectedItemPosition()).putBoolean("show_clock",true).apply();readPrefs();render();}).show();
    }
    private void animateRoot(float x,float y){
        if(rootView==null||!ValueAnimator.areAnimatorsEnabled())return;
        rootView.setTranslationX(x);rootView.setTranslationY(y);rootView.setAlpha(.90f);rootView.animate().translationX(0).translationY(0).alpha(1f).setDuration(170).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    private boolean hit(View view,float x,float y){if(view==null||!view.isShown())return false;Rect r=new Rect();return view.getGlobalVisibleRect(r)&&r.contains((int)x,(int)y);}
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int a=event.getActionMasked();
        if(a==MotionEvent.ACTION_DOWN){touchX=event.getRawX();touchY=event.getRawY();touchAt=event.getEventTime();touchWorkspace=hit(workspaceView,touchX,touchY);touchHandle=hit(drawerHandle,touchX,touchY);touchWidget=false;for(View w:widgetSurfaces)if(hit(w,touchX,touchY)){touchWidget=true;break;}touchBlocked=false;activeGesture=GesturePolicy.NONE;}
        else if(a==MotionEvent.ACTION_POINTER_DOWN)touchBlocked=true;
        else if(a==MotionEvent.ACTION_MOVE&&activeGesture==GesturePolicy.NONE&&!touchBlocked){
            int gesture=GesturePolicy.classify(event.getRawX()-touchX,event.getRawY()-touchY,getResources().getDisplayMetrics().density,event.getEventTime()-touchAt,touchWorkspace,touchHandle,touchWidget,editing,drawer,arabic);
            if(gesture==GesturePolicy.NEXT&&page+1>=homePages()||gesture==GesturePolicy.PREV&&page==0)gesture=GesturePolicy.NONE;
            if(gesture!=GesturePolicy.NONE){MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();activeGesture=gesture;return true;}
        }
        if(activeGesture!=GesturePolicy.NONE){
            if(a==MotionEvent.ACTION_UP){int g=activeGesture;activeGesture=GesturePolicy.NONE;if(g==GesturePolicy.NEXT)pageTurn(1);else if(g==GesturePolicy.PREV)pageTurn(-1);else if(g==GesturePolicy.DRAWER)openDrawer(-1,false);else if(g==GesturePolicy.HOME)home();}
            else if(a==MotionEvent.ACTION_CANCEL)activeGesture=GesturePolicy.NONE;
            return true;
        }
        return super.dispatchTouchEvent(event);
    }
    private void slotMenu(int slot){new AlertDialog.Builder(this).setTitle(tr("Add to desktop","ضيف على المكتب")).setItems(new String[]{tr("App shortcut","اختصار تطبيق"),tr("Widget","ويدجت"),tr("Folder","مجلد")},(d,n)->{if(n==0)openDrawer(slot,false);else if(n==1)widgetPicker(slot);else createFolderDialog(slot);}).show();}
    private View folderTile(FolderLayout.Folder folder){
        LinearLayout item=col();item.setGravity(Gravity.CENTER);int size=LauncherConfig.fitIcon(cfg.iconSize,cellWidth(false));LinearLayout shell=col();shell.setGravity(Gravity.CENTER);pad(shell,5,5,5,5);shell.setBackground(glass(shape==1?size/2f:17,20));
        int per=Math.max(12,(size-12)/2);for(int r=0;r<2;r++){LinearLayout row=row();row.setGravity(Gravity.CENTER);for(int c=0;c<2;c++){int n=r*2+c;Entry e=n<folder.members().size()?find(folder.members().get(n)):null;FrameLayout cell=new FrameLayout(this);cell.setBackground(flat(5,0x20ffffff,0));if(e!=null){ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setImageDrawable(icon(e));cell.addView(iv,new FrameLayout.LayoutParams(dp(per-3),dp(per-3),Gravity.CENTER));}else{TextView t=txt("·",10,MUTE,true);t.setGravity(Gravity.CENTER);cell.addView(t,new FrameLayout.LayoutParams(-1,-1));}LinearLayout.LayoutParams cp=lp(per-1,per-1);cp.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(cell,cp);}shell.addView(row,lp(-1,per));}item.addView(shell,lp(size,size));if(cfg.labels){TextView name=txt(folder.name,cfg.labelSize,WHITE,false);name.setGravity(Gravity.CENTER);name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);pad(name,1,5,1,0);item.addView(name,lp(-1,-2));}return item;
    }
    private void createFolderDialog(int preferred){folderNameDialog(null,preferred);}
    private void folderNameDialog(FolderLayout.Folder folder,int preferred){
        EditText name=new EditText(this);name.setSingleLine(true);name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});name.setText(folder==null?tr("Folder","مجلد"):folder.name);name.selectAll();name.setContentDescription(tr("Folder name","اسم المجلد"));LinearLayout box=col();pad(box,18,8,18,5);box.addView(name,lp(-1,54));
        new AlertDialog.Builder(this).setTitle(folder==null?tr("New folder","مجلد جديد"):tr("Edit folder","تعديل المجلد")).setView(box).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Choose apps","اختيار التطبيقات"),(d,n)->folderAppsDialog(folder,preferred,name.getText().toString())).show();
    }
    private void folderAppsDialog(FolderLayout.Folder folder,int preferred,String name){
        String[] titles=new String[apps.size()];boolean[] selected=new boolean[apps.size()];ArrayList<String> ids=new ArrayList<>(),hidden=new ArrayList<>();for(int i=0;i<apps.size();i++){Entry e=apps.get(i);titles[i]=e.label;ids.add(e.id);selected[i]=folder!=null&&folder.members().contains(e.id);}if(folder!=null)for(String id:folder.members())if(!ids.contains(id))hidden.add(id);
        new AlertDialog.Builder(this).setTitle(tr("Apps in folder","تطبيقات المجلد")).setMultiChoiceItems(titles,selected,(d,n,on)->selected[n]=on).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Save folder","حفظ المجلد"),(d,n)->{
            ArrayList<String> members=new ArrayList<>(hidden);for(int i=0;i<ids.size();i++)if(selected[i])members.add(ids.get(i));if(members.size()>FolderLayout.MAX_MEMBERS){toast(tr("Choose up to 64 apps","اختار 64 تطبيق كحد أقصى"));return;}
            String oldFolders=folders.encode(),oldDesk=desktop.encode();
            if(folder==null){int pos=freeSlot(preferred)?preferred:available(page*capacity(),DesktopLayout.MAX_SLOTS);if(pos<0)pos=available(0,page*capacity());if(pos<0){toast(tr("No free slot","ما في خانة فارغة"));return;}FolderLayout.Folder created=folders.create(name,members);if(created==null||desktop.add(created.id,pos,page*capacity())<0){folders=new FolderLayout(oldFolders);toast(tr("Folder could not be created","تعذر إنشاء المجلد"));return;}page=pos/capacity();}
            else{folders.rename(folder.id,name);folder.setMembers(members);}
            if(!saveFolderState()){folders=new FolderLayout(oldFolders);desktop=new DesktopLayout(oldDesk);saveFolderState();return;}render();
        }).show();
    }
    private void openFolder(FolderLayout.Folder folder){
        ScrollView scroll=new ScrollView(this);LinearLayout content=col();pad(content,10,8,10,12);scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(folder.name).setView(scroll).setNegativeButton(tr("Close","إغلاق"),null).setNeutralButton(tr("Edit","تعديل"),(d,n)->folderNameDialog(folder,desktop.find(folder.id))).create();
        ArrayList<Entry> entries=new ArrayList<>();for(String id:folder.members()){Entry e=find(id);if(e!=null)entries.add(e);}if(entries.isEmpty()){TextView empty=txt(tr("No apps here yet. Tap Edit to add.","ما في تطبيقات هون بعد. اضغط تعديل."),13,MUTE,false);empty.setGravity(Gravity.CENTER);pad(empty,4,24,4,24);content.addView(empty,lp(-1,-2));}
        for(int i=0;i<entries.size();i+=3){LinearLayout row=row();for(int j=i;j<i+3;j++){if(j>=entries.size()){row.addView(new View(this),new LinearLayout.LayoutParams(0,dp(82),1));continue;}Entry e=entries.get(j);View v=tile(e,false);v.setOnClickListener(x->{dialog.dismiss();launch(e);});row.addView(v,new LinearLayout.LayoutParams(0,dp(Math.max(86,cfg.iconSize+22)),1));}content.addView(row,lp(-1,-2));}
        dialog.show();
    }
    private void removeShortcut(int slot){String id=desktop.get(slot);if(id==null)return;FolderLayout.Folder f=folders.get(id);if(f==null){desktop.remove(slot);saveDesktop();render();return;}
        new AlertDialog.Builder(this).setTitle(tr("Remove folder?","إزالة المجلد؟")).setMessage(tr("Removes only this group and its shortcuts. Your apps and data stay.","بيشيل هالمجلد واختصاراته بس، التطبيقات والبيانات بتضل.")).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Remove","إزالة"),(d,n)->{String oldF=folders.encode(),oldD=desktop.encode();desktop.remove(slot);folders.remove(id);if(!saveFolderState()){folders=new FolderLayout(oldF);desktop=new DesktopLayout(oldD);saveFolderState();}render();}).show();
    }
    private void wallpapers(){
        LinearLayout box=col();pad(box,16,8,16,8);String[] names={tr("Astra identity","هوية Astra"),tr("Midnight dunes","كثبان الليل"),tr("Jade silk","حرير أخضر"),tr("Blue orbit","مدار أزرق"),tr("Noir marble","رخام أسود")};
        boolean photo=PersonalBackdrop.file(this).isFile();String[] list=photo?Arrays.copyOf(names,6):names;if(photo)list[5]=tr("My saved photo","صورتي المحفوظة");
        Spinner picker=new Spinner(this);picker.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,list));picker.setSelection(Math.min(cfg.wallpaper,list.length-1));box.addView(picker,lp(-1,48));
        View sample=new View(this);box.addView(sample,lp(-1,230));SeekBar shade=new SeekBar(this);shade.setMax(75);shade.setProgress(cfg.wallpaperDim);shade.setContentDescription(tr("Wallpaper darkness","تعتيم الخلفية"));box.addView(txt(tr("Darkness","التعتيم"),12,MUTE,true),lp(-1,22));box.addView(shade,lp(-1,42));
        Runnable update=()->sample.setBackground(new PersonalBackdrop(cfg,picker.getSelectedItemPosition(),cfg.wallpaperFit,shade.getProgress(),picker.getSelectedItemPosition()==5?PersonalBackdrop.load(this):null));
        picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int pos,long id){update.run();}public void onNothingSelected(AdapterView<?> a){}});
        shade.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int n,boolean f){update.run();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});update.run();
        new AlertDialog.Builder(this).setTitle(tr("Wallpaper","الخلفية")).setView(box).setNeutralButton(tr("My photo","صورتي"),(d,n)->pickPhoto()).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Apply","تطبيق"),(d,n)->{prefs.edit().putInt("wallpaper_mode",picker.getSelectedItemPosition()).putInt("wallpaper_dim",shade.getProgress()).apply();readPrefs();render();}).show();
    }
    private void pickPhoto(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivityForResult(i,REQ_PHOTO);}catch(RuntimeException e){toast(tr("Image picker is unavailable","منتقي الصور غير متاح"));}}
    private void photoPreview(Bitmap photo){
        LinearLayout box=col();pad(box,12,6,12,4);Spinner fit=new Spinner(this);fit.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{tr("Crop to fill","ملء مع قص"),tr("Fit entire photo","احتواء كامل")}));fit.setSelection(cfg.wallpaperFit);box.addView(fit,lp(-1,48));View preview=new View(this);box.addView(preview,lp(-1,224));SeekBar shade=new SeekBar(this);shade.setMax(75);shade.setProgress(cfg.wallpaperDim);shade.setContentDescription(tr("Wallpaper darkness","تعتيم الخلفية"));box.addView(txt(tr("Darkness","التعتيم"),12,MUTE,true),lp(-1,22));box.addView(shade,lp(-1,42));
        Runnable update=()->preview.setBackground(new PersonalBackdrop(cfg,5,fit.getSelectedItemPosition(),shade.getProgress(),photo));fit.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int position,long id){update.run();}public void onNothingSelected(AdapterView<?> a){}});shade.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){update.run();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});update.run();
        new AlertDialog.Builder(this).setTitle(tr("Photo preview","معاينة الصورة")).setView(box).setMessage(tr("Private to Astra; your original photo and system wallpaper are unchanged.","الصورة تبقى محلياً داخل Astra، ولا تتغير صورتك الأصلية أو خلفية النظام.")).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Apply","تطبيق"),(dia,n)->{int f=fit.getSelectedItemPosition(),dim=shade.getProgress();new Thread(()->{try{PersonalBackdrop.save(this,photo);prefs.edit().putInt("wallpaper_mode",5).putInt("wallpaper_fit",f).putInt("wallpaper_dim",dim).apply();runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){readPrefs();render();}});}catch(Exception ex){runOnUiThread(()->toast(tr("Could not save photo","تعذر حفظ الصورة")));}}).start();}).show();
    }
    private void widgetPicker(int anchor){new AlertDialog.Builder(this).setTitle(tr("Choose a widget","اختار ويدجت")).setItems(new String[]{tr("Digital clock","ساعة رقمية"),tr("Minimal clock","ساعة مينيمال"),tr("Analog clock","ساعة عقارب"),tr("Android widgets from apps","ويدجت التطبيقات الحقيقية")},(d,n)->{if(n==3)beginNative(anchor);else{WidgetLayout.Item w=new WidgetLayout.Item(widgets.nextClockId(),WidgetLayout.CLOCK,-1,Math.min(2,columns),n==2?Math.min(2,cfg.rows):1,n,0,true);addWidget(w,anchor);}}).setNegativeButton(tr("Cancel","إلغاء"),null).show();}
    private boolean addWidget(WidgetLayout.Item item,int anchor){
        if(!widgets.add(item,anchor,desktop,columns,cfg.rows)){toast(tr("No room for that widget","ما في مساحة كافية للويدجت"));return false;}
        if(!saveWidgets()){widgets.remove(item.id);saveWidgets();return false;}page=item.anchor/capacity();drawer=false;editing=true;render();return true;
    }
    private int providerCols(int min){return WidgetLayout.spanForPixels(min,getResources().getDisplayMetrics().density,Math.max(38,cellWidth(false)));}
    private int rowDp(){int icon=LauncherConfig.fitIcon(cfg.iconSize,cellWidth(false));return LauncherConfig.rowHeight(0,cfg.rows,cfg.gap,icon,cfg.labels,cfg.labelSize)+Math.max(3,cfg.gap/2);}
    private int providerRows(int min){return WidgetLayout.spanForPixels(min,getResources().getDisplayMetrics().density,Math.max(45,rowDp()));}
    private int widgetCols(AppWidgetProviderInfo info){int span=providerCols(info.minWidth);if(Build.VERSION.SDK_INT>=31&&info.targetCellWidth>0)span=Math.max(span,info.targetCellWidth);return span;}
    private int widgetRows(AppWidgetProviderInfo info){int span=providerRows(info.minHeight);if(Build.VERSION.SDK_INT>=31&&info.targetCellHeight>0)span=Math.max(span,info.targetCellHeight);return span;}
    private Bundle widgetSizeOptions(int w,int h){Bundle b=new Bundle();b.putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,w*cellWidth(false));b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,w*cellWidth(false));b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,h*rowDp());b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,h*rowDp());return b;}
    private void beginNative(int anchor){
        cancelPending();
        try{pendingWidget=widgetHost.allocateAppWidgetId();pendingAnchor=anchor;if(!savePending()){cancelPending();toast(tr("Widget ID could not be saved","تعذر حفظ معرف الويدجت"));return;}Intent i=new Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget);try{startActivityForResult(i,REQ_PICK);}catch(ActivityNotFoundException|SecurityException e){providerPicker();}}catch(RuntimeException e){cancelPending();toast(tr("Android widget hosting is unavailable","استضافة ويدجت أندرويد غير متاحة"));}
    }
    private boolean savePending(){return prefs.edit().putInt("pending_widget",pendingWidget).putInt("pending_anchor",pendingAnchor).commit();}
    private void finishPending(){pendingWidget=-1;pendingAnchor=-1;savePending();}
    private void cancelPending(){if(pendingWidget>0&&(widgets==null||widgets.get(pendingWidget)==null)&&widgetHost!=null)try{widgetHost.deleteAppWidgetId(pendingWidget);}catch(RuntimeException ignored){}pendingWidget=-1;pendingAnchor=-1;savePending();}
    private void providerPicker(){
        List<AppWidgetProviderInfo> entries;
        try{entries=widgetManager.getInstalledProviders();}catch(RuntimeException ex){cancelPending();toast(tr("Could not list Android widgets","تعذر عرض ويدجت أندرويد"));return;}
        if(entries.isEmpty()){cancelPending();toast(tr("No installed Android widget providers","ما في تطبيقات ويدجت مثبتة"));return;}
        ArrayList<AppWidgetProviderInfo> providers=new ArrayList<>(entries);Collections.sort(providers,(x,y)->String.valueOf(x.loadLabel(getPackageManager())).compareToIgnoreCase(String.valueOf(y.loadLabel(getPackageManager()))));String[] labels=new String[providers.size()];for(int n=0;n<labels.length;n++)labels[n]=String.valueOf(providers.get(n).loadLabel(getPackageManager()))+"  ·  "+providers.get(n).provider.getPackageName();
        new AlertDialog.Builder(this).setTitle(tr("Installed Android widgets","ويدجت التطبيقات المثبتة")).setItems(labels,(d,n)->bindNative(providers.get(n).provider)).setNegativeButton(tr("Cancel","إلغاء"),(d,n)->cancelPending()).setOnCancelListener(d->cancelPending()).show();
    }
    private void bindNative(ComponentName provider){
        if(provider==null||pendingWidget<=0){cancelPending();return;}
        try{if(widgetManager.bindAppWidgetIdIfAllowed(pendingWidget,provider)){configureNative();return;}}catch(RuntimeException ignored){}
        Intent permission=new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget).putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,provider);
        try{startActivityForResult(permission,REQ_BIND);}catch(RuntimeException e){cancelPending();toast(tr("Android could not offer widget permission","أندرويد ما قدر يعرض إذن ربط الويدجت"));}
    }
    private void configureNative(){
        AppWidgetProviderInfo info=pendingWidget>0?widgetManager.getAppWidgetInfo(pendingWidget):null;
        if(info==null){cancelPending();toast(tr("Widget binding not verified","لم يتم ربط الويدجت"));return;}
        int cw=widgetCols(info),rh=widgetRows(info);if(cw>columns||rh>cfg.rows){cancelPending();toast(tr("Widget needs a larger grid; change rows or columns first","الويدجت بده شبكة أكبر، عدّل الصفوف أو الأعمدة أولاً"));return;}try{widgetManager.updateAppWidgetOptions(pendingWidget,widgetSizeOptions(cw,rh));}catch(RuntimeException ignored){}
        if(info.configure!=null){try{widgetHost.startAppWidgetConfigureActivityForResult(this,pendingWidget,0,REQ_CONFIG,null);}catch(RuntimeException e){cancelPending();toast(tr("Widget configuration could not open","تعذر فتح إعداد الويدجت"));}}else placeNative();
    }
    private void placeNative(){
        AppWidgetProviderInfo info=pendingWidget>0?widgetManager.getAppWidgetInfo(pendingWidget):null;if(info==null){cancelPending();return;}
        int w=widgetCols(info),h=widgetRows(info);if(w>columns||h>cfg.rows){cancelPending();toast(tr("Widget needs a larger grid; adjust rows or columns first","الويدجت بده شبكة أكبر، عدّل الصفوف أو الأعمدة أولاً"));return;}
        WidgetLayout.Item item=new WidgetLayout.Item(pendingWidget,WidgetLayout.ANDROID,-1,w,h,0,0,false);int pref=pendingAnchor;
        if(addWidget(item,pref))finishPending();else cancelPending();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==REQ_PHOTO){if(result==RESULT_OK&&data!=null&&data.getData()!=null){Uri uri=data.getData();new Thread(()->{try{Bitmap b=PersonalBackdrop.decode(this,uri);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())photoPreview(b);});}catch(Exception ex){runOnUiThread(()->toast(tr("Unable to open selected photo","تعذر فتح الصورة المختارة")));}}).start();}return;}
        if(request!=REQ_PICK&&request!=REQ_BIND&&request!=REQ_CONFIG)return;
        if(pendingWidget<=0)return;if(result!=RESULT_OK){cancelPending();return;}
        if(data!=null&&data.hasExtra(AppWidgetManager.EXTRA_APPWIDGET_ID)&&data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget)!=pendingWidget){cancelPending();toast(tr("Widget ID did not match","معرّف الويدجت غير مطابق"));return;}
        if(request==REQ_PICK){if(widgetManager.getAppWidgetInfo(pendingWidget)!=null)configureNative();else {ComponentName provider=data==null?null:data.getParcelableExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER);if(provider==null)providerPicker();else bindNative(provider);}}
        else if(request==REQ_BIND)configureNative();else placeNative();
    }
    private String widgetLabel(WidgetLayout.Item item){if(item.type==WidgetLayout.CLOCK)return clockStyles()[item.style];AppWidgetProviderInfo info=widgetManager.getAppWidgetInfo(item.id);return info==null?tr("Unavailable Android widget","ويدجت أندرويد غير متاح"):String.valueOf(info.loadLabel(getPackageManager()));}
    private FrameLayout widgetCell(WidgetLayout.Item item){
        FrameLayout frame=new FrameLayout(this);widgetSurfaces.add(frame);pad(frame,2,2,2,2);frame.setBackground(glass(20,1));View view;
        if(item.type==WidgetLayout.CLOCK)view=new ClockFace(this,cfg,item.style,item.color,item.date,false);
        else{
            AppWidgetProviderInfo info=widgetManager.getAppWidgetInfo(item.id);
            try{if(info==null)throw new IllegalStateException("provider unavailable");AppWidgetHostView real=widgetHost.createView(this,item.id,info);real.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r>l&&b>t&&(r-l!=or-ol||b-t!=ob-ot)){float d=getResources().getDisplayMetrics().density;int w=Math.max(1,Math.round((r-l)/d)),h=Math.max(1,Math.round((b-t)/d));try{real.updateAppWidgetSize(null,w,h,w,h);}catch(RuntimeException ignored){}}});view=real;}catch(RuntimeException ex){TextView warning=txt(tr("Widget unavailable","الويدجت غير متاح"),12,MUTE,true);warning.setGravity(Gravity.CENTER);view=warning;}
        }
        frame.addView(view,new FrameLayout.LayoutParams(-1,-1));
        if(editing){View layer=new View(this);layer.setBackground(cellBackground(false,true));frame.addView(layer,new FrameLayout.LayoutParams(-1,-1));layer.setContentDescription(tr("Move or edit widget","انقل أو عدّل الويدجت"));layer.setOnClickListener(v->widgetOptions(item.id));layer.setOnLongClickListener(v->{ClipData data=ClipData.newPlainText("Astra widget","");return frame.startDragAndDrop(data,new View.DragShadowBuilder(frame),new WidgetDrag(item.id),0);});TextView gear=action("⋯",()->widgetOptions(item.id),true);gear.setContentDescription(tr("Widget options","خيارات الويدجت"));FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(44),dp(38),Gravity.TOP|Gravity.END);frame.addView(gear,pos);}
        else if(item.type==WidgetLayout.CLOCK)frame.setOnLongClickListener(v->{editing=true;render();return true;});
        return frame;
    }
    private void manageWidgets(){ArrayList<WidgetLayout.Item> items=new ArrayList<>(widgets.all());if(items.isEmpty()){widgetPicker(page*capacity());return;}String[] labels=new String[items.size()+1];for(int i=0;i<items.size();i++){WidgetLayout.Item w=items.get(i);labels[i]=widgetLabel(w)+" · "+(w.anchor<0?tr("Not placed","غير موضوع"):tr("Page ","صفحة ")+(1+w.anchor/capacity()))+" · "+w.w+"×"+w.h;}labels[items.size()]=tr("+ Add widget","+ إضافة ويدجت");new AlertDialog.Builder(this).setTitle(tr("Desktop widgets","ويدجت سطح المكتب")).setItems(labels,(d,n)->{if(n==items.size())widgetPicker(page*capacity());else widgetOptions(items.get(n).id);}).show();}
    private void widgetOptions(int id){
        WidgetLayout.Item i=widgets.get(id);if(i==null)return;new AlertDialog.Builder(this).setTitle(widgetLabel(i)).setItems(new String[]{tr("Move to empty area","انقل لمساحة فارغة"),tr("Resize (grid cells)","غيّر الحجم بالخانات"),i.type==WidgetLayout.CLOCK?tr("Clock style & color","شكل ولون الساعة"):tr("Provider configuration","إعدادات الويدجت"),tr("Remove widget only","إزالة الويدجت فقط")},(d,n)->{if(n==0)widgetMove(i);else if(n==1)widgetResize(i);else if(n==2){if(i.type==WidgetLayout.CLOCK)clockOptions(i);else reconfigure(i);}else new AlertDialog.Builder(this).setTitle(tr("Remove this widget?","إزالة هالويدجت؟")).setMessage(tr("Only its launcher placement and host registration are deleted, not the app or its data.","ينحذف مكان الويدجت وتسجيله هون فقط، مو تطبيقه ولا بياناته.")).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Remove","إزالة"),(dd,nn)->{String before=widgets.encode();if(widgets.remove(id)){if(!saveWidgets()){widgets=new WidgetLayout(before);saveWidgets();return;}if(i.type==WidgetLayout.ANDROID)try{widgetHost.deleteAppWidgetId(id);}catch(RuntimeException ignored){}render();}}).show();}).show();
    }
    private void widgetMove(WidgetLayout.Item i){ArrayList<Integer> slots=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();int limit=Math.min(DesktopLayout.MAX_SLOTS,(homePages()+1)*capacity());for(int n=0;n<limit;n++)if(widgets.fits(i.id,n,i.w,i.h,desktop,columns,cfg.rows)){slots.add(n);labels.add(tr("Page ","صفحة ")+(n/capacity()+1)+tr(" · slot "," · خانة ")+(n%capacity()+1));}
        if(slots.isEmpty()){toast(tr("No empty rectangle for this widget","ما في مستطيل فارغ مناسب للويدجت"));return;}new AlertDialog.Builder(this).setTitle(tr("Move widget","نقل الويدجت")).setItems(labels.toArray(new String[0]),(d,n)->{if(widgets.move(i.id,slots.get(n),desktop,columns,cfg.rows)){page=i.anchor/capacity();editing=true;saveWidgets();render();}}).show();}
    private void widgetResize(WidgetLayout.Item item){
        int minW=1,minH=1,maxW=columns,maxH=cfg.rows;
        if(item.type==WidgetLayout.ANDROID){AppWidgetProviderInfo i=widgetManager.getAppWidgetInfo(item.id);if(i==null){toast(tr("Widget unavailable","الويدجت غير متاح"));return;}if((i.resizeMode&AppWidgetProviderInfo.RESIZE_HORIZONTAL)==0)minW=maxW=item.w;else minW=Math.min(item.w,providerCols(i.minResizeWidth>0?i.minResizeWidth:i.minWidth));if((i.resizeMode&AppWidgetProviderInfo.RESIZE_VERTICAL)==0)minH=maxH=item.h;else minH=Math.min(item.h,providerRows(i.minResizeHeight>0?i.minResizeHeight:i.minHeight));}
        LinearLayout box=row();pad(box,12,8,12,6);LinearLayout width=col(),height=col();width.addView(txt(tr("Width / columns","العرض / الأعمدة"),12,MUTE,true),lp(-1,-2));height.addView(txt(tr("Height / rows","الارتفاع / الصفوف"),12,MUTE,true),lp(-1,-2));NumberPicker w=new NumberPicker(this),h=new NumberPicker(this);w.setMinValue(minW);w.setMaxValue(maxW);w.setValue(Math.max(minW,Math.min(item.w,maxW)));h.setMinValue(minH);h.setMaxValue(maxH);h.setValue(Math.max(minH,Math.min(item.h,maxH)));width.addView(w,lp(-1,136));height.addView(h,lp(-1,136));box.addView(width,new LinearLayout.LayoutParams(0,-2,1));box.addView(height,new LinearLayout.LayoutParams(0,-2,1));
        new AlertDialog.Builder(this).setTitle(tr("Resize widget","حجم الويدجت")).setView(box).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Apply","تطبيق"),(d,n)->{w.clearFocus();h.clearFocus();if(widgets.resize(item.id,w.getValue(),h.getValue(),desktop,columns,cfg.rows)){page=item.anchor/capacity();editing=true;saveWidgets();render();}else toast(tr("Not enough empty space","ما في مساحة فارغة كافية"));}).show();
    }
    private void clockOptions(WidgetLayout.Item i){LinearLayout box=col();pad(box,14,6,14,8);Spinner style=new Spinner(this),color=new Spinner(this);style.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,clockStyles()));style.setSelection(i.style);color.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,colors()));color.setSelection(i.color);box.addView(style,lp(-1,48));box.addView(color,lp(-1,48));Switch date=new Switch(this);date.setText(tr("Show date","إظهار التاريخ"));date.setChecked(i.date);box.addView(date,lp(-1,48));new AlertDialog.Builder(this).setTitle(tr("Clock widget style","مظهر ويدجت الساعة")).setView(box).setNegativeButton(tr("Cancel","إلغاء"),null).setPositiveButton(tr("Apply","تطبيق"),(d,n)->{i.style=style.getSelectedItemPosition();i.color=color.getSelectedItemPosition();i.date=date.isChecked();saveWidgets();render();}).show();}
    private void reconfigure(WidgetLayout.Item i){AppWidgetProviderInfo info=widgetManager.getAppWidgetInfo(i.id);if(info==null||info.configure==null){toast(tr("Provider has no configuration action","الويدجت ما عنده إعدادات إضافية"));return;}try{widgetHost.startAppWidgetConfigureActivityForResult(this,i.id,0,REQ_RECONFIG,null);}catch(RuntimeException ex){toast(tr("Widget configuration unavailable","إعداد الويدجت غير متاح"));}}
    /** Exact cell layout, supports multi-cell widget rectangles and RTL without overlapping shortcuts. */
    private class WorkspaceGrid extends ViewGroup{
        int rowPx;WorkspaceGrid(Context c,int row){super(c);rowPx=row;setClipChildren(true);}
        void setRowHeight(int row){if(row>0&&row!=rowPx){rowPx=row;requestLayout();}}
        void addSlot(View v,int slot,int w,int h){v.setTag(new int[]{slot,w,h});addView(v,new ViewGroup.LayoutParams(-1,-1));}
        @Override protected void onMeasure(int widthSpec,int heightSpec){int width=MeasureSpec.getSize(widthSpec),height=rowPx*cfg.rows;setMeasuredDimension(width,height);for(int n=0;n<getChildCount();n++){View v=getChildAt(n);int[] a=(int[])v.getTag();int col=a[0]%columns;int left=width*col/columns,right=width*(col+a[1])/columns;v.measure(MeasureSpec.makeMeasureSpec(Math.max(1,right-left),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(rowPx*a[2],MeasureSpec.EXACTLY));}}
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){int width=r-l;for(int n=0;n<getChildCount();n++){View v=getChildAt(n);int[] a=(int[])v.getTag();int col=a[0]%columns,row=a[0]/columns;int left=arabic?width*(columns-col-a[1])/columns:width*col/columns;int right=arabic?width*(columns-col)/columns:width*(col+a[1])/columns;v.layout(left,row*rowPx,right,(row+a[2])*rowPx);}}
    }
    @Override public void onBackPressed(){if(drawer){home();return;}if(editing){editing=false;render();return;}if(!isHome())super.onBackPressed();}
    private static final class WidgetDrag{final int id;WidgetDrag(int id){this.id=id;}}
    private static final class DragToken{final int slot;DragToken(int s){slot=s;}}
    private static final class Entry{final ComponentName comp;final String id,label;final ResolveInfo resolve;Entry(ComponentName c,String l,ResolveInfo r){comp=c;id=c.flattenToString();label=l;resolve=r;}}
    private class GridAdapter extends BaseAdapter{public int getCount(){return visible.size();}public Object getItem(int i){return visible.get(i);}public long getItemId(int i){return i;}public View getView(int i,View old,ViewGroup parent){View v=tile(visible.get(i),false);if(cellHeight>0)v.setLayoutParams(new AbsListView.LayoutParams(-1,cellHeight));return v;}}
    private class Arc extends View{final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int level=-1;Arc(Context c){super(c);}protected void onDraw(Canvas canvas){float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-dp(4);p.setStrokeWidth(dp(3.4f));p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0x29ffffff);canvas.drawCircle(x,y,r,p);if(level>=0){p.setColor(accent);canvas.drawArc(x-r,y-r,x+r,y+r,-90,level*3.6f,false,p);}p.setStyle(Paint.Style.FILL);p.setColor(WHITE);float z=dp(3);canvas.drawRoundRect(x-z*2,y-z*3,x+z*2,y+z*3,z,z,p);canvas.drawRoundRect(x-z,y-z*4,x+z,y-z*2,z/2,z/2,p);p.setColor(0xff202530);canvas.drawRoundRect(x-z*1.3f,y-z*2,x+z*1.3f,y+z*2,z/2,z/2,p);p.setColor(accent);canvas.drawRect(x-z,y+z*(2-4f*Math.max(0,level)/100f),x+z,y+z*2,p);}}
    private class Magnify extends View{final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);Magnify(Context c){super(c);}protected void onDraw(Canvas g){float x=getWidth()*.43f,y=getHeight()*.43f,r=getWidth()*.27f;p.setColor(MUTE);p.setStrokeWidth(dp(1.7f));p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);g.drawCircle(x,y,r,p);g.drawLine(x+r*.72f,y+r*.72f,getWidth()*.87f,getHeight()*.87f,p);}}
    private class DotGrid extends View{Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int color;DotGrid(Context c,int cc){super(c);color=cc;}protected void onDraw(Canvas g){p.setColor(color);float d=Math.min(getWidth(),getHeight())/3.7f;float x=(getWidth()-2*d)/2,y=(getHeight()-2*d)/2;for(int r=0;r<3;r++)for(int c=0;c<3;c++)g.drawCircle(x+c*d,y+r*d,d*.24f,p);}}
}
