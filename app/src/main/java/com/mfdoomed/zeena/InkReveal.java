package com.mfdoomed.zeena;
import android.widget.TextView;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.os.SystemClock;
import java.util.WeakHashMap;

final class InkReveal {
    private static final WeakHashMap<TextView, Reveal> active=new WeakHashMap<>();
    private static final class Reveal extends CharacterStyle implements Runnable {
        final java.lang.ref.WeakReference<TextView> view;
        final Appearance appearance;
        final long start=SystemClock.uptimeMillis();
        Reveal(TextView v, Appearance a){view=new java.lang.ref.WeakReference<>(v);appearance=a;}
        @Override public void updateDrawState(TextPaint p){
            float t=Math.min(1f,(SystemClock.uptimeMillis()-start)/120f);
            p.setAlpha(Math.round(p.getAlpha()*(.05f+.95f*t)));
        }
        @Override public void run(){
            TextView v=view.get();
            if(v==null || active.get(v)!=this)return;
            if(!v.isShown() || Velocity.fps(v.getContext(),appearance)==0 || SystemClock.uptimeMillis()-start>=120){finish(v);return;}
            v.invalidate();v.postOnAnimation(this);
        }
    }
    static void finish(TextView v){
        Reveal r=active.remove(v);
        if(r!=null){v.removeCallbacks(r);CharSequence t=v.getText();if(t instanceof android.text.Spannable)((android.text.Spannable)t).removeSpan(r);v.invalidate();}
    }
    static void update(TextView v,CharSequence next,Appearance a,boolean first){
        String old=first?"":v.getText().toString();
        
        finish(v);
        int n=0;while(n<old.length() && n<next.length() && old.charAt(n)==next.charAt(n))n++;
        if(n>0 && n<next.length() && Character.isLowSurrogate(next.charAt(n)))n--;
        if(n==next.length() || !a.motion() || !v.isShown() || Velocity.fps(v.getContext(),a)==0 || !android.animation.ValueAnimator.areAnimatorsEnabled()){v.setText(next);return;}
        Reveal r=new Reveal(v,a);SpannableString text=new SpannableString(next);
        text.setSpan(r,n,next.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        active.put(v,r);v.setText(text,TextView.BufferType.SPANNABLE);v.postOnAnimation(r);
    }
}
