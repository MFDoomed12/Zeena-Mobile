
package com.mfdoomed.zeena;

import android.app.Application;
import java.io.*;

public final class GuardianApplication
    extends Application {

    @Override
    public void onCreate() {

        super.onCreate();

        Thread.UncaughtExceptionHandler previous =
            Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler(
            (thread,error) -> {

                try {

                    File file = new File(
                        getFilesDir(),
                        "guardian_crash.txt");

                    try(PrintWriter writer =
                        new PrintWriter(file)) {

                        writer.println(
                            "ZEENA GUARDIAN RECOVERY");

                        writer.println(
                            "Thread: "+thread.getName());

                        error.printStackTrace(writer);
                    }

                } catch(Exception ignored) {}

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
