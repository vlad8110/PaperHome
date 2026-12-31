package dev.vlad.paperhome;

import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;

/** Only the narrow bottom margin receives touches. No full-screen touch listener. */
final class HomeEdge extends View {
    private final WindowManager wm;
    private final KeyguardManager lock;
    private static final long HOLD_MS = 325;
    private final Runnable onHome, onHold, onRecentPanel, onSystemGesture;
    private final int tapSlop, doubleTapSlop, doubleTapMs;
    private boolean tap;
    private long lastUp;
    private float lastX, lastY;
    private float anchorX, anchorY;
    private boolean armed;
    private final Runnable holdTimer = this::fireHold;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float scale;
    private float startX, startY;
    private boolean tracking;

    private int aiEnd() {
        return Math.round(Math.min(144 * scale, getWidth() * .16f));
    }

    HomeEdge(Context context, Runnable onHome, Runnable onHold, Runnable onRecentPanel,
             Runnable onSystemGesture) {
        super(context);
        this.onHome = onHome;
        this.onHold = onHold;
        this.onRecentPanel = onRecentPanel;
        this.onSystemGesture = onSystemGesture;
        ViewConfiguration config = ViewConfiguration.get(context);
        tapSlop = config.getScaledTouchSlop();
        doubleTapSlop = config.getScaledDoubleTapSlop();
        doubleTapMs = ViewConfiguration.getDoubleTapTimeout();
        wm = context.getSystemService(WindowManager.class);
        lock = context.getSystemService(KeyguardManager.class);
        scale = getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false);
    }

    void attach() {
        if (getParent() != null) return;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, Math.round(16*scale),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.setFitInsetsTypes(0);
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.setTitle("Swipe up for Home");
        wm.addView(this, params);
    }

    void detach() {
        cancelGesture();
        if (getParent() != null) wm.removeViewImmediate(this);
    }

    @Override protected void onDraw(Canvas c) {
        float x=getWidth()/2f, y=8*scale;
        ink.setColor(Color.WHITE);
        c.drawRoundRect(x-53*scale,y-3*scale,x+53*scale,y+3*scale,3*scale,3*scale,ink);
        ink.setColor(Color.BLACK);
        c.drawRoundRect(x-52*scale,y-2*scale,x+52*scale,y+2*scale,2*scale,2*scale,ink);
    }

    void cancelGesture() {
        lastUp = 0;
        tracking = false;
        disarm();
    }

    private void finishTap(MotionEvent event) {
        // Tap either end for immediate navigation without waiting for a second tap.
        if (startX < aiEnd() && event.getRawX() < aiEnd()) {
            cancelGesture();
            onHome.run();
            return;
        }
        // The visible strip above Quick Note also works when the helper is off.
        int noteStart = getWidth() - aiEnd();
        if (startX >= noteStart && event.getRawX() >= noteStart) {
            cancelGesture();
            onRecentPanel.run();
            return;
        }
        boolean twice = lastUp != 0 && event.getDownTime() >= lastUp
                && event.getDownTime() - lastUp <= doubleTapMs
                && Math.hypot(lastX - startX, lastY - startY) <= doubleTapSlop;
        cancelGesture();
        if (twice) {
            onRecentPanel.run();
        } else {
            lastUp = event.getEventTime();
            lastX = startX;
            lastY = startY;
        }
    }

    private void disarm() {
        removeCallbacks(holdTimer);
        armed = false;
    }

    private boolean swipeUp(float x, float y) {
        float rise = startY - y;
        return rise >= 42 * scale && rise > Math.abs(startX - x) * 1.25f;
    }

    private void fireHold() {
        if (!tracking || !armed) return;
        // Consume this gesture before the switch to Recents changes focus.
        cancelGesture();
        if (!lock.isKeyguardLocked()) onHold.run();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        float x = event.getRawX(), y = event.getRawY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                disarm();
                tracking = !lock.isKeyguardLocked()
                        && event.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER;
                if (!tracking) lastUp = 0;
                tap = tracking;
                startX = x;
                startY = y;
            }
            case MotionEvent.ACTION_CANCEL -> {
                // Some launchers take over an upward swipe before our ACTION_UP.
                if (tracking) {
                    // Viwoods takes the bottom gesture after just a few dp.
                    // Only follow an upward handoff that began on our Home screen.
                    float rise = startY-y;
                    if (rise>=tapSlop && rise>Math.abs(x-startX)*1.25f
                            && getContext() instanceof Gestures service)
                        service.homeSwipeHandedOff();
                    onSystemGesture.run();
                }
                cancelGesture();
            }
            case MotionEvent.ACTION_POINTER_DOWN -> cancelGesture();
            case MotionEvent.ACTION_MOVE -> {
                if (!tracking) return true;
                if (Math.hypot(x - startX, y - startY) > tapSlop) tap = false;
                if (!swipeUp(x, y)) {
                    disarm();
                } else if (!armed || Math.hypot(x - anchorX, y - anchorY) > 12 * scale) {
                    // A slow continuous swipe is Home. Only a pause after rising counts.
                    disarm();
                    anchorX = x;
                    anchorY = y;
                    armed = true;
                    postDelayed(holdTimer, HOLD_MS);
                }
            }
            case MotionEvent.ACTION_UP -> {
                boolean unlocked = tracking && !lock.isKeyguardLocked();
                if (unlocked && tap && Math.hypot(x - startX, y - startY) <= tapSlop
                        && event.getEventTime() - event.getDownTime() < ViewConfiguration.getLongPressTimeout()) {
                    finishTap(event);
                    return true;
                }
                boolean home = unlocked && swipeUp(x, y);
                boolean swipe = unlocked && !home
                        && PaperLayout.horizontal((x-startX)/scale, (y-startY)/scale,
                                event.getEventTime() - event.getDownTime());
                cancelGesture();
                if (home) {
                    if (!(getContext() instanceof Gestures service) || !service.swipeUpFromHome())
                        onHome.run();
                } else if (swipe) onRecentPanel.run();
            }
        }
        return true;
    }
}
