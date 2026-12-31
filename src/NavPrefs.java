package dev.vlad.paperhome;
import android.content.*;
final class NavPrefs {
    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("home",Context.MODE_PRIVATE);
    }
}
