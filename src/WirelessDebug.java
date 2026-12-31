package dev.vlad.paperhome;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.List;
import java.util.function.BooleanSupplier;

/** A user-launched shortcut. Android owns the settings page and any consent prompt. */
final class WirelessDebug {
    private static final String SETTINGS="com.android.settings";
    static void openSettings(Activity activity){
        activity.startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                .setPackage(SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));
        if(!Gestures.wireless())
            Toast.makeText(activity,"Open Wireless debugging in Developer options.",Toast.LENGTH_LONG).show();
    }

    static final class Route implements Runnable {
        private final Handler handler=new Handler(Looper.getMainLooper());
        private final AccessibilityService service;
        private final BooleanSupplier ready;
        private final WirelessAction action=new WirelessAction();
        private final long end=SystemClock.uptimeMillis()+6500;
        private boolean started,opened;
        private int scrolls;
        Route(AccessibilityService service,BooleanSupplier ready){
            this.service=service;
            this.ready=ready;
        }
        void cancel(){handler.removeCallbacks(this);}
        void later(){handler.postDelayed(this,250);}
        private AccessibilityNodeInfo label(AccessibilityNodeInfo root,String text){
            for(var n:root.findAccessibilityNodeInfosByText(text))
                if(n.isVisibleToUser() && text.equalsIgnoreCase(String.valueOf(n.getText())))return n;
            return null;
        }
        private AccessibilityNodeInfo row(AccessibilityNodeInfo node){
            for(int i=0;i<5 && node!=null;i++,node=node.getParent()){
                if(node.isClickable() && node.isEnabled() && node.isVisibleToUser())return node;
            }
            return null;
        }
        @Override public void run(){
            if(SystemClock.uptimeMillis()>end || !ready.getAsBoolean())return;
            try{
                var root=service.getRootInActiveWindow();
                if(root==null){later();return;}
                if(!SETTINGS.contentEquals(String.valueOf(root.getPackageName()))){
                    if(!started)later();
                    return;
                }
                started=true;
                var toggle=label(root,"Use wireless debugging");
                if(toggle!=null){
                    var control=row(toggle);
                    if(control==null)return;
                    List<AccessibilityNodeInfo> switches=control.findAccessibilityNodeInfosByViewId("android:id/switch_widget");
                    if(switches.size()!=1)return;
                    var sw=switches.get(0);
                    if(!sw.refresh() || !sw.isCheckable() || !sw.isVisibleToUser() || !sw.isEnabled())return;
                    int state=Settings.Global.getInt(service.getContentResolver(),"adb_wifi_enabled",-1);
                    if(action.enable(state,sw.getChecked()!=AccessibilityNodeInfo.CHECKED_STATE_FALSE,label(root,"IP address & Port")!=null)
                            && control.refresh() && sw.refresh() && sw.getChecked()==AccessibilityNodeInfo.CHECKED_STATE_FALSE){
                        control.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    }
                    return;
                }
                if(!opened && label(root,"Use developer options")!=null){
                    var item=label(root,"Wireless debugging");
                    if(item!=null){
                        var parent=row(item);
                        if(parent==null)return;
                        opened=parent.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                        if(!opened)return;
                    }else if(scrolls++<4){
                        for(var list:root.findAccessibilityNodeInfosByViewId(SETTINGS+":id/recycler_view"))
                            if(list.isScrollable() && list.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))break;
                    }else return;
                }
                later();
            }catch(SecurityException|IllegalStateException unavailable){/* Leave Settings in control. */}
        }
    }
}
