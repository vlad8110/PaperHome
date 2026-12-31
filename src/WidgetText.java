package dev.vlad.paperhome;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;

/** The AiPaper system sans-serif family is Roboto. Keep both columns in step. */
final class WidgetText {
    static final int HEADING=32, TITLE=21, DATE=16;
    static final Typeface NORMAL=Typeface.create(Typeface.SANS_SERIF,400,false);
    static final Typeface MEDIUM=Typeface.create(Typeface.SANS_SERIF,500,false);

    private WidgetText() {}

    static void style(TextView label,int sp,Typeface font) {
        if(!font.equals(label.getTypeface())) label.setTypeface(font);
        float px=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,sp,label.getResources().getDisplayMetrics());
        if(Math.abs(label.getTextSize()-px)>.5f) label.setTextSize(TypedValue.COMPLEX_UNIT_PX,px);
        if(label.getIncludeFontPadding()) label.setIncludeFontPadding(false);
    }

    static void dateIcon(Context context,TextView line) {
        int side=Math.round(context.getResources().getDisplayMetrics().density*16);
        var icon=context.getDrawable(R.drawable.ink_calendar);
        if(icon!=null) {
            icon.setBounds(0,0,side,side);
            line.setCompoundDrawablesRelative(icon,null,null,null);
        }
        line.setTextColor(Color.BLACK);
    }
}
