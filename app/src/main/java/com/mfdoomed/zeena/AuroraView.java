package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

public final class AuroraView extends View {

    private final Appearance appearance;
    private final FramePacer pacer=new FramePacer(this);
    private final Paint paint =
        new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Matrix matrix = new Matrix();

    private final float[] px=new float[80];
    private final float[] py=new float[80];
    private final float[] speed=new float[80];
    private final float[] radius=new float[80];
    private final float[] phase=new float[80];

    private Bitmap atmosphereCache;
    private int cacheAccent;
    private int cacheSurface;
    private int cacheIntensity=-1;
    private int cacheWidth,cacheHeight;
    private final FlowClock flow=new FlowClock();
    private final RectF bitmapBounds=new RectF();
    private double frozenTime=0;

    private final HashiraOutline outline=new HashiraOutline();
    private final Eden eden=new Eden();
    private final Nichirin nichirin=new Nichirin();
    private Shader light;
    private Shader bubble;

    private int cachedAccent=0;
    private int cachedIntensity=-1;

    private boolean startup=false;
    private View startupOrb;
    private final int[] orbLocation=new int[2];
    private final int[] auroraLocation=new int[2];
    private float orbitX,orbitY,orbitSize;

    public void startupOrb(View orb) {
        startupOrb=orb;
        invalidate();
    }

    private boolean resolveStartupOrbit(float w,float h) {
        if(startupOrb==null || !startupOrb.isLaidOut() ||
            startupOrb.getWidth()<=0 || startupOrb.getHeight()<=0) return false;
        startupOrb.getLocationInWindow(orbLocation);
        getLocationInWindow(auroraLocation);
        orbitX=orbLocation[0]-auroraLocation[0]+startupOrb.getWidth()*.5f;
        orbitY=orbLocation[1]-auroraLocation[1]+startupOrb.getHeight()*.5f;
        orbitSize=Math.min(Math.min(startupOrb.getWidth(),startupOrb.getHeight()),Math.min(w,h)*.47f);
        return orbitSize>0;
    }

    private double orbitAngle(int i,double t) {
        return phase[i]+t*(.35+.35*speed[i])*(i%3==0?-1:1);
    }
    private float orbitRadius(int i,double t) {
        return orbitSize*(.43f+.19f*px[i]+.035f*(float)Math.sin(t*.8+phase[i]));
    }
    private float orbitParticleX(int i,double t) {
        return orbitX+(float)Math.cos(orbitAngle(i,t))*orbitRadius(i,t);
    }
    private float orbitParticleY(int i,double t) {
        return orbitY+(float)Math.sin(orbitAngle(i,t))*orbitRadius(i,t)*(.78f+.22f*py[i]);
    }
    private boolean running=true;
    private boolean busy=false;
    private boolean responding=false;
    private float responseEnergy=0f;
    private long responseFrame=0L;
    private double particleTravel=0;
    private double previousParticleTime=0;

    public void responding(boolean active){
        responding=active;
        invalidate();
    }
    private boolean focus=false;

    private final long started=
        SystemClock.elapsedRealtime();

