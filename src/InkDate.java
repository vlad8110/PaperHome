package dev.vlad.paperhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** A single Calendar shortcut with a weekday heading and a full date underneath. */
final class InkDate extends View {
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("MMMM d, yyyy",Locale.ENGLISH);
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private LocalDate shown;
    private String weekday,details;

    InkDate(Context context) {
        super(context);
        ink.setColor(Color.BLACK);
    }

    void update(LocalDate day) {
        if(day.equals(shown))return;
        shown=day;
        weekday=day.getDayOfWeek().getDisplayName(TextStyle.FULL,Locale.ENGLISH);
        details=DATE.format(day);
        setContentDescription(PaperLayout.date(day));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if(shown==null)return;
        float scale=Math.min(getWidth()/300f,getHeight()/100f);
        canvas.save();
        canvas.translate(0,getHeight()-100*scale);
        canvas.scale(scale,scale);
        ink.setTypeface(WidgetText.MEDIUM);
        ink.setTextSize(50);
        canvas.drawText(weekday,0,48,ink);
        ink.setTypeface(WidgetText.NORMAL);
        ink.setTextSize(29);
        canvas.drawText(details,1,88,ink);
        canvas.restore();
    }
}
