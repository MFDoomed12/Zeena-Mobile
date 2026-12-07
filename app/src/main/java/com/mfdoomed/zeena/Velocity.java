
package com.mfdoomed.zeena;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;

public final class Velocity {

    private static volatile boolean localInference = false;

    public static void localInference(boolean active) {
        localInference = active;
    }

    private static long lastCheck=-10000;
    private static boolean saver=false;
    private static int thermal=0;

    private static void sample(Context context) {

        long now=SystemClock.elapsedRealtime();

        if(now-lastCheck<2000) return;

        lastCheck=now;

        PowerManager power=(PowerManager)
            context.getSystemService(
                Context.POWER_SERVICE);

        if(power==null) return;

        saver=power.isPowerSaveMode();

        if(Build.VERSION.SDK_INT>=29) {
            thermal=power.getCurrentThermalStatus();
        }
    }

    static boolean motionRequested(Appearance a){return a.motion() && android.animation.ValueAnimator.areAnimatorsEnabled();}
    private static int requested(Appearance a) { return a.performance()==0?30:60; }
    public static int fps(Context c, Appearance a) {
        sample(c);
        if(!motionRequested(a) || thermal>=3) return 0;
        if(localInference) return 15;
        if(saver) return 15;
        if(Edition.lite(c))
            return thermal>=2?15:requested(a);
        return thermal>=2 ? Math.min(requested(a),a.performance()==0?15:30) : requested(a);
    }
    public static int startupFps(Context c, Appearance a) {
        sample(c);
        if(!motionRequested(a) || thermal>=3) return 0;
        return saver?15:30;
    }
    public static int particles(Context c, Appearance a,int requested) {
        sample(c);
        if(localInference) return 0;
        int cap=thermal>=2||saver?8:a.performance()==0?8:a.performance()==1?20:80;
        return Math.min(Math.min(requested,cap),Edition.particleCap(c));
    }
    public static boolean richLighting(Context c,Appearance a) {
        sample(c); return !localInference && !Edition.lite(c) && !saver && thermal<2 && a.performance()==2;
    }
    private static long lastFrame=0, windowStart=0;
    private static int frames=0;
    private static float measured=0;
    public static void frame() {
        long now=SystemClock.elapsedRealtime();
        if(now-lastFrame>500) {windowStart=now;frames=0;measured=0;}
        lastFrame=now; frames++;
        if(now-windowStart>=1000) {measured=frames*1000f/(now-windowStart);frames=0;windowStart=now;}
    }
    public static String diagnostics(Context c,Appearance a) {
        int target=fps(c,a);
        String reason=!motionRequested(a)?"Motion disabled (app or system)":thermal>=3?"Thermal protection":saver?"Battery saver":thermal>=2?"Moderate heat":"Profile";
        return "Requested: "+requested(a)+" FPS\nIdle target: "+target+" FPS\nStartup target: "+startupFps(c,a)+" FPS\nAurora draw rate: "+(SystemClock.elapsedRealtime()-lastFrame>500||measured==0?"Not sampled":Math.round(measured)+" FPS")+"\nLimit: "+reason+"\nBattery saver: "+(saver?"On":"Off")+"\nThermal status: "+(Build.VERSION.SDK_INT>=29?new String[]{"Normal","Light","Moderate","Severe","Critical","Emergency","Shutdown"}[Math.max(0,Math.min(6,thermal))]:"Unavailable");
    }
}