    public AuroraView(
        Context context,Appearance appearance
    ) {

        super(context);
        this.appearance=appearance;

        setImportantForAccessibility(
            View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        Random random=new Random(417);

        for(int i=0;i<80;i++) {
            px[i]=random.nextFloat();
            py[i]=random.nextFloat();
            speed[i]=.3f+random.nextFloat()*.7f;
            radius[i]=random.nextFloat();
            phase[i]=random.nextFloat()*6.283f;
        }
    }

    public void state(
        boolean running,boolean busy,
        boolean focus,boolean startup
    ) {
        if(!running){flow.pause();pacer.stop();}

        this.running=running;
        this.busy=busy;
        this.focus=focus;
        this.startup=startup;
        if(!startup) startupOrb=null;
        invalidate();
    }

    private int tint(int color,int alpha) {
        return Color.argb(alpha,
            Color.red(color),
            Color.green(color),
            Color.blue(color));
    }

    private void shaders() {

        int accent=appearance.accent();
        int intensity=appearance.auroraIntensity();

        if(light!=null &&
            cachedAccent==accent &&
            cachedIntensity==intensity) return;

        cachedAccent=accent;
        cachedIntensity=intensity;

        int a=(int)(intensity*1.15f);

        light=new RadialGradient(
            0,0,1,
            new int[]{
                tint(accent,a),
                tint(accent,a/4),
                tint(accent,0)
            },
            null,Shader.TileMode.CLAMP
        );

        int glass=Appearance.mix(
            accent,Color.WHITE,.5f);

        bubble=new RadialGradient(
            0,0,1,
            new int[]{
                tint(glass,3),
                tint(glass,9),
                tint(glass,105),
                tint(glass,28)
            },
            new float[]{0f,.75f,.94f,1f},
            Shader.TileMode.CLAMP
        );
    }

    private void drawLighting(
        Canvas canvas,float w,float h,double t
    ) {

        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(appearance.surface());
        canvas.drawRect(0,0,w,h,paint);

        for(int i=0;i<3;i++) {

            float x=w*(.5f+.4f*(float)
                Math.sin(t*.16+i*2.1));

            float y=h*(.5f+.4f*(float)
                Math.cos(t*.12+i*2.1));

            float r=Math.max(w,h)*.65f;

            matrix.reset();
            matrix.setScale(r,r);
            matrix.postTranslate(x,y);

            light.setLocalMatrix(matrix);

            paint.setColor(Color.WHITE);
            paint.setShader(light);

            canvas.drawRect(0,0,w,h,paint);
        }

        paint.setShader(null);
    }

    @Override
    protected void onDraw(Canvas canvas) {

        final boolean lite=Edition.lite(getContext());

        float w=getWidth();
        float h=getHeight();

        if(w<=0 || h<=0) return;

        if(appearance.safeMode()){canvas.drawColor(appearance.surface());pacer.stop();return;}

        shaders();

        int fps=Velocity.fps(
            getContext(),appearance);

        if(startup)
            fps=Velocity.startupFps(getContext(),appearance);
        else if(busy)
            fps=Math.min(fps,lite?24:30);
        else if(lite && responseEnergy>.02f)
            fps=Math.min(fps,60);
        boolean motion=Velocity.motionRequested(appearance)
            && appearance.auroraMotion()
            && running && fps>0;

        // Focus uses the selected profile; Velocity still enforces thermal and battery limits.



        frozenTime=flow.update(
            motion,appearance.auroraSpeed()/50f);

        double t=frozenTime;

        long now=SystemClock.elapsedRealtime();
        float dt=responseFrame==0?0f:
            Math.min(.1f,(now-responseFrame)/1000f);
        responseFrame=now;

        float target=busy&&!startup
            ?(responding?1f:.45f):0f;

        if(!motion)responseEnergy=0f;
        else responseEnergy+=(target-responseEnergy)
            *Math.min(1f,dt*4f);

        double step=Math.max(
            0,Math.min(.15,t-previousParticleTime)
        );

        previousParticleTime=t;

        particleTravel+=step*
            (.008+.018*responseEnergy);

        // Cache lighting at reduced resolution.
        // Rebuild only for a new size or colour.
        int cw=Math.max(1,(int)w/4);
        int ch=Math.max(1,(int)h/4);

        int accent=appearance.accent();
        int intensity=appearance.auroraIntensity();

        boolean rebuild=atmosphereCache==null
            || cacheWidth!=cw
            || cacheHeight!=ch
            || cacheSurface!=appearance.surface()
            || cacheAccent!=accent
            || cacheIntensity!=intensity;

        if(rebuild) {

            atmosphereCache=Bitmap.createBitmap(
                cw,ch,Bitmap.Config.ARGB_8888);

            Canvas cached=new Canvas(atmosphereCache);

            drawLighting(cached,cw,ch,0);

            cacheWidth=cw;
            cacheHeight=ch;
            cacheAccent=accent;
            cacheSurface=appearance.surface();
            cacheIntensity=intensity;
        }

        paint.setShader(null);
        paint.setColor(Color.WHITE);
        paint.setFilterBitmap(true);

        bitmapBounds.set(0,0,w,h);

        canvas.drawBitmap(
            atmosphereCache,null,
            bitmapBounds,paint);

        // Keep the cached atmosphere and drift one soft light over it in Ultra.
        // No full-screen intermediate layer or three live gradients per frame.
        if(motion && !startup && fps>=60 && Velocity.richLighting(getContext(),appearance)) {
            float r=Math.max(w,h)*.6f;
            matrix.setScale(r,r);
            matrix.postTranslate(w*(.5f+.35f*(float)Math.sin(t*.16)),h*(.5f+.35f*(float)Math.cos(t*.12)));
            light.setLocalMatrix(matrix);paint.setShader(light);
            paint.setAlpha(Math.round(75*flow.energy()));canvas.drawRect(0,0,w,h,paint);
            paint.setShader(null);paint.setAlpha(255);
        }

        float density=getResources()
            .getDisplayMetrics().density;

        int count=Velocity.particles(
            getContext(),appearance,
            startup?(busy?3:6):appearance.particles());

        // Static dimmed character remains visible during inference. No moving particles.
        if(busy && !startup){
            count=Math.min(count,
                lite?5:12);
        }

        if(responseEnergy>.005f && motion){
            float glowRadius=Math.max(w,h)*
                (lite?.40f:.72f);
            matrix.setScale(glowRadius,glowRadius);
            matrix.postTranslate(
                w*(.5f+.12f*(float)Math.sin(t*.7)),
                h*.48f
            );
            light.setLocalMatrix(matrix);
            paint.setShader(light);
            paint.setAlpha((int)(110*responseEnergy));
            if(lite){
                float gx=w*(.5f+.12f*
                    (float)Math.sin(t*.7));

                canvas.drawCircle(
                    gx,h*.48f,glowRadius,paint
                );
            }else{
                canvas.drawRect(0,0,w,h,paint);
            }

            paint.setShader(null);
            paint.setAlpha(255);
        }

        int color=Appearance.mix(
            appearance.accent(),Color.WHITE,.55f);

        int collection=appearance.collection();
        if(startup && !appearance.natureStartup()) collection=0;
        int variant=appearance.natureVariant();
        // The entire portrait renderer (including Radiant Eyes) is chat-only.
        if(startup && !resolveStartupOrbit(w,h)) count=0;
        if(collection==3) {
            if(!startup) outline.draw(canvas,getContext(),appearance,w,h,t,focus||busy);
            int n=Math.min(count,startup?24:16);
            for(int i=0;i<n;i++){
                double angle=phase[i]+t*.4*speed[i];
                float x=startup?orbitParticleX(i,t):px[i]*w+(float)Math.sin(angle)*18*density;
                double pos=py[i]-t*.012*speed[i];
                float y=startup?orbitParticleY(i,t):(float)(pos-Math.floor(pos))*h;
                float particleSize=(startup?(appearance.demon()==2?3.5f:7f):8f)*density*(.6f+radius[i]);
                nichirin.draw(canvas,appearance.demon(),x,y,particleSize,t,phase[i],appearance.natureOpacity());
            }
        } else if(collection==1) {
            int n=Math.min(count, startup?16:24);
            for(int i=0;i<n;i++) {
                double direction=(variant==0 || variant==2)?-1:1;
                double p=py[i]+direction*t*.018*speed[i];
                float y=startup?orbitParticleY(i,t):(float)(p-Math.floor(p))*(h+80*density)-40*density;
                float x=startup?orbitParticleX(i,t):px[i]*w+(float)Math.sin(t*.65+phase[i])*22*density;
                float r=(startup?4+radius[i]*6:7+radius[i]*10)*density;
                eden.draw(canvas,variant,x,y,r,t,phase[i],appearance.natureOpacity());
            }
        } else if(collection==0) for(int i=0;i<count;i++) {

            float x=px[i]*w+
                (float)Math.sin(t*.5+phase[i])*12*density;

            double position=py[i]-
                (startup?t*.025:particleTravel)
                *speed[i];

            float y=(float)(
                position-Math.floor(position)
            )*(h+80*density)-40*density;

            if(startup) {
                x=orbitParticleX(i,t);
                y=orbitParticleY(i,t);
                float r=(2+radius[i]*radius[i]*10)
                    *density;

                canvas.save();
                canvas.translate(x,y);
                canvas.scale(r,r);

                paint.setColor(Color.WHITE);
                paint.setShader(bubble);
                paint.setStyle(Paint.Style.FILL);

                canvas.drawCircle(0,0,1,paint);

                paint.setShader(null);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(.045f);
                paint.setStrokeCap(Paint.Cap.ROUND);

                paint.setColor(tint(color,75));
                canvas.drawCircle(0,0,1,paint);

                paint.setColor(
                    Color.argb(150,255,255,255));

                canvas.drawArc(
                    -.88f,-.88f,.88f,.88f,
                    205,65,false,paint);

                paint.setColor(tint(color,95));

                canvas.drawArc(
                    -.92f,-.92f,.92f,.92f,
                    20,55,false,paint);

                canvas.restore();

            } else {

                paint.setStyle(Paint.Style.FILL);

                int alpha=(int)(35+40*
                    (.5+.5*Math.sin(t*.7+phase[i])));

                paint.setColor(tint(color,alpha));

                canvas.drawCircle(
                    x,y,(.4f+radius[i])*density,paint);
            }
        }

        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);

        if(motion){Velocity.frame();pacer.request(fps);}
        else if(running && Velocity.motionRequested(appearance) && appearance.auroraMotion() && fps==0)pacer.recovery();
        else pacer.stop();
    }
    public void refreshAssets(){outline.invalidateAssets();invalidate();}
    @Override protected void onDetachedFromWindow(){pacer.stop();super.onDetachedFromWindow();}
}
