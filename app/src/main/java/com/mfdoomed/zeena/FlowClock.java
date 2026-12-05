
package com.mfdoomed.zeena;

import android.os.SystemClock;

public final class FlowClock {

    private long last=0;
    private double time=0;
    private float energy=0;

    public double update(
        boolean active, float speed
    ) {

        long now=SystemClock.elapsedRealtime();

        float dt=last==0?0:
            Math.min(.05f,(now-last)/1000f);

        last=now;

        if(!active) {
            energy=0;
            return time;
        }

        // Gradually restore movement.
        energy=Math.min(1f,energy+dt/1.2f);

        float eased=energy*energy*(3-2*energy);

        time+=dt*speed*eased;

        return time;
    }

    public float energy() {
        return energy;
    }

    public void pause() {
        energy=0;
        last=SystemClock.elapsedRealtime();
    }
}
