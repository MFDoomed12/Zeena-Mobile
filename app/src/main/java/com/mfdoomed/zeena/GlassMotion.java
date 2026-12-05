package com.mfdoomed.zeena;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import android.os.SystemClock;

public final class GlassMotion {
    private static boolean inference;
    static void inference(boolean active){inference=active;}
    static boolean allowed(View v, Appearance a) {
        return !inference && v.isShown() && Velocity.fps(v.getContext(),a)>0
            && android.animation.ValueAnimator.areAnimatorsEnabled();
    }
    static void material(View v,Appearance a,int radius,boolean active) {
        v.setBackground(new Rim(a,radius*v.getResources().getDisplayMetrics().density,active));
    }
    static void shimmer(View v,Appearance a) {
        if(allowed(v,a) && v.getBackground() instanceof Rim)
            ((Rim)v.getBackground()).flash();
    }
    static void bind(View v,Appearance a) {
        v.setOnTouchListener((w,e)-> {
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN && allowed(w,a)) {
                w.animate().cancel();
                w.animate().scaleX(.975f).scaleY(.955f).setDuration(85)
                    .setInterpolator(new DecelerateInterpolator()).start();
                shimmer(w,a);
            } else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) {
                w.animate().cancel();
                if(allowed(w,a)) w.animate().scaleX(1).scaleY(1).setDuration(280)
                    .setInterpolator(new OvershootInterpolator(.8f)).start();
                else {w.setScaleX(1);w.setScaleY(1);}
            }
            return false;
        });
    }
    static void bindTree(View v,Appearance a) {
        if(v instanceof Button || (v.isClickable() && !(v instanceof EditText))) bind(v,a);
        if(v instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++) bindTree(g.getChildAt(i),a);
        }
    }
    static void pulse(View v,Appearance a) {
        if(!allowed(v,a)) return;
        v.animate().cancel();
        v.setScaleY(1.012f);
        v.animate().scaleY(1).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
    }
    static void enter(View v,Appearance a) {
        if(!allowed(v,a)) return;
        v.animate().cancel();v.setAlpha(.35f);v.setTranslationY(8*v.getResources().getDisplayMetrics().density);
        v.setScaleX(.96f);v.setScaleY(.96f);
        v.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).setDuration(320)
            .setInterpolator(new OvershootInterpolator(.45f)).start();
        shimmer(v,a);
    }
    static void visibility(View v,boolean show,Appearance a) {
        v.animate().cancel();
        if(inference || !a.motion() || (!allowed(v,a) && (!show || Velocity.fps(v.getContext(),a)==0 || !android.animation.ValueAnimator.areAnimatorsEnabled()))) {
            v.setVisibility(show?View.VISIBLE:View.GONE);v.setAlpha(1);v.setTranslationY(0);return;
        }
        float dy=8*v.getResources().getDisplayMetrics().density;
        if(show) {
            if(v.getVisibility()!=View.VISIBLE){v.setAlpha(0);v.setTranslationY(-dy);}
            v.setVisibility(View.VISIBLE);
            v.animate().alpha(1).translationY(0).setDuration(210).start();
        } else {
            v.animate().alpha(0).translationY(-dy).setDuration(130).withEndAction(()->{
                v.setVisibility(View.GONE);v.setAlpha(1);v.setTranslationY(0);
            }).start();
        }
    }
    static final class Rim extends Drawable {
        final Appearance a; final float radius; final GradientDrawable base;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); final RectF rect=new RectF();
        long start=-10000; int alpha=255;
        Rim(Appearance a,float radius,boolean active){this.a=a;this.radius=radius;base=a.glass(radius,1,active);}
        void flash(){long now=SystemClock.uptimeMillis();if(now-start<8000)return;start=now;invalidateSelf();}
        @Override protected void onBoundsChange(Rect b){base.setBounds(b);}
        @Override public void draw(Canvas c){
            base.draw(c);long elapsed=SystemClock.uptimeMillis()-start;
            if(inference || elapsed>=8000 || !a.motion())return;
            Rect b=getBounds(); if(b.width()<3 || b.height()<3)return;
            float p=elapsed/8000f,x=b.left+b.width()*p;
            int tint=Appearance.mix(a.accent(),Color.WHITE,.55f);
            int glow=(tint&0xffffff)|((int)(35*Math.sin(Math.PI*p))<<24);
            float spread=Math.max(1,b.width()*.28f);
            paint.setShader(new LinearGradient(x-spread,0,x+spread,0,new int[]{0,glow,0},null,Shader.TileMode.CLAMP));
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);paint.setAlpha(alpha);
            rect.set(b.left+1,b.top+1,b.right-1,b.bottom-1);c.drawRoundRect(rect,radius,radius,paint);
            scheduleSelf(this::invalidateSelf,SystemClock.uptimeMillis()+67);
        }
        @Override public void setAlpha(int a){alpha=a;base.setAlpha(a);}
        @Override public void setColorFilter(ColorFilter f){base.setColorFilter(f);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    public static final class FadeScroll extends ScrollView {
        public FadeScroll(Context c){super(c);setVerticalFadingEdgeEnabled(true);setFadingEdgeLength((int)(24*getResources().getDisplayMetrics().density));}
        @Override protected float getBottomFadingEdgeStrength(){return 0;}
    }
}
