package dev.vlad.paperhome;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.*;
import android.os.*;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Instances;
import android.provider.CalendarContract.Calendars;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.time.ZoneId;
import java.util.Date;
import java.util.concurrent.*;

/** The five-event Calendar Wave view, bound only while the Home grid is visible. */
final class PaperAgenda {
    static final String PREF = "paperAgenda";
    static final String ACCOUNT = "upcomingAccount", GOOGLE = "com.google";

    // Use only calendars exposed by the current Android profile. No account
    // permission, authentication token or network client is needed.
    void googleAccounts(java.util.function.Consumer<java.util.List<String>> show) {
        worker.execute(()->{
            var accounts=new java.util.TreeSet<String>();
            try(Cursor c=bar.getContentResolver().query(Calendars.CONTENT_URI,
                    new String[]{Calendars.ACCOUNT_NAME},Calendars.ACCOUNT_TYPE+"=? AND "+Calendars.VISIBLE+"=1",
                    new String[]{GOOGLE},null)) {
                if(c==null) { main.post(()->show.accept(null)); return; }
                while(c.moveToNext()) {
                    String name=c.getString(0);
                    if(name!=null && !name.isBlank())accounts.add(name);
                }
                main.post(()->show.accept(java.util.List.copyOf(accounts)));
            } catch(RuntimeException unavailable) {
                main.post(()->show.accept(null));
            }
        });
    }
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final HomeActivity bar;
    private final FrameLayout root;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable refresh = this::load;
    private final ContentObserver observer = new ContentObserver(main) {
        @Override public void onChange(boolean self) {
            if (panel != null) {
                main.removeCallbacks(refresh);
                main.postDelayed(refresh,350);
            }
        }
    };
    private LinearLayout panel, calendar;
    private TasksWidget tasks;
    private CancellationSignal pending;
    private boolean watching;
    private int rowHeight;
    private float density;

    PaperAgenda(HomeActivity service, FrameLayout windows) {
        bar = service;
        root = windows;
    }

    private boolean calendarAllowed() {
        return bar.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED;
    }

    private View taskList;
    private final Rect taskBounds=new Rect();

    boolean inTaskList(int x,int y) {
        return taskList!=null && taskList.getGlobalVisibleRect(taskBounds) && taskBounds.contains(x,y);
    }

    boolean visible(){ return panel!=null; }

    boolean reveal() {
        if(panel==null || (calendar!=null)!=calendarAllowed())return false;
        if(calendar==null)return true;
        // A date or time-zone change may have happened with the grid covered.
        main.removeCallbacks(refresh);
        load();
        return true;
    }
    void hide() {
        main.removeCallbacks(refresh);
        if (pending != null) pending.cancel();
        pending = null;
        if (watching) bar.getContentResolver().unregisterContentObserver(observer);
        watching = false;
        if (tasks!=null) tasks.stop();
        if (panel != null && panel.getParent()!=null) root.removeView(panel);
        tasks=null;
        taskList=null;
        calendar=null;
        panel = null;
    }

    private int dp(int value) { return Math.round(value*density); }

