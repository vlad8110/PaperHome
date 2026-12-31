package dev.vlad.paperhome;

import android.util.Log;
import android.view.View;
import android.widget.Toast;

/** Viwoods' optional single-frame display API. Never change the persistent display mode. */
final class EinkRefresh {
    private static final String TAG="PaperRefresh";
    private EinkRefresh() {}

    static void request(View decor) {
        try {
            // This public vendor extension exists on the AiPaper firmware only.
            Class<?> settings=Class.forName("android.os.enote.ENoteSetting");
            Object controller=settings.getMethod("getInstance").invoke(null);
            if(controller==null) throw new IllegalStateException("Missing display controller");
            settings.getMethod("sendOneFullFrame").invoke(controller);
            Log.i(TAG,"Full frame requested");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            Log.w(TAG,"Native refresh unavailable",error);
            Toast.makeText(decor.getContext(),"Full refresh unavailable on this firmware",Toast.LENGTH_SHORT).show();
        }
        // Submit a frame even if the clock and widgets have not changed.
        decor.postInvalidateOnAnimation();
    }
}
