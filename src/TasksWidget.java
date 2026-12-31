package dev.vlad.paperhome;

import android.app.Activity;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.util.SizeF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ListView;
import android.graphics.drawable.ColorDrawable;
import android.widget.LinearLayout;
import android.view.Gravity;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Use the Google Tasks list widget. Only its host ID is saved locally. */
final class TasksWidget {
    static final String PACKAGE = "com.google.android.apps.tasks";
    private static final ComponentName LIST = new ComponentName(PACKAGE,
            PACKAGE+".features.widgetlarge.ListWidgetProvider");
    private static final int HOST=1729, BIND=81, CONFIGURE=82;
    private static final String KEY="tasksWidgetId", PENDING="pendingTasksWidget";
    private final Context context;
    private final AppWidgetManager manager;
    private final AppWidgetHost host;
    private final SharedPreferences prefs;

    TasksWidget(Context c) {
        context=c;
        manager=AppWidgetManager.getInstance(c);
        host=new AppWidgetHost(c,HOST);
        prefs=NavPrefs.get(c);
    }

    private AppWidgetProviderInfo info(int id) {
        if (id<=0) return null;
        var provider=manager.getAppWidgetInfo(id);
        return provider!=null && LIST.equals(provider.provider)?provider:null;
    }

    boolean configured() { return info(prefs.getInt(KEY,0))!=null; }

    void remove() {
        int id=prefs.getInt(KEY,0);
        prefs.edit().remove(KEY).apply();
        if (id>0) host.deleteAppWidgetId(id);

    }

    private void discard() {
        int id=prefs.getInt(PENDING,0);
        prefs.edit().remove(PENDING).apply();
        if (id>0) host.deleteAppWidgetId(id);
    }

