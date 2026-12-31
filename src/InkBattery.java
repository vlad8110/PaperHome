package dev.vlad.paperhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Two percent per mark, with a half-height mark for odd percentages. */
final class InkBattery extends View {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path bolt=new Path();
    private final float[] marks=new float[50*4];
    private String label;
    private int percent=-1;
    private boolean charging;

    InkBattery(Context context) {
        super(context);
        ink.setColor(Color.BLACK);
        ink.setTextAlign(Paint.Align.RIGHT);
        ink.setTypeface(WidgetText.MEDIUM);
        ink.setStrokeCap(Paint.Cap.ROUND);
        bolt.moveTo(14,-13);
        bolt.lineTo(1,2);
        bolt.lineTo(9,2);
        bolt.lineTo(6,13);
        bolt.lineTo(20,-3);
        bolt.lineTo(12,-3);
        bolt.close();
    }

    void update(int level,boolean active) {
        if(percent==level && charging==active)return;
        percent=level;
        charging=active;
        label=level+"%";
        setContentDescription(level<0?null:"Battery "+label+(active?", charging":""));
        for(int i=0;i<50;i++) {
            float half=level>=2*i+2?9:level==2*i+1?4.5f:1;
            marks[4*i]=marks[4*i+2]=32+4*i;
            marks[4*i+1]=-half;
            marks[4*i+3]=half;
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if(percent<0)return;
        float scale=Math.min(getWidth()/300f,getHeight()/48f);
        canvas.save();
        canvas.translate(0,24*scale);
        canvas.scale(scale,scale);
        ink.setStrokeWidth(2.3f);
        canvas.drawLines(marks,ink);
        ink.setStyle(Paint.Style.FILL);
        ink.setTextSize(percent==100?24:29);
        canvas.drawText(label,300,ink.getTextSize()*.35f,ink);
        if(charging)canvas.drawPath(bolt,ink);
        else {
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(2);
            canvas.drawRoundRect(2,-5,20,5,2,2,ink);
            canvas.drawLine(23,-1,23,1,ink);
            ink.setStyle(Paint.Style.FILL);
            if(percent>0)canvas.drawRect(5,-2,5+Math.max(1,12*percent/100f),2,ink);
        }
        canvas.restore();
    }
}
