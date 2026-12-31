package dev.vlad.paperhome;

import android.content.Context;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

/** Keep the system time string intact while giving the digits priority. */
final class InkTime extends TextView {
    InkTime(Context context) {
        super(context);
        setIncludeFontPadding(false);
        setMaxLines(1);
        setTypeface(WidgetText.NORMAL);
        setFontFeatureSettings("tnum");
        setLetterSpacing(-.045f);
        setGravity(Gravity.CENTER);
        setTextColor(Color.BLACK);
        setAutoSizeTextTypeUniformWithConfiguration(24,168,1,TypedValue.COMPLEX_UNIT_DIP);
    }

    void update(String time) {
        if(time.contentEquals(getText()))return;
        // Give a trailing day period less weight without changing the system time string.
        int end=time.length();
        while(end>0 && !Character.isDigit(time.charAt(end-1)))end--;
        if(end>0 && end<time.length()) {
            SpannableString label=new SpannableString(time);
            label.setSpan(new RelativeSizeSpan(.35f),end,time.length(),0);
            setText(label);
        } else setText(time);
    }
}