    void show(int width, int gridTop, Runnable open, Runnable apps, Runnable openTasks) {
        if (panel != null || !NavPrefs.get(bar).getBoolean(PREF,true)) return;
        boolean showCalendar=calendarAllowed();
        if(!showCalendar && !new TasksWidget(bar).configured())return;
        density = bar.getResources().getDisplayMetrics().density;
        width=dp(PaperLayout.widgetWidth(Math.round(width/density)));
        rowHeight=dp(PaperLayout.widgetRow(Math.round(gridTop/density)));
        if (rowHeight < dp(48)) return;
        panel = new LinearLayout(bar);
        panel.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        panel.setBackgroundColor(Color.WHITE);
        LinearLayout left=column();
        if(showCalendar) {
            header(left,"Upcoming","Add event",open,this::addEvent,null,apps);
            calendar = new PaperSwipe(bar,apps);
            calendar.setFocusable(true);
            calendar.setOnClickListener(v -> open.run());
            calendar.setAccessibilityPaneTitle("Upcoming");
            left.addView(calendar,-1,5*rowHeight-dp(1));
        } else {
            // Google Tasks has its own widget permission and account selection.
            TextView setup=text("Set up Upcoming",WidgetText.HEADING,true);
            setup.setOnClickListener(v->bar.widgetOptions());
            left.addView(setup,-1,rowHeight);
        }
        panel.addView(left,new LinearLayout.LayoutParams(0,-1,1));
        attachTasks(width,openTasks,apps);
        int height = rowHeight*6;
        var params = new FrameLayout.LayoutParams(width,height,Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        params.topMargin = dp(PaperLayout.widgetTop(Math.round(gridTop/density),Math.round(height/density)));
        try {
            root.addView(panel,params);
            if(!showCalendar)return;
            bar.getContentResolver().registerContentObserver(CalendarContract.CONTENT_URI,true,observer);
            watching = true;
            load();
        } catch (SecurityException | IllegalStateException | WindowManager.BadTokenException
                | WindowManager.InvalidDisplayException unavailable) {
            hide();
        }
    }

    private void header(LinearLayout parent,String title,String action,
                        Runnable open,Runnable add,Runnable pickList,Runnable apps) {
        PaperSwipe row=new PaperSwipe(bar,apps);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView heading=text(title,WidgetText.HEADING,true);
        heading.setAccessibilityHeading(true);
        heading.setOnClickListener(v->open.run());
        if(pickList==null) {
            row.addView(heading,new LinearLayout.LayoutParams(0,-1,1));
        } else {
            heading.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);
            heading.setTextSize(WidgetText.HEADING);
            row.addView(heading,-2,-1);
            row.addView(button(R.drawable.pick_list,"Choose task list",pickList),dp(48),-1);
            View space=new View(bar);
            space.setOnClickListener(v->open.run());
            space.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(space,new LinearLayout.LayoutParams(0,-1,1));
        }
        row.addView(button(R.drawable.add_item,action,add),dp(48),-1);
        // Borrow the extra two dp from the header so the list rows stay aligned.
        int stroke=Math.min(dp(3),rowHeight+dp(1)-dp(48));
        parent.addView(row,-1,rowHeight+dp(1)-stroke);
        View rule=new View(bar);
        rule.setBackgroundColor(Color.BLACK);
        parent.addView(rule,-1,stroke);
    }

    private ImageButton button(int icon,String label,Runnable action) {
        ImageButton button=new ImageButton(bar);
        button.setImageResource(icon);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setBackgroundResource(android.R.drawable.list_selector_background);
        button.setPadding(0,0,0,0);
        button.setContentDescription(label);
        button.setOnClickListener(v->action.run());
        return button;
    }

    private void addEvent() {
        editor(new Intent(Intent.ACTION_INSERT)
                .setDataAndType(CalendarContract.Events.CONTENT_URI,"vnd.android.cursor.dir/event")
                .setPackage("com.google.android.calendar"),"Calendar");
    }

    private void addTask() {
        if(tasks!=null && tasks.openComposer())return;
        editor(new Intent(TasksWidget.PACKAGE+".AddTask").setPackage(TasksWidget.PACKAGE),"Tasks");
    }

