package com.mfdoomed.zeena;

import android.content.Context;
import android.os.SystemClock;
import java.io.IOException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** Operation-scoped cooperative safety monitoring. */
final class GuardianLive implements AutoCloseable {

    private final Context context;
    private final long started;
    private final long timeout;
    private final Runnable cancellation;

    private final AtomicReference<String> reason =
        new AtomicReference<>(null);

    private final ScheduledExecutorService monitor;

    private boolean closed;

    GuardianLive(Context c, long timeoutMs,
                 Runnable cancellation) throws IOException {

        Guardian.checkDevice(c);

        this.context = c.getApplicationContext();
        this.started = SystemClock.elapsedRealtime();
        this.timeout = timeoutMs;
        this.cancellation = cancellation;

        monitor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Zeena-Guardian-Live");
            t.setDaemon(true);
            return t;
        });

        monitor.scheduleWithFixedDelay(
            this::inspect, 0, 2, TimeUnit.SECONDS);
    }

    private synchronized void inspect() {

        if(closed || reason.get()!=null) return;

        try {
            Guardian.checkDevice(context);

            if(SystemClock.elapsedRealtime()-started >= timeout) {
                request("SNT-105: AI operation timed out.");
            }

        } catch(IOException e) {
            request(e.getMessage());

        } catch(RuntimeException e) {
            request("SNT-106: Device monitoring unavailable.");
        }
    }

    private synchronized void request(String message) {

        if(closed) return;

        if(reason.compareAndSet(null,message)) {
            try {
                cancellation.run();
            } catch(RuntimeException | LinkageError error) {
                reason.set(
                    "SNT-107: Engine cancellation unavailable.");
            }
        }
    }

    boolean cancelled() {
        return reason.get()!=null;
    }

    void check() throws IOException {
        String message=reason.get();

        if(message!=null) {
            throw new IOException(message);
        }
    }

    @Override
    public synchronized void close() {
        closed=true;
        monitor.shutdownNow();
    }
}
