
package com.mfdoomed.zeena;

import android.app.Application;
import java.io.*;

public final class GuardianApplication
    extends Application {

    @Override
    public void onCreate() {

        super.onCreate();
        Guardian.initialise(this);

        Thread.UncaughtExceptionHandler previous =
            Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler(
            (thread,error) -> {

                try { Guardian.crash(this,error); } catch(Throwable ignored) {}

                if(previous != null) {
                    previous.uncaughtException(
                        thread,error);
                } else {
                    android.os.Process.killProcess(
                        android.os.Process.myPid());
                }
            });
    }
}