    private static Bundle options() {
        Bundle size=new Bundle();
        int width=(PaperLayout.widgetWidth(848)-PaperLayout.WIDGET_GAP)/2;
        int height=5*PaperLayout.WIDGET_ROW-1;
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,width);
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,width);
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,height);
        size.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,height);
        return size;
    }

    void add(Activity activity) {
        discard();
        int id=host.allocateAppWidgetId();
        prefs.edit().putInt(PENDING,id).apply();
        try {
            if (manager.bindAppWidgetIdIfAllowed(id,LIST,options())) {
                result(activity,BIND,Activity.RESULT_OK);
                return;
            }
            Intent bind=new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,LIST)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS,options());
            activity.startActivityForResult(bind,BIND);
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException e) {
            discard();
            Toast.makeText(activity,"Google Tasks widget unavailable",Toast.LENGTH_SHORT).show();
        }
    }

    void result(Activity activity,int code,int result) {
        if (code!=BIND && code!=CONFIGURE) return;
        int id=prefs.getInt(PENDING,0);
        var provider=info(id);
        if (result!=Activity.RESULT_OK || provider==null) { discard(); return; }
        if (code==BIND && provider.configure!=null) {
            try {
                host.startAppWidgetConfigureActivityForResult(activity,id,0,CONFIGURE,null);
            } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException e) {
                discard();
                Toast.makeText(activity,"Cannot configure Google Tasks",Toast.LENGTH_SHORT).show();
            }
            return;
        }
        int old=prefs.getInt(KEY,0);
        prefs.edit().putInt(KEY,id).remove(PENDING).apply();
        if (old>0 && old!=id) host.deleteAppWidgetId(old);

    }

    // Match the Google Tasks Glance title column, not a row position. The
    // list selector, checkboxes and empty state must never gain a date line.
    private static boolean role(View view,String name) {
        if (view.getId()==View.NO_ID) return false;
        try {
            return name.equals(view.getResources().getResourceEntryName(view.getId()));
        } catch (android.content.res.Resources.NotFoundException ignored) {
            return false;
        }
    }

    private static final class MissingDate extends TextView {
        MissingDate(Context c) {
            super(c);
            setText("No date");
            WidgetText.style(this,WidgetText.DATE,WidgetText.NORMAL);
            WidgetText.dateIcon(c,this);
            setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            setSingleLine(true);
            setClickable(false);
            setFocusable(false);
        }
    }

    private void dateLine(LinearLayout column) {
        if (column.getOrientation()!=LinearLayout.VERTICAL) return;
        MissingDate inserted=null;
        boolean title=false,details=false;
        for(int i=0;i<column.getChildCount();i++) {
            View child=column.getChildAt(i);
            if(child instanceof MissingDate own) { inserted=own;continue; }
            if(child.getVisibility()!=View.VISIBLE) continue;
            if(child instanceof ViewGroup line && role(line,"glance_view_id_008")
                    && line.getChildCount()>0 && line.getChildAt(0) instanceof TextView name
                    && role(name,"glance_view_id_009") && name.length()>0) title=true;
            else details=true;
        }
        // RemoteViews may reapply a new task to the same recycled view.
        if(title && !details && inserted==null) {
            MissingDate line=new MissingDate(context);
            line.setPadding(0,Math.round(context.getResources().getDisplayMetrics().density*4),0,0);
            column.addView(line,ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        } else if((!title || details) && inserted!=null) column.removeView(inserted);
    }

    // Delegate to the provider so the editor targets the widget's selected list.
    // Only use a live, identified add button. A recycled row may now be a task.
    private static boolean createIcon(View child) {
        return role(child,"glance_view_id_008")
                && "Create new task".contentEquals(String.valueOf(child.getContentDescription()));
    }

    private View composer;
    boolean openComposer() {
        if(composer==null || !composer.isAttachedToWindow() || !composer.isEnabled()
                || !role(composer,"glance_view_id_005"))return false;
        return hasCreateIcon(composer) && composer.performClick();
    }

    private static boolean hasCreateIcon(View parent) {
        if(createIcon(parent))return true;
        if(parent instanceof ViewGroup group) {
            for(int i=0;i<group.getChildCount();i++)
                if(hasCreateIcon(group.getChildAt(i)))return true;
        }
        return false;
    }

    // The provider owns list selection. Never dispatch a click to a recycled task row.
    private ListView taskRows;

    void pickList() {
        ListView list=taskRows;
        if(list!=null && list.isShown() && list.getFirstVisiblePosition()>0) {
            list.setSelection(0);
            list.postDelayed(()->{
                if(list==taskRows && list.hasWindowFocus()) openPicker(list);
            },120);
        } else openPicker(list);
    }

    private void openPicker(ListView list) {
        if(list!=null && list.isShown() && list.getFirstVisiblePosition()==0) {
            View header=list.getChildAt(0);
            if(isListHeader(header) && list.performItemClick(header,0,list.getItemIdAtPosition(0))) return;
        }
        Toast.makeText(context,"Task list picker unavailable",Toast.LENGTH_SHORT).show();
    }

    private static boolean isListHeader(View view) {
        if(!(view instanceof ViewGroup group))return false;
        if(group instanceof LinearLayout && role(group,"glance_view_id_002")
                && group.getChildAt(0) instanceof TextView title && role(title,"glance_view_id_003")
                && group.getChildAt(1) instanceof android.widget.ImageView arrow
                && role(arrow,"glance_view_id_004"))return true;
        for(int i=0;i<group.getChildCount();i++)
            if(isListHeader(group.getChildAt(i)))return true;
        return false;
    }

    // Keep the real list picker and New Task actions bound, just outside the
    // viewport. Only offset the widget for a recognized Google Tasks header.
    private void alignTasks(ListView list) {
        if(bound==null || list.getFirstVisiblePosition()!=0
                || !(bound.getLayoutParams() instanceof android.widget.FrameLayout.LayoutParams lp))return;
        View first=list.getChildAt(0);
        int offset=isListHeader(first) ? Math.max(rowPixels,first.getHeight())+list.getDividerHeight() : 0;
        if(lp.topMargin!=-offset) {
            lp.topMargin=-offset;
            bound.setLayoutParams(lp);
        }
    }

    private void style(View view,boolean row) {
        if (view instanceof ListView list) {
            taskRows=list;
            row=true;
            if (!(list.getDivider() instanceof ColorDrawable d) || d.getColor()!=Color.BLACK) {
                list.setDivider(new ColorDrawable(Color.BLACK));
                list.setDividerHeight(Math.round(context.getResources().getDisplayMetrics().density));
            }
            alignTasks(list);
        }
        if(row && view.isClickable() && role(view,"glance_view_id_005") && hasCreateIcon(view)) {
            composer=view;
            if(view.getVisibility()==View.VISIBLE) view.setVisibility(View.INVISIBLE);
        }
        if(row && view instanceof LinearLayout column && role(column,"glance_view_id_007"))
            dateLine(column);
        if(view instanceof TextView label && !(label instanceof MissingDate) && label.length()>0) {
            if(row && role(label,"glance_view_id_009"))
                WidgetText.style(label,WidgetText.TITLE,WidgetText.MEDIUM);
            else if(row && role(label,"glance_view_id_013"))
                WidgetText.style(label,WidgetText.DATE,WidgetText.NORMAL);
            else WidgetText.style(label,18,WidgetText.MEDIUM);
        }
        if(view instanceof ViewGroup group) {
            for(int i=0;i<group.getChildCount();i++) {
                View child=group.getChildAt(i);
                if(view instanceof ListView && child.getMinimumHeight()<rowPixels)
                    child.setMinimumHeight(rowPixels);
                style(child,row);
            }
        }
    }

    // Android merges a child's observer into the activity's observer on
    // attachment. Unregister before detaching or the activity keeps old lists.
    private AppWidgetHostView bound;
    private final android.view.ViewTreeObserver.OnGlobalLayoutListener styleRows=()->{
        if(bound!=null && bound.isShown()) style(bound,false);
    };
    private int rowPixels;
    AppWidgetHostView create(int width,int height,int row) {
        int id=prefs.getInt(KEY,0);
        var provider=info(id);
        if (provider==null) return null;
        host.startListening();
        var view=host.createView(context,id,provider);
        view.setPadding(0,0,0,0);
        view.updateAppWidgetSize(new Bundle(),new ArrayList<>(List.of(new SizeF(width,height))));
        ColorMatrix mono=new ColorMatrix();
        mono.setSaturation(0);
        mono.postConcat(new ColorMatrix(new float[]{
                1.20f,0,0,0,-25, 0,1.20f,0,0,-25, 0,0,1.20f,0,-25, 0,0,0,1,0}));
        rowPixels=row;
        bound=view;
        view.getViewTreeObserver().addOnGlobalLayoutListener(styleRows);
        Paint ink=new Paint();
        ink.setColorFilter(new ColorMatrixColorFilter(mono));
        view.setLayerType(View.LAYER_TYPE_SOFTWARE,ink);
        return view;
    }

    void stop() {
        if(bound!=null) {
            var observer=bound.getViewTreeObserver();
            if(observer.isAlive()) observer.removeOnGlobalLayoutListener(styleRows);
            bound=null;
        }
        taskRows=null;
        composer=null;
        host.stopListening();
    }
}
