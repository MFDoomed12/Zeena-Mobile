
package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.*;
import android.widget.Button;

public final class CrystalIcon extends Button {

    private final Appearance appearance;
    private final Paint paint =
        new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path gear=new Path();
    private String symbol;

    public CrystalIcon(
        Context context,
        Appearance appearance,
        String symbol
    ) {

        super(context);

        this.appearance=appearance;
        this.symbol=symbol;

        setText("");
        setPadding(0,0,0,0);
        setMinWidth(0);
        setMinHeight(0);
        setMinimumWidth(0);
        setMinimumHeight(0);
        setStateListAnimator(null);

        for(int i=0;i<32;i++) {

            double a=i*Math.PI*2/32;

            float r=(i%4==0 || i%4==3)
                ?8f:10f;

            float x=12+(float)Math.cos(a)*r;
            float y=12+(float)Math.sin(a)*r;

            if(i==0) gear.moveTo(x,y);
            else gear.lineTo(x,y);
        }

        gear.close();
    }

    public void symbol(String value) {
        symbol=value;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {

        super.onDraw(canvas);

        float size=Math.min(
            getWidth(),getHeight())*.48f;

        canvas.save();

        canvas.translate(
            (getWidth()-size)/2,
            (getHeight()-size)/2);

        canvas.scale(size/24,size/24);

        paint.setColor(Appearance.mix(
            Color.WHITE,appearance.accent(),.15f));

        paint.setAlpha(isEnabled()?255:90);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.65f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        switch(symbol) {

            case "menu":
                canvas.drawLine(3,6,21,6,paint);
                canvas.drawLine(3,12,16,12,paint);
                canvas.drawLine(3,18,21,18,paint);
                break;

            case "settings":
                canvas.drawPath(gear,paint);
                canvas.drawCircle(12,12,3.3f,paint);
                break;

            case "close":
                canvas.drawLine(6,6,18,18,paint);
                canvas.drawLine(18,6,6,18,paint);
                break;

            case "check":
                canvas.drawLine(5,12,10,17,paint);
                canvas.drawLine(10,17,20,7,paint);
                break;
            case "mic":
                canvas.drawRoundRect(9,3,15,15,3,3,paint);
                canvas.drawArc(6,6,18,19,0,180,false,paint);
                canvas.drawLine(12,19,12,22,paint);
                canvas.drawLine(9,22,15,22,paint);
                break;
            case "send":
                canvas.drawLine(12,20,12,4,paint);
                canvas.drawLine(5,11,12,4,paint);
                canvas.drawLine(19,11,12,4,paint);
                break;
        }

        canvas.restore();
    }
}
