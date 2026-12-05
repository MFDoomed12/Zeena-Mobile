package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

public final class LivingGlass extends View {

    private final Appearance appearance;
    private final Paint paint =
        new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path shape = new Path();
    private final Matrix matrix = new Matrix();

    private final FlowClock flow=new FlowClock();
    private boolean thinking=false;
    private boolean startupMode=false;
    public void startupMode() { startupMode=true; }
    private boolean running=true;

    private int cachedAccent=0;
    private Shader membrane;
    private Shader reflection;
    private Shader rim;
    private Shader halo;

    private final long started =
        SystemClock.elapsedRealtime();

    public LivingGlass(
        Context context,Appearance appearance
    ) {
        super(context);
        this.appearance=appearance;
        setContentDescription("Zeena living glass");
    }

    public void thinking(boolean value) {
        if(thinking==value) return;

        thinking=value;

        if(value) flow.pause();

        invalidate();
    }

    public void running(boolean value) {
        if(running==value) return;

        running=value;

        if(!value) flow.pause();

        invalidate();
    }

    private int tint(int color,int alpha) {
        return Color.argb(alpha,
            Color.red(color),
            Color.green(color),
            Color.blue(color));
    }

    private void prepareShaders() {

        int accent=appearance.accent();

        if(membrane!=null && accent==cachedAccent)
            return;

        cachedAccent=accent;

        int glass=Appearance.mix(
            accent,Color.WHITE,0.48f);

        membrane=new RadialGradient(
            0,0,1.13f,
            new int[]{
                tint(glass,8),
                tint(glass,18),
                tint(glass,48),
                tint(glass,140),
                tint(glass,24)
            },
            new float[]{0f,.55f,.8f,.94f,1f},
            Shader.TileMode.CLAMP
        );

        reflection=new RadialGradient(
            0,0,1f,
            new int[]{
                tint(Color.WHITE,100),
                tint(glass,28),
                tint(glass,0)
            },
            null,Shader.TileMode.CLAMP
        );

        halo=new RadialGradient(
            0,0,1.5f,
            new int[]{
                tint(accent,22),
                tint(accent,8),
                tint(accent,0)
            },
            null,Shader.TileMode.CLAMP
        );

        rim=new LinearGradient(
            -1,-1,1,1,
            new int[]{
                tint(Color.WHITE,210),
                tint(glass,35),
                tint(glass,45),
                tint(Color.WHITE,155)
            },
            null,Shader.TileMode.CLAMP
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {

        super.onDraw(canvas);

        if(getWidth()==0 || getHeight()==0)
            return;

        prepareShaders();

        int fps=Velocity.fps(getContext(),appearance);
        if(startupMode) fps=Velocity.startupFps(getContext(),appearance);

        boolean animate=appearance.motion()
            && running && !thinking && fps>0;

        double t=flow.update(animate,1f);

        float cx=getWidth()/2f;
        float cy=getHeight()/2f;

        float r=Math.min(getWidth(),getHeight())*.36f;

        float wave=.062f;

        if(appearance.motion()) {
            cx+=(float)Math.sin(t*.7)*r*.045f;
            cy+=(float)Math.sin(t*.95)*r*.075f;
            r*=1f+(float)Math.sin(t*1.2)*.025f;
        }

        canvas.save();
        canvas.translate(cx,cy);
        canvas.scale(r,r);

        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(halo);

        canvas.drawCircle(0,0,1.5f,paint);

        shape.reset();

        int points=startupMode?32:64;

        for(int i=0;i<=points;i++) {

            double a=i*Math.PI*2/points;

            double d=1
                +wave*Math.sin(a*3+t*1.1)
                +.038*Math.cos(a*2-t*.8)
                +.018*Math.sin(a*5+t*.7);

            float x=(float)(Math.cos(a)*d);
            float y=(float)(Math.sin(a)*d);

            if(i==0) shape.moveTo(x,y);
            else shape.lineTo(x,y);
        }

        shape.close();

        paint.setShader(membrane);
        canvas.drawPath(shape,paint);

        canvas.save();
        canvas.clipPath(shape);

        matrix.reset();
        matrix.setScale(.85f,.85f);
        matrix.postTranslate(
            (float)Math.sin(t*.7)*.45f,
            (float)Math.cos(t*.8)*.45f
        );

        reflection.setLocalMatrix(matrix);

        paint.setShader(reflection);
        canvas.drawRect(-1.5f,-1.5f,1.5f,1.5f,paint);

        paint.setShader(null);
        paint.setColor(Color.argb(105,255,255,255));

        canvas.save();
        canvas.translate(-.35f,-.59f);
        canvas.rotate(-30f+(float)Math.sin(t*.5)*8f);

        canvas.drawOval(
            -.29f,-.045f,.29f,.045f,paint);

        canvas.restore();
        canvas.restore();

        paint.setShader(rim);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.018f);

        canvas.drawPath(shape,paint);

        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);

        canvas.restore();

        if(animate && isShown()) {
            if(fps>=60) postInvalidateOnAnimation();
            else postOnAnimationDelayed(this::invalidate, Math.max(0,1000/Math.max(1,fps)-16));
        } else if(running && !thinking && appearance.motion() && fps==0 && isShown()) {
            postInvalidateDelayed(2000);
        }
    }
}
