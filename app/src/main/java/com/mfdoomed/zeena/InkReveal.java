package com.mfdoomed.zeena;
import android.widget.TextView;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.WeakHashMap;

final class InkReveal {
    private static final long FADE=150;
    private static final WeakHashMap<TextView,Reveal> active=new WeakHashMap<>();
    private static final class Part extends CharacterStyle {
        final int start,end; final long born=SystemClock.uptimeMillis();
        Part(int start,int end){this.start=start;this.end=end;}
        boolean expired(long now){return now-born>=FADE;}
        @Override public void updateDrawState(TextPaint p){
            float t=Math.max(0,Math.min(1,(SystemClock.uptimeMillis()-born)/(float)FADE));
            float eased=t*t*(3-2*t);p.setAlpha(Math.round(p.getAlpha()*(.2f+.8f*eased)));
        }
    }
    private static final class Reveal implements Runnable {
        final java.lang.ref.WeakReference<TextView> view;
        final Appearance a;final ArrayList<Part> parts=new ArrayList<>();boolean scheduled;
        Reveal(TextView v,Appearance a){view=new java.lang.ref.WeakReference<>(v);this.a=a;}
        void schedule(TextView v){if(!scheduled){scheduled=true;v.postOnAnimation(this);}}
        @Override public void run(){
            scheduled=false;TextView v=view.get();if(v==null||active.get(v)!=this)return;
            if(!v.isShown()||Velocity.fps(v.getContext(),a)==0){finish(v);return;}
            long now=SystemClock.uptimeMillis();CharSequence text=v.getText();
            for(int i=parts.size()-1;i>=0;i--){Part p=parts.get(i);if(p.expired(now)){if(text instanceof android.text.Spannable)((android.text.Spannable)text).removeSpan(p);parts.remove(i);}}
            v.invalidate();if(parts.isEmpty())active.remove(v);else schedule(v);
        }
    }
    static void finish(TextView v){
        Reveal r=active.remove(v);if(r==null)return;v.removeCallbacks(r);r.scheduled=false;
        CharSequence t=v.getText();if(t instanceof android.text.Spannable)for(Part p:r.parts)((android.text.Spannable)t).removeSpan(p);
        r.parts.clear();v.invalidate();
    }
    static void update(TextView v,CharSequence next,Appearance a,boolean first){
        String old=first?"":v.getText().toString();
        if(first)finish(v);
        if(!v.isShown()||Velocity.fps(v.getContext(),a)==0){finish(v);v.setText(next);return;}
        int n=0;while(n<old.length()&&n<next.length()&&old.charAt(n)==next.charAt(n))n++;
        if(n>0&&n<next.length()&&Character.isLowSurrogate(next.charAt(n)))n--;
        Reveal r=active.get(v);if(r==null){r=new Reveal(v,a);active.put(v,r);}
        long now=SystemClock.uptimeMillis();
        for(int i=r.parts.size()-1;i>=0;i--){Part p=r.parts.get(i);if(p.expired(now)||p.end>n)r.parts.remove(i);}
        if(n<next.length())r.parts.add(new Part(n,next.length()));
        if(r.parts.isEmpty()){finish(v);v.setText(next);return;}
        SpannableString text=new SpannableString(next);for(Part p:r.parts)text.setSpan(p,p.start,p.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        v.setText(text,TextView.BufferType.SPANNABLE);r.schedule(v);
    }
}
