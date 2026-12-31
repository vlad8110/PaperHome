package dev.vlad.paperhome;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/** Cancel the pressed shortcut as soon as a Home gesture becomes a drag. */
final class PaperSwipe extends LinearLayout {
    private final Runnable apps;
    private final float scale;
    private final int slop;
    private float x, y;
    private boolean tracking, dragging;

    PaperSwipe(Context context, Runnable apps) {
        super(context);
        this.apps = apps;
        scale = getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        setOrientation(VERTICAL);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            tracking = event.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER;
            dragging = false;
            x = event.getRawX();
            y = event.getRawY();
            // Padding around the icons also needs the rest of this touch sequence.
            return super.dispatchTouchEvent(event) || tracking;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            tracking = dragging = false;
            return super.dispatchTouchEvent(event);
        }
        float dx = event.getRawX() - x, dy = event.getRawY() - y;
        boolean multi = action == MotionEvent.ACTION_POINTER_DOWN;
        if (!dragging && (multi || (tracking && Math.hypot(dx,dy)>slop))) {
            dragging = true;
            MotionEvent cancel = MotionEvent.obtain(event);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
        }
        if (multi) tracking = false;
        if (!dragging) return super.dispatchTouchEvent(event);
        if (action == MotionEvent.ACTION_UP) {
            boolean open = tracking && PaperLayout.swipeUp(dx/scale,dy/scale);
            tracking = dragging = false;
            if (open) apps.run();
        }
        return true;
    }
}
