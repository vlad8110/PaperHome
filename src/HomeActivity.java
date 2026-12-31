package dev.vlad.paperhome;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.time.*;
import static dev.vlad.paperhome.PaperLayout.*;

public final class HomeActivity extends Activity {
    private static HomeActivity front;
    private FrameLayout root;
    private PaperAgenda agenda;
    private TasksWidget tasks;
    private static final String HEADER_POSITION="headerPosition";
    private InkTime clock;
    private InkDate date;
    private float scale;
    private InkBattery battery;
    private int panelAnchor, width;
    private boolean started;
    private Dialog dialog;
    private AppDrawer drawer;
    private final Tile[] shortcuts=TILES.toArray(Tile[]::new);
    private PaperSwipe panel;
    private int tileHeight;
    private Tile pending;
    private View prompt;
    private GestureDetector gestures;
    private final BroadcastReceiver ticks = new BroadcastReceiver() {
        @Override public void onReceive(Context context,Intent i) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) {
                int level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
                int total=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);
                int status=i.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN);
                battery.update(batteryPercent(level,total),status==BatteryManager.BATTERY_STATUS_CHARGING);
                return;
            }
            updateClock();
            if (Intent.ACTION_USER_PRESENT.equals(i.getAction()) || Intent.ACTION_TIME_CHANGED.equals(i.getAction()) || Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction()))
                refreshPanels();
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        scale=getResources().getDisplayMetrics().density;
        root=new FrameLayout(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        setContentView(root);
        agenda=new PaperAgenda(this,root);
        tasks=new TasksWidget(this);
        build();
        gestures=new GestureDetector(this,new GestureDetector.SimpleOnGestureListener(){
            @Override public boolean onDown(MotionEvent e) {return true;}
            @Override public boolean onFling(MotionEvent start,MotionEvent end,float vx,float vy) {
                if(start==null) return false;
                float dx=(end.getX()-start.getX())/scale,dy=(end.getY()-start.getY())/scale;
                if(swipeUp(dx,dy)) apps();
                else if(horizontal(dx,dy,end.getEventTime()-start.getEventTime())) {
                    if(dx>0) widgetOptions();
                    else launch(new Tile("Quick Memo","com.viwoods.memo"));
                }
                return true;
            }
        });
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this::close);
    }
    private boolean trackingPull;
    private float startX,startY;

    // Decide on release, independently of fling speed. Cancel the pressed
    // child before consuming the gesture so a shortcut cannot launch as well.
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                startX=event.getRawX();
                startY=event.getRawY();
                trackingPull=event.getToolType(0)==MotionEvent.TOOL_TYPE_FINGER
                        && (drawer!=null ? drawer.atTop()
                                : !agenda.inTaskList((int)startX,(int)startY));
            }
            case MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> trackingPull=false;
            case MotionEvent.ACTION_UP -> {
                boolean pull=trackingPull && PaperLayout.refresh((event.getRawX()-startX)/scale,
                        (event.getRawY()-startY)/scale);
                trackingPull=false;
                if(pull) {
                    MotionEvent cancel=MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    try { super.dispatchTouchEvent(cancel); }
                    finally { cancel.recycle(); }
                    if(drawer!=null || pending!=null) closeDrawer();
                    else if(focused()) EinkRefresh.request(getWindow().getDecorView());
                    return true;
                }
            }
        }
        return super.dispatchTouchEvent(event);
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        if(drawer!=null || pending!=null) return true;
        return gestures.onTouchEvent(event) || super.onTouchEvent(event);
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if(focused) {
            var c=getWindow().getInsetsController();
            if(c!=null) {
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                c.hide(WindowInsets.Type.systemBars());
            }
        }
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); close(); }
    @Override protected void onStart() {
        super.onStart();
        started=true;
        IntentFilter f=new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_USER_PRESENT);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(ticks,f,RECEIVER_NOT_EXPORTED);
        updateClock();
        refreshPanels();
    }
    @Override protected void onResume() {
        super.onResume();
        front=this;
        if(started && pending==null && drawer==null && !agenda.visible()) refreshPanels();
    }
    @Override protected void onPause() { if(front==this) front=null; super.onPause(); }
    @Override protected void onStop() {
        started=false;
        closeDrawer();
        unregisterReceiver(ticks);
        agenda.hide();
        super.onStop();
    }
    @Override protected void onDestroy() { close(); super.onDestroy(); }
    static boolean focused() {
        return front!=null && front.hasWindowFocus() && !front.isFinishing();
    }
    static boolean openAppsIfFocused() {
        if(!focused())return false;
        front.apps();
        return true;
    }
    private int dp(float n) { return Math.round(n*scale); }
    private void updateClock() {
        String time=android.text.format.DateFormat.getTimeFormat(this).format(new java.util.Date());
        clock.update(time);
        date.update(LocalDate.now());
    }
    private void refreshPanels() {
        if(!started || pending!=null || drawer!=null)return;
        agenda.hide();
        agenda.show(width,panelAnchor,()->launch(CALENDAR),this::apps,
                    ()->launch(new Tile("Tasks",TasksWidget.PACKAGE)));
    }
    private void place(View v,int x,int y,int w,int h) {
        var p=new FrameLayout.LayoutParams(w,h,Gravity.TOP|Gravity.LEFT);
        p.leftMargin=x;p.topMargin=y;
        root.addView(v,p);
    }
    private void build() {
        Rect screen=getWindowManager().getCurrentWindowMetrics().getBounds();
        int w=screen.width(), h=screen.height(), hd=Math.round(h/scale);
        width=w-dp(112);
        battery=new InkBattery(this);
        clock=new InkTime(this);
        date=new InkDate(this);
        clock.setOnClickListener(v->launch(new Tile("Clock","com.android.deskclock")));
        date.setOnClickListener(v->launch(new Tile("Calendar","com.google.android.calendar")));
        // Align the time to the left panel and stack date and charge on the right.
        int band=Math.min(w-dp(32),dp(800));
        int start=(w-band)/2;
        int details=start+Math.round(band*.60f);
        int column=Math.round(band*.375f);
        int center=dp(headerCenter(hd,NavPrefs.get(this).getInt(HEADER_POSITION,1)));
        int height=Math.min(dp(192),2*center);
        place(clock,start,center-height/2,Math.round(band*.5375f),height);
        place(date,details,center-dp(76),column,dp(100));
        place(battery,details,center+dp(24),column,dp(48));
        int row=rowHeight(Math.round(w/scale),hd);
        int gridTop=dp(top(hd,row));
        panelAnchor=gridTop;
        panel=new PaperSwipe(this,this::apps);
        tileHeight=row;
        var prefs=NavPrefs.get(this);
        for(int i=0;i<shortcuts.length;i++) {
            String key="slot."+i;
            String pkg=prefs.getString(key,null);
            if(pkg!=null)shortcuts[i]=savedTile(prefs.getString(key+".name",pkg),pkg,
                    prefs.getString(key+".activity",""));
        }
        PaperIcons icons=new PaperIcons(this);
        for(int r=0;r<3;r++){
            LinearLayout line=new LinearLayout(this);
            for(int j=0;j<7;j++)
                line.addView(tile(r*7+j,icons),new LinearLayout.LayoutParams(0,-1,1));
            panel.addView(line,-1,dp(row));
        }
        place(panel,dp(56),gridTop,width,dp(row*3));
        place(new Corner(true),w-dp(50.5f),h-dp(139),dp(48),dp(48));
        place(new Corner(false),w-dp(50.5f),h-dp(89),dp(48),dp(48));
    }

    private final class Corner extends View {
        private final boolean search;
        private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        Corner(boolean isSearch) {
            super(HomeActivity.this);
            search=isSearch;
            setContentDescription(search?"Search apps":"Home settings");
            setFocusable(true);
            setOnClickListener(v->{if(search) openDrawer(true);else options();});
        }
        @Override protected void onDraw(Canvas c) {
            c.translate(getWidth()/2f,getHeight()/2f);
            c.scale(scale,scale);
            pen.setColor(Color.BLACK);
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeWidth(1.6f);
            if(search) {
                c.drawCircle(-1.6f,-1.6f,6.7f,pen);
                c.drawLine(3.2f,3.2f,8,8,pen);
            } else {
                c.drawCircle(0,0,8.4f,pen);
                pen.setStyle(Paint.Style.FILL);
                for(int i=-1;i<2;i++)c.drawCircle(i*3.6f,0,1,pen);
            }
        }
    }
    private void apps() { openDrawer(false); }
    private void openDrawer(boolean search) {
        if(drawer!=null || pending!=null || !started)return;
        // All Apps is a page in this window. Keep the bound widget and scroll
        // position until the activity actually stops, with no hidden hit targets.
        for(int i=0;i<root.getChildCount();i++) root.getChildAt(i).setVisibility(View.INVISIBLE);
        drawer=new AppDrawer(this,this::closeDrawer);
        root.addView(drawer,-1,-1);
        drawer.load(search);
    }
    private void releaseDrawer() {
        drawer.dismiss();
        root.removeView(drawer);
        drawer=null;
    }
    void chooseSlot(AppIndex.Entry app) {
        releaseDrawer();
        pending=new Tile(app.label(),app.pkg(),app.activity());
        panel.setVisibility(View.VISIBLE);
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.WHITE);
        TextView hint=new TextView(this);
        hint.setTextColor(Color.BLACK);
        hint.setTextSize(20);
        hint.setMaxLines(2);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        boolean swap=java.util.Arrays.stream(shortcuts).anyMatch(pending::matches);
        hint.setText((swap?"Tap an icon to swap with ":"Tap an icon to replace it with ")+app.label());
        bar.setAccessibilityPaneTitle(hint.getText());
        bar.addView(hint,new LinearLayout.LayoutParams(0,-2,1));
        Button cancel=new Button(this);
        cancel.setText("Cancel");
        cancel.setOnClickListener(v->closeDrawer());
        bar.addView(cancel,dp(112),dp(56));
        prompt=bar;
        place(bar,dp(56),panelAnchor-dp(86),width,dp(76));
    }
    private void selectSlot(int index) {
        if(pending==null) {
            Tile tile=shortcuts[index];
            if(tile.equals(MAIL) && getPackageManager().getLaunchIntentForPackage(tile.pkg())==null) {
                dialog=new AlertDialog.Builder(this).setTitle("Viwoods Mail is unavailable")
                    .setMessage("To use another mail app, open All Apps, press and hold the app, then tap the Mail slot.")
                    .setPositiveButton("All Apps",(d,i)->apps()).setNegativeButton("Cancel",null).show();
            } else launch(tile);
            return;
        }
        int from=placeApp(shortcuts,pending,index);
        var edit=NavPrefs.get(this).edit();
        PaperIcons icons=new PaperIcons(this);
        updateSlot(index,icons,edit);
        if(from>=0 && from!=index)updateSlot(from,icons,edit);
        edit.apply();
        closeDrawer();
    }
    private void updateSlot(int index,PaperIcons icons,SharedPreferences.Editor edit) {
        Tile app=shortcuts[index];
        String key="slot."+index;
        edit.putString(key,app.pkg()).putString(key+".name",app.name())
                .putString(key+".activity",app.activity());
        LinearLayout line=(LinearLayout)panel.getChildAt(index/7);
        int column=index%7;
        var params=line.getChildAt(column).getLayoutParams();
        line.removeViewAt(column);
        line.addView(tile(index,icons),column,params);
    }
    private void closeDrawer() {
        if(drawer==null && pending==null)return;
        if(drawer!=null)releaseDrawer();
        if(pending!=null) {
            root.removeView(prompt);
            prompt=null;
            pending=null;
        }
        for(int i=0;i<root.getChildCount();i++) root.getChildAt(i).setVisibility(View.VISIBLE);
        if(started && !agenda.reveal()) refreshPanels();
    }
    private void launch(Tile item) {
        String pkg=item.pkg();
        Intent i;
        if(!item.activity().isEmpty()) i=Intent.makeMainActivity(new ComponentName(pkg,item.activity()));
        else if(SETTINGS.pkg().equals(pkg)) i=new Intent().setClassName(pkg,"com.android.settings.Settings");
        else i=getPackageManager().getLaunchIntentForPackage(pkg);
        if(i!=null) {
            try {
                startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
                return;
            } catch(ActivityNotFoundException|SecurityException ignored) {}
        }
        Toast.makeText(this,item.name()+" is unavailable",Toast.LENGTH_SHORT).show();
    }
    private View tile(int index,PaperIcons icons) {
        Tile item=shortcuts[index];
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setContentDescription(item.name());
        box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        box.setFocusable(true);
        box.setOnClickListener(v->selectSlot(index));
        StateListDrawable feedback=new StateListDrawable();
        feedback.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(0xffcccccc));
        feedback.addState(new int[]{android.R.attr.state_focused},new ColorDrawable(0xffeeeeee));
        box.setBackground(feedback);
        ImageView icon=new ImageView(this);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int side=dp(Math.min(50,tileHeight-36));
        try {
            icons.apply(icon,item.pkg(),side);
        } catch (PackageManager.NameNotFoundException missing) { icon.setImageResource(android.R.drawable.ic_delete); }
        box.addView(icon,side,side);
        TextView name=new TextView(this);
        name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        name.setText(item.name());
        name.setTextColor(Color.BLACK);
        name.setGravity(Gravity.CENTER);
        name.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        name.setAutoSizeTextTypeUniformWithConfiguration(12,17,1,TypedValue.COMPLEX_UNIT_SP);
        name.setMaxLines(2);
        box.addView(name,-1,dp(34));
        return box;
    }
    private void close() {
        closeDrawer();
        if(dialog!=null) {dialog.dismiss();dialog=null;}
    }
    private void options() {
        close();
        dialog=new AlertDialog.Builder(this).setTitle("Paper Home")
            .setItems(new String[]{"Home icon pack","Widgets","Wireless debugging","Gesture accessibility","Default Home","Android settings","Header position"},(d,i)->{
                switch(i) {
                    case 0 -> icons();
                    case 1 -> widgetOptions();
                    case 2 -> WirelessDebug.openSettings(this);
                    case 3 -> startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    case 4 -> startActivity(new Intent(android.provider.Settings.ACTION_HOME_SETTINGS));
                    case 5 -> launch(SETTINGS);
                    case 6 -> headerPosition();
                }
            }).show();
    }
    private void headerPosition() {
        var prefs=NavPrefs.get(this);
        dialog=new AlertDialog.Builder(this).setTitle("Header position · Tall screens")
            .setSingleChoiceItems(new String[]{"Higher","Standard","Lower"},
                prefs.getInt(HEADER_POSITION,1),(d,i)->{
                    prefs.edit().putInt(HEADER_POSITION,i).apply();
                    close();
                    recreate();
                }).show();
    }
    private void icons() {
        var prefs=NavPrefs.get(this);
        dialog=new AlertDialog.Builder(this).setTitle("Home icon pack").setSingleChoiceItems(
            new String[]{"Ink","Outline","Original","Obsidian Colors","Rings"},PaperIcons.selected(this),(d,i)->{
                prefs.edit().putInt(PaperIcons.PREF,i).apply();
                close();recreate();
            }).show();
    }
    void widgetOptions() {
        close();
        boolean cal=checkSelfPermission(android.Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED;
        dialog=new AlertDialog.Builder(this).setTitle("Home widgets")
            .setItems(new String[]{tasks.configured()?"Change Tasks list":"Add Google Tasks",
                cal?"Upcoming account":"Allow Calendar access","Add Google account","Calendar permissions"},(d,i)->{
                switch(i) {
                    case 0 -> {
                        if(getPackageManager().getLaunchIntentForPackage(TasksWidget.PACKAGE)==null) {
                            dialog=new AlertDialog.Builder(this).setTitle("Google Tasks required")
                                .setMessage("Install Google Tasks and select your account there. Then return to Widgets and choose Add Google Tasks.")
                                .setPositiveButton("OK",null).show();
                        } else tasks.add(this);
                    }
                    case 1 -> {
                        if(cal) agenda.googleAccounts(this::chooseAccount);
                        else requestPermissions(new String[]{android.Manifest.permission.READ_CALENDAR},71);
                    }
                    case 2 -> addGoogleAccount();
                    case 3 -> startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:"+getPackageName())));
                }
            }).show();
    }
    private void addGoogleAccount() {
        dialog=new AlertDialog.Builder(this).setTitle("Add Google account")
            .setMessage("Android adds this account to this device. Other Google apps can use it too. "
                    +"If you’re already signed in, use Upcoming account and the Google Tasks list picker in Widgets.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Continue",(d,i)->{
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_ADD_ACCOUNT)
                            .putExtra(android.provider.Settings.EXTRA_ACCOUNT_TYPES,new String[]{PaperAgenda.GOOGLE}));
                } catch(ActivityNotFoundException | SecurityException unavailable) {
                    Toast.makeText(this,"Add a Google account in Android settings if supported",Toast.LENGTH_LONG).show();
                }
            }).show();
    }
    private void chooseAccount(java.util.List<String> accounts) {
        if(front!=this || isFinishing() || isDestroyed() || (dialog!=null && dialog.isShowing()))return;
        if(accounts==null) {
            Toast.makeText(this,"Cannot read calendars. Check Calendar permissions.",Toast.LENGTH_LONG).show();
            return;
        }
        var prefs=NavPrefs.get(this);
        String selected=prefs.getString(PaperAgenda.ACCOUNT,null);
        String[] labels=new String[accounts.size()+1];
        labels[0]="All visible calendars";
        for(int i=0;i<accounts.size();i++)labels[i+1]=accounts.get(i);
        String title=accounts.isEmpty()?"No visible Google calendars. Check sync in Calendar.":"Upcoming account";
        int checked=0;
        if(selected!=null) {
            int index=accounts.indexOf(selected);
            checked=index<0?-1:index+1;
        }
        dialog=new AlertDialog.Builder(this).setTitle(title)
            .setSingleChoiceItems(labels,checked,(d,i)->{
                prefs.edit().putString(PaperAgenda.ACCOUNT,i==0?null:accounts.get(i-1)).apply();
                d.dismiss();
                refreshPanels();
            }).setNegativeButton("Cancel",null).show();
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==71) refreshPanels();
    }
    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        tasks.result(this,code,result);
        refreshPanels();
    }
}
