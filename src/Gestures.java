package dev.vlad.paperhome;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;

/** Two narrow gesture strips. No screenshot, key filtering or event subscriptions. */
public final class Gestures extends AccessibilityService {
    private static Gestures active;
    private final Handler main = new Handler(Looper.getMainLooper());
    private HomeEdge edge;
    private BackStrip backStrip;
    private WindowManager wm;
    private float density;
    private WirelessDebug.Route wirelessRoute;
    private int dp(int n) { return Math.round(n*density); }
    private boolean unlocked() {
        return this==active && getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }
    @Override protected void onServiceConnected() {
        active=this;
        wm=getSystemService(WindowManager.class);
        density=getResources().getDisplayMetrics().density;
        attach();
    }
    private void attach() {
        try {
            if(edge==null) edge=new HomeEdge(this,this::home,this::recents,this::recents,()->{});
            edge.attach();
            if(backStrip==null) backStrip=new BackStrip(this,1);
            if(backStrip.getParent()==null) {
                WindowManager.LayoutParams p=new WindowManager.LayoutParams(dp(12),dp(200),
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
                p.setFitInsetsTypes(0);
                p.gravity=Gravity.LEFT|Gravity.CENTER_VERTICAL;
                p.setTitle("Paper left Back");
                wm.addView(backStrip,p);
            }
        } catch(WindowManager.BadTokenException|WindowManager.InvalidDisplayException|SecurityException e) {
            android.util.Log.w("PaperHome","Navigation unavailable",e);
        }
    }
    private void home() { if(unlocked()) performGlobalAction(GLOBAL_ACTION_HOME); }
    private void recents() { if(unlocked()) performGlobalAction(GLOBAL_ACTION_RECENTS); }
    private void back() { if(unlocked()) performGlobalAction(GLOBAL_ACTION_BACK); }
    boolean swipeUpFromHome() { return unlocked() && HomeActivity.openAppsIfFocused(); }
    void homeSwipeHandedOff() {
        if (HomeActivity.focused()) main.postDelayed(this::swipeUpFromHome,450);
    }
    static boolean wireless(){
        if(active==null || !active.unlocked())return false;
        if(active.wirelessRoute!=null)active.wirelessRoute.cancel();
        active.wirelessRoute=new WirelessDebug.Route(active,active::unlocked);
        active.wirelessRoute.later();
        return true;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {
        main.removeCallbacksAndMessages(null);
        if(edge!=null) edge.cancelGesture();
        if(wirelessRoute!=null) wirelessRoute.cancel();
    }
    private void disconnect() {
        onInterrupt();
        if(active==this) active=null;
        if(edge!=null) edge.detach();
        if(backStrip!=null && backStrip.getParent()!=null) wm.removeViewImmediate(backStrip);
    }
    @Override public boolean onUnbind(Intent i) { disconnect(); return super.onUnbind(i); }
    @Override public void onDestroy() { disconnect(); super.onDestroy(); }

    private final class BackStrip extends View {
        final int direction;
        float x, y;
        boolean tracking;
        BackStrip(Context context, int direction) {
            super(context);
            this.direction = direction;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
            super.onSizeChanged(w,h,oldW,oldH);
            // The user opted into this exact strip. Avoid a second navigation
            // recognizer consuming shorter swipes on gesture-navigation Android.
            setSystemGestureExclusionRects(java.util.List.of(new Rect(0,0,w,h)));
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    tracking = e.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER;
                    x = e.getRawX();
                    y = e.getRawY();
                }
                case MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> tracking = false;
                case MotionEvent.ACTION_MOVE -> {
                    if (Math.abs(e.getRawY()-y) > dp(32) && Math.abs(e.getRawX()-x) < dp(24))
                        tracking = false;
                }
                case MotionEvent.ACTION_UP -> {
                    if (tracking && PaperLayout.back(direction*(e.getRawX()-x)/density,
                            (e.getRawY()-y)/density,e.getEventTime()-e.getDownTime())) {
                        back();
                    }
                    tracking = false;
                }
            }
            return true;
        }
    }
}
