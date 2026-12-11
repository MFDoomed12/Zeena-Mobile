package com.mfdoomed.zeena;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.net.*;
import javax.net.ssl.SSLException;
import java.util.function.Consumer;

public final class NexusRouter {

    public static final String AUTO = "automatic";
    public static final String DESKTOP = "desktop";
    public static final String LOCAL = "standalone";

    private static volatile long offlineUntil = 0;

    private static void markOffline() {
        offlineUntil =
            android.os.SystemClock.elapsedRealtime() + 10000L;
    }

    private static boolean coolingDown() {
        return android.os.SystemClock.elapsedRealtime()
            < offlineUntil;
    }

    private NexusRouter() {}

    public static String mode(Context c) {
        String value = c.getSharedPreferences(
            "zeena_nexus_routing", Context.MODE_PRIVATE
        ).getString("mode", LOCAL);

        return AUTO.equals(value) || DESKTOP.equals(value)
            ? value : LOCAL;
    }

    public static void select(Context c, String mode) {
        if (!AUTO.equals(mode)
            && !DESKTOP.equals(mode)
            && !LOCAL.equals(mode)) {
            throw new IllegalArgumentException(
                "Unknown intelligence mode"
            );
        }

        c.getSharedPreferences(
            "zeena_nexus_routing", Context.MODE_PRIVATE
        ).edit().putString("mode", mode).apply();

        offlineUntil = 0;
    }

    public static boolean canUseDesktop(Context c) {
        return !LOCAL.equals(mode(c))
            && NexusIntelligence.configured(c);
    }

    public static final class Result {
        public final String answer;
        public final String backend;

        Result(String answer, String backend) {
            this.answer = answer;
            this.backend = backend;
        }
    }

    private static boolean securityFailure(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SecurityException
                || t instanceof SSLException
                || t instanceof java.security.GeneralSecurityException) {
                return true;
            }

            String message = t.getMessage();

            if ("Nexus HTTP 401".equals(message)
                || "Nexus HTTP 403".equals(message)) {
                return true;
            }
        }
        return false;
    }

    private static boolean unavailable(Throwable e) {
        if (securityFailure(e)) return false;

        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConnectException
                || t instanceof NoRouteToHostException
                || t instanceof SocketTimeoutException
                || t instanceof UnknownHostException) {
                return true;
            }
        }
        return false;
    }

    public static Result respond(
        Context c,
        JSONArray history,
        String question,
        Consumer<String> update,
        Consumer<String> progress
    ) throws Exception {

        String command = NexusMemory.command(c, question);

        if (command != null) {
            return new Result(command, "Shared memory");
        }

        String selected = mode(c);
        boolean fallback = false;

        if (!LOCAL.equals(selected)) {

            if (!NexusIntelligence.configured(c)) {
                if (DESKTOP.equals(selected)) {
                    throw new IOException(
                        "Pair your desktop in Project Nexus first."
                    );
                }
            } else if (AUTO.equals(selected) && coolingDown()) {
                fallback = true;
            } else if (question.length() > 8000) {
                if (DESKTOP.equals(selected)) {
                    throw new IOException(
                        "Desktop requests are limited to 8000 characters."
                    );
                }
                fallback = true;
            } else {
                progress.accept("Verifying desktop identity...");

                boolean online = false;

                try {
                    NexusPairing.health(c);

                    // PROJECT_UNITY_ADAPTIVE_V020
                    JSONObject presence =
                        AUTO.equals(selected)
                            ? UnityPresence.read(c)
                            : null;

                    if (AUTO.equals(selected)
                        && UnityPresence.preferMobile(
                            presence)) {

                        progress.accept(
                            "Desktop resources busy | "
                            + "Prefer mobile intelligence"
                        );

                        fallback = true;
                    }

                    offlineUntil = 0;
                    online = !fallback;
                } catch (Exception e) {
                    if (securityFailure(e)) {
                        throw new SecurityException(
                            "Nexus security verification failed. "
                            + "Check your trusted desktop pairing."
                        );
                    }

                    if (DESKTOP.equals(selected)
                        || (!unavailable(e)
                            && !"Nexus HTTP 429".equals(
                                e.getMessage())
                            && !"Nexus HTTP 503".equals(
                                e.getMessage()))) {
                        throw new IOException(
                            "Desktop connection could not be verified."
                        );
                    }

                    markOffline();
                    fallback = true;
                }

                if (online) {
                    progress.accept(
                        "Desktop intelligence | Generating..."
                    );

                    try {
                        JSONObject result =
                            NexusIntelligence.respond(c, question, history);

                        String answer = result.getString("answer");
                        String model = result.optString(
                            "model", "Unknown"
                        );

                        return new Result(
                            answer, "Desktop | " + model
                        );

                    } catch (Exception e) {
                        if (securityFailure(e)) {
                            throw new SecurityException(
                                "Nexus security verification failed."
                            );
                        }

                        String message = e.getMessage();

                        boolean busy =
                            "Nexus HTTP 429".equals(message)
                            || "Nexus HTTP 503".equals(message);

                        if (AUTO.equals(selected)
                            && (busy || e instanceof ConnectException
                                || e instanceof NoRouteToHostException)) {
                            fallback = true;
                        } else {
                            throw new IOException(
                                "Desktop inference could not complete. "
                                + "Please retry."
                            );
                        }
                    }
                }
            }
        }

        if (!EngineRouter.exists(c)) {
            throw new IOException(
                "Local AI model unavailable. "
                + "Install a model or reconnect your desktop."
            );
        }

        progress.accept(
            fallback
                ? "Desktop unavailable | Switching to mobile..."
                : "Mobile intelligence | Generating..."
        );

        Guardian.checkDevice(c);

        if (Guardian.lowMemory(c)) {
            throw new IOException(
                "Android reports low memory. "
                + "Close other apps and retry."
            );
        }

        String answer;

        Velocity.localInference(true);

        try {
            answer = EngineRouter.respond(
                c, history, question, update
            );
        } finally {
            Velocity.localInference(false);
        }

        return new Result(
            answer,
            (fallback ? "Mobile fallback | " : "Mobile | ")
                + EngineRouter.backend()
        );
    }
}
