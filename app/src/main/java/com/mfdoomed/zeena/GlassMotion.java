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
    static boolean canAnimate(Context c,Appearance a){return !inference && Velocity.fps(c,a)>0;}
    static boolean allowed(View v, Appearance a) {
        return v.isShown() && canAnimate(v.getContext(),a);
    }
    private static final java.util.WeakHashMap<View,Long> lastPulse=new java.util.WeakHashMap<>();
    static android.content.res.ColorStateList tint(Appearance a){return android.content.res.ColorStateList.valueOf(a.controlAccent());}
    static void styleControls(View v,Appearance a){
        if(v instanceof Switch){
            Switch sw=(Switch)v;
            int[][] states={{android.R.attr.state_checked},{}};
            sw.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{a.controlAccent(),0xffa5a8b0}));
            sw.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{Appearance.mix(a.controlAccent(),Color.BLACK,.45f),0xff41434a}));
        }else if(v instanceof SeekBar){
            SeekBar bar=(SeekBar)v;bar.setProgressTintList(tint(a));bar.setThumbTintList(tint(a));
            bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff45474d));
        }else if(v instanceof EditText){
            EditText field=(EditText)v;field.setHighlightColor((a.controlAccent()&0xffffff)|0x66000000);
            if(!(field.getBackground() instanceof android.graphics.drawable.ColorDrawable))field.setBackgroundTintList(tint(a));
        }else if(v instanceof CheckedTextView){((CheckedTextView)v).setCheckMarkTintList(tint(a));}
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)styleControls(g.getChildAt(i),a);}
    }
    static android.app.AlertDialog.Builder dialog(Context c,Appearance a){
        return new android.app.AlertDialog.Builder(c,android.R.style.Theme_Material_Dialog_Alert){
            @Override public android.app.AlertDialog show(){
                android.app.AlertDialog d=super.show();
                for(int id:new int[]{-1,-2,-3}){Button b=d.getButton(id);if(b!=null)b.setTextColor(a.controlAccent());}
                android.view.Window w=d.getWindow();
                if(w!=null){
                    float dp=c.getResources().getDisplayMetrics().density;
                    GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Appearance.mix(0xff292b32,a.accent(),.11f),Appearance.mix(0xff15161a,a.accent(),.05f)});
                    bg.setCornerRadius(26*dp);bg.setStroke(Math.max(1,Math.round(dp)),(a.controlAccent()&0xffffff)|0x55000000);
                    w.setBackgroundDrawable(new InsetDrawable(bg,Math.round(12*dp)));
                    styleControls(w.getDecorView(),a);
                }
                ListView list=d.getListView();if(list!=null)list.post(()->styleControls(list,a));
                return d;
            }
        };
    }
    static void material(View v,Appearance a,int radius,boolean active) {
        float px=radius*v.getResources().getDisplayMetrics().density;
        if(v.getBackground() instanceof Rim && ((Rim)v.getBackground()).matches(a,px,active))return;
        v.setBackground(new Rim(a,px,active));
    }
    static void shimmer(View v,Appearance a) {
        if(allowed(v,a) && v.getBackground() instanceof Rim)
            ((Rim)v.getBackground()).flash();
    }
    static void bind(View v,Appearance a) {
        v.setOnTouchListener((w,e)-> {
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN && w.isEnabled() && allowed(w,a)) {
                w.animate().cancel();
                w.animate().setStartDelay(0).scaleX(.975f).scaleY(.965f).setDuration(95)
                    .setInterpolator(new DecelerateInterpolator()).start();
                shimmer(w,a);
            } else if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_CANCEL) {
                w.animate().cancel();
                if(allowed(w,a)) w.animate().setStartDelay(0).scaleX(1).scaleY(1).setDuration(260)
                    .setInterpolator(new OvershootInterpolator(.55f)).start();
                else {w.setScaleX(1);w.setScaleY(1);}
            }
            return false;
        });
    }
    static void bindTree(View v,Appearance a) {
        if(!(v instanceof CompoundButton) && !(v instanceof SeekBar) && (v instanceof Button || (v.isClickable() && !(v instanceof EditText)))) {v.setStateListAnimator(null);bind(v,a);}
        if(v instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++) bindTree(g.getChildAt(i),a);
        }
    }
    static void pulse(View v,Appearance a) {
        if(!allowed(v,a)) return;
        long now=SystemClock.uptimeMillis();Long prev=lastPulse.get(v);if(prev!=null && now-prev<240)return;lastPulse.put(v,now);
        v.animate().cancel();
        v.setScaleY(1.012f);
        v.animate().setStartDelay(0).scaleY(1).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
    }
    static void enter(View v,Appearance a) {
        if(!allowed(v,a)) return;
        v.animate().cancel();v.setAlpha(.35f);v.setTranslationY(8*v.getResources().getDisplayMetrics().density);
        v.setScaleX(.96f);v.setScaleY(.96f);
        v.animate().setStartDelay(0).alpha(1).translationY(0).scaleX(1).scaleY(1).setDuration(320)
            .setInterpolator(new OvershootInterpolator(.45f)).start();
        shimmer(v,a);
    }
    static void visibility(View v,boolean show,Appearance a) {
        v.animate().cancel();
        if(!canAnimate(v.getContext(),a) || !v.isAttachedToWindow() || (!show && !v.isShown())) {
            v.setVisibility(show?View.VISIBLE:View.GONE);v.setAlpha(1);v.setTranslationY(0);return;
        }
        float dy=8*v.getResources().getDisplayMetrics().density;
        if(show) {
            if(v.getVisibility()!=View.VISIBLE){v.setAlpha(0);v.setTranslationY(-dy);}
            v.setVisibility(View.VISIBLE);
            v.animate().setStartDelay(0).alpha(1).translationY(0).setDuration(230).setInterpolator(new DecelerateInterpolator(1.5f)).start();
        } else {
            v.animate().setStartDelay(0).alpha(0).translationY(-dy).setDuration(160).setInterpolator(new AccelerateInterpolator(1.2f)).withEndAction(()->{
                v.setVisibility(View.GONE);v.setAlpha(1);v.setTranslationY(0);
            }).start();
        }
    }
    static final class Rim extends Drawable {
        final Appearance a; final float radius; final GradientDrawable base;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); final RectF rect=new RectF();
        long start=-10000; int alpha=255; final int accent,frost;final boolean active;
        private final Runnable redraw=this::invalidateSelf;
        Rim(Appearance a,float radius,boolean active){this.a=a;this.radius=radius;this.active=active;accent=a.accent();frost=a.frost();base=a.glass(radius,1,active);}
        boolean matches(Appearance a,float radius,boolean active){return this.a==a && this.radius==radius && this.active==active && accent==a.accent() && frost==a.frost();}
        void flash(){long now=SystemClock.uptimeMillis();if(now-start<600)return;start=now;invalidateSelf();}
        @Override protected void onBoundsChange(Rect b){base.setBounds(b);}
        @Override public void draw(Canvas c){
            base.draw(c);long elapsed=SystemClock.uptimeMillis()-start;
            unscheduleSelf(redraw);if(inference || elapsed>=520 || !Velocity.motionRequested(a))return;
            Rect b=getBounds(); if(b.width()<3 || b.height()<3)return;
            float p=elapsed/520f,x=b.left+b.width()*p;
            int tint=Appearance.mix(a.accent(),Color.WHITE,.55f);
            int glow=(tint&0xffffff)|((int)(35*Math.sin(Math.PI*p))<<24);
            float spread=Math.max(1,b.width()*.28f);
            paint.setShader(new LinearGradient(x-spread,0,x+spread,0,new int[]{0,glow,0},null,Shader.TileMode.CLAMP));
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);paint.setAlpha(alpha);
            rect.set(b.left+1,b.top+1,b.right-1,b.bottom-1);c.drawRoundRect(rect,radius,radius,paint);
            scheduleSelf(redraw,SystemClock.uptimeMillis()+33);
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
