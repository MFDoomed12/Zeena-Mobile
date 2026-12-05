package com.mfdoomed.zeena;

import android.view.Choreographer;
import android.view.View;

/** Vsync-aligned frame cap; no drawing on skipped display refreshes. UI thread only. */
final class FramePacer implements Choreographer.FrameCallback {
    private final View view;
    private boolean pending;
    private int fps;
    private long deadline;
    private final Runnable retry;
    FramePacer(View view){this.view=view;retry=()->{if(viewReady()) this.view.invalidate();};}
    private boolean viewReady(){return view.isAttachedToWindow() && view.isShown();}
    void request(int target){
        view.removeCallbacks(retry);
        if(target<=0 || !viewReady()){stop();return;}
        if(fps!=target){fps=target;deadline=0;}
        if(!pending){pending=true;Choreographer.getInstance().postFrameCallback(this);}
    }
    void recovery(){stop();if(viewReady())view.postDelayed(retry,2000);}
    void stop(){
        if(pending)Choreographer.getInstance().removeFrameCallback(this);
        pending=false;deadline=0;fps=0;view.removeCallbacks(retry);
    }
    @Override public void doFrame(long frameTimeNanos){
        pending=false;
        if(fps<=0 || !viewReady()){stop();return;}
        long period=1000000000L/fps;
        if(deadline==0 || frameTimeNanos+1000000L>=deadline){
            if(deadline==0 || frameTimeNanos-deadline>period*2)deadline=frameTimeNanos+period;
            else {deadline+=period;if(deadline<=frameTimeNanos)deadline=frameTimeNanos+period;}
            view.invalidate();
        }else{
            pending=true;Choreographer.getInstance().postFrameCallback(this);
        }
    }
}