    private void editor(Intent intent,String label) {
        try {
            bar.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch(ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(bar,label+" editor unavailable",Toast.LENGTH_SHORT).show();
        }
    }

    private void attachTasks(int width, Runnable open,Runnable apps) {
        try {
            TasksWidget source = new TasksWidget(bar);
            if (!source.configured()) return;
            tasks=source;
            int gap = dp(PaperLayout.WIDGET_GAP);
            var widget=source.create(Math.round((width-gap)/(2*density)),Math.round(5*rowHeight/density)-1,rowHeight-dp(1));
            if (widget==null) { tasks.stop(); tasks=null; return; }
            LinearLayout right=column();
            header(right,"Tasks","Add task",open,this::addTask,source::pickList,apps);
            // Clip the provider's selector above the task area without removing its actions.
            FrameLayout viewport=new FrameLayout(bar);
            viewport.addView(widget,new FrameLayout.LayoutParams(-1,-1,Gravity.TOP));
            right.addView(viewport,-1,5*rowHeight-dp(1));
            var layout=new LinearLayout.LayoutParams(0,-1,1);
            panel.addView(new PaperSwipe(bar,apps),gap,-1);
            panel.addView(right,layout);
            taskList=viewport;
        } catch (RuntimeException unavailable) {
            if (tasks!=null) tasks.stop();
            tasks=null;
        }
    }

    private void load() {
        if (panel == null || calendar == null) return;
        if (!calendarAllowed()) { hide(); return; }
        if (pending != null) pending.cancel();
        CancellationSignal request = new CancellationSignal();
        pending = request;
        worker.execute(() -> {
            try {
                Agenda result = query(request);
                main.post(() -> apply(request,result));
            } catch (OperationCanceledException cancelled) {
                // The launcher is no longer visible or a newer query won.
            } catch (RuntimeException unavailable) {
                main.post(() -> apply(request,null));
            }
        });
    }

    private Agenda query(CancellationSignal request) {
        long now = System.currentTimeMillis();
        Agenda data = new Agenda(now,ZoneId.systemDefault());
        var uri = Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri,now-2*86400000L);
        ContentUris.appendId(uri,now+366L*86400000L);
        String filter = Instances.VISIBLE+"=1 AND "+Instances.STATUS+"!="+Instances.STATUS_CANCELED
                +" AND "+Instances.SELF_ATTENDEE_STATUS+"!="+CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED;
        String account=NavPrefs.get(bar).getString(ACCOUNT,null);
        String[] args=null;
        if(account!=null) {
            // Never fall back to another account if the selected one disappears.
            filter+=" AND "+Calendars.ACCOUNT_TYPE+"=? AND "+Calendars.ACCOUNT_NAME+"=?";
            args=new String[]{GOOGLE,account};
        }
        String[] fields = {Instances.BEGIN,Instances.END,Instances.ALL_DAY,Instances.TITLE,Instances.ACCESS_LEVEL};
        try (Cursor c = bar.getContentResolver().query(uri.build(),fields,filter,args,
                Instances.BEGIN+" ASC, "+Instances.END+" ASC",request)) {
            if (c == null) return null;
            while (!data.full() && c.moveToNext()) {
                request.throwIfCanceled();
                int access = c.getInt(4);
                boolean hidden = access==Instances.ACCESS_PRIVATE || access==Instances.ACCESS_CONFIDENTIAL;
                data.add(c.getLong(0),c.getLong(1),c.getInt(2)!=0,hidden?null:c.getString(3),hidden);
            }
        }
        return data;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(bar);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView text(String label,int size,boolean medium) {
        TextView v = new TextView(bar);
        v.setText(label);
        v.setTextColor(Color.BLACK);
        v.setIncludeFontPadding(false);
        v.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        v.setTypeface(medium?WidgetText.MEDIUM:WidgetText.NORMAL);
        v.setMaxLines(1);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setAutoSizeTextTypeUniformWithConfiguration(14,size,1,TypedValue.COMPLEX_UNIT_SP);
        return v;
    }

    private void apply(CancellationSignal request, Agenda data) {
        if (pending!=request || panel==null) return;
        pending=null;
        if (!calendarAllowed() || bar.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()) {
            hide(); return;
        }
        calendar.removeAllViews();
        if (data==null || data.rows.isEmpty()) {
            calendar.addView(text(data==null?"Calendar unavailable":"No upcoming events",WidgetText.TITLE,false),-1,rowHeight);
        } else {
            var clock = android.text.format.DateFormat.getTimeFormat(bar);
            for (var row : data.rows) {
                if(calendar.getChildCount()>0) {
                    View line = new View(bar);
                    line.setBackgroundColor(Color.BLACK);
                    calendar.addView(line,-1,dp(1));
                }
                LinearLayout entry = column();
                int height=rowHeight-dp(1);
                int inset=Math.min(dp(7),Math.max(0,(height-dp(54))/2));
                entry.setPadding(0,inset,0,inset);
                TextView title=text(row.title(),WidgetText.TITLE,true);
                TextView detail=text(row.details(clock.format(new Date(row.start()))),WidgetText.DATE,false);
                WidgetText.dateIcon(bar,detail);
                entry.addView(title,new LinearLayout.LayoutParams(-1,0,55));
                entry.addView(detail,new LinearLayout.LayoutParams(-1,0,45));
                calendar.addView(entry,-1,height);
            }
        }
        main.removeCallbacks(refresh);
        main.postDelayed(refresh,data==null ? 60000L : Math.max(1000L,data.nextRefresh()-System.currentTimeMillis()));
    }
}
