
package com.mfdoomed.zeena;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;

public final class Velocity {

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

    public static int fps(
        Context context,Appearance appearance
    ) {

        sample(context);

        if(!appearance.motion()) return 0;

        if(thermal>=3) return 0;

        if(saver || thermal>=2) return 15;

        switch(appearance.performance()) {
            case 0: return 15;
            case 2: return 60;
            default: return 30;
        }
    }

    public static int startupFps(Context context, Appearance appearance) {
        sample(context);
        if(!appearance.motion() || thermal>=3) return 0;
        return saver || thermal>=2 ? 15 : 30;
    }

    public static int particles(
        Context context,Appearance appearance,
        int requested
    ) {

        int fps=fps(context,appearance);

        if(fps<=15) return Math.min(requested,8);
        if(fps<=30) return Math.min(requested,24);

        return requested;
    }

    public static String diagnostics(
        Context context,Appearance appearance
    ) {

        sample(context);

        return "Idle target: "+fps(context,appearance)
            +" FPS\nBattery saver: "
            +(saver?"On":"Off")
            +"\nThermal status: "
            +(Build.VERSION.SDK_INT>=29
                ?new String[]{
                    "Normal","Light","Moderate",
                    "Severe","Critical",
                    "Emergency","Shutdown"
                }[Math.max(0,Math.min(6,thermal))]
                :"Unavailable");
    }
}
