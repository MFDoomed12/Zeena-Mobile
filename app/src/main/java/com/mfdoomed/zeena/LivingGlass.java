
package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

public final class LivingGlass extends View {

    private final Appearance appearance;
    private final Paint paint = new Paint(
        Paint.ANTI_ALIAS_FLAG
    );

    private final Path shape = new Path();

    private boolean thinking = false;
    private boolean running = true;

    private final long started =
        SystemClock.elapsedRealtime();

    public LivingGlass(
        Context context,Appearance appearance
    ) {
        super(context);
        this.appearance = appearance;
        setContentDescription("Zeena presence");
    }

    public void thinking(boolean value) {
        thinking=value;
        invalidate();
    }

    public void running(boolean value) {
        running=value;
        invalidate();
    }

    private int tint(int alpha) {
        int c=appearance.accent();

        return Color.argb(alpha,
            Color.red(c),
            Color.green(c),
            Color.blue(c));
    }

    @Override
    protected void onDraw(Canvas canvas) {

        super.onDraw(canvas);

        float w=getWidth();
        float h=getHeight();

        if(w<=0 || h<=0) return;

        boolean motion=appearance.motion() && running;

        double t=motion
            ? (SystemClock.elapsedRealtime()-started)/1000.0
            : 0.0;

        float cx=w/2f;
        float cy=h/2f;

        float r=Math.min(w,h)*0.32f;

        float wave=thinking ? 0.065f : 0.035f;

        int accent=appearance.accent();

        // Ambient halo

        paint.setStyle(Paint.Style.FILL);

        paint.setShader(new RadialGradient(
            cx,cy,r*1.48f,
            new int[]{tint(52),tint(14),tint(0)},
            new float[]{0f,0.65f,1f},
            Shader.TileMode.CLAMP
        ));

        canvas.drawCircle(cx,cy,r*1.48f,paint);

        // Living membrane

        shape.reset();

        for(int i=0;i<=96;i++) {

            double a=i*Math.PI*2/96;

            double deformation=
                1.0
                + wave*Math.sin(a*3+t*1.4)
                + wave*0.5*Math.cos(a*5-t*0.8);

            float x=cx+(float)(
                Math.cos(a)*r*deformation);

            float y=cy+(float)(
                Math.sin(a)*r*deformation);

            if(i==0) shape.moveTo(x,y);
            else shape.lineTo(x,y);
        }

        shape.close();

        paint.setShader(new RadialGradient(
            cx-r*0.38f,
            cy-r*0.46f,
            r*1.8f,
            new int[]{
                Appearance.mix(accent,Color.WHITE,0.75f),
                Appearance.mix(accent,Color.WHITE,0.18f),
                Appearance.mix(accent,Color.BLACK,0.65f),
                Color.rgb(10,12,15)
            },
            new float[]{0f,0.25f,0.70f,1f},
            Shader.TileMode.CLAMP
        ));

        canvas.drawPath(shape,paint);

        // Moving optical reflection

        canvas.save();
        canvas.clipPath(shape);

        float hx=cx-r*0.28f+
            (float)Math.sin(t*0.65)*r*0.16f;

        float hy=cy-r*0.47f+
            (float)Math.cos(t*0.55)*r*0.10f;

        paint.setShader(new RadialGradient(
            hx,hy,r*0.85f,
            new int[]{
                Color.argb(145,255,255,255),
                Color.argb(35,255,255,255),
                Color.TRANSPARENT
            },
            null,Shader.TileMode.CLAMP
        ));

        canvas.drawRect(
            cx-r*2,cy-r*2,
            cx+r*2,cy+r*2,paint
        );

        canvas.restore();

        // Thin reflective membrane

        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(
            getResources().getDisplayMetrics().density*0.65f
        );

        paint.setColor(Color.argb(105,255,255,255));
        canvas.drawPath(shape,paint);

        paint.setStyle(Paint.Style.FILL);

        if(motion && isShown()) {

            // Lower refresh rate during inference.
            postInvalidateDelayed(thinking ? 50 : 25);
        }
    }
}
