package com.mfdoomed.zeena;

import android.content.Context;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;

public final class EngineRouter {

    private static volatile String active = "";
    private static long lastSwitch=0;
    private static String lastPersonality="";

    private static final class SafetyCancellation
            extends java.io.IOException {

        SafetyCancellation(String message, Throwable cause) {
            super(message,cause);
        }
    }

    private interface ProtectedOperation<T> {
        T run() throws Exception;
    }

    private static <T> T protectQwen(
            Context c, ProtectedOperation<T> operation)
            throws Exception {

        Guardian.checkDevice(c);
        NativeEngine.resetCancellation();

        GuardianLive live = new GuardianLive(
            c,120000L,NativeEngine::requestCancellation);

        try {
            T result;

            try {
                result=operation.run();
            } catch(Exception | LinkageError error) {
                live.close();

                if(live.cancelled()) {
                    try {
                        live.check();
                    } catch(java.io.IOException safety) {
                        throw new SafetyCancellation(
                            safety.getMessage(),error);
                    }
                }

                throw error;
            }

            live.close();

            try {
                live.check();
                Guardian.checkDevice(c);
            } catch(java.io.IOException safety) {
                throw new SafetyCancellation(
                    safety.getMessage(),safety);
            }

            return result;

        } finally {
            live.close();
            NativeEngine.resetCancellation();
        }
    }


    public static String selected(Context c) {
        return Edition.selected(c);
    }

    public static void select(Context c, String model) {
        c.getSharedPreferences(
            "zeena_engine", Context.MODE_PRIVATE
        ).edit().putString("model", model).apply();
    }

    public static boolean exists(Context c) {
        return available(c,selected(c));
    }

    public static String name(Context c) {
        return Edition.name(c);
    }

    public static synchronized void importModel(
        Context c, Uri uri, String target, ModelManager.Progress progress
    ) throws Exception {
        if(!target.equals("gemma")&&!target.equals("qwen"))throw new IllegalArgumentException("Unknown AI model");
        if (target.equals("gemma")) {
            GemmaModelManager.importModel(
                c, uri, progress::update
            );
        } else {
            ModelManager.importModel(c, uri, progress);
        }
    }

    public static synchronized void stop() {
        active = "";
        try {
            GemmaEngine.unload();
        } finally {
            try { if (NativeEngine.isReady()) StandaloneEngine.stop(); } catch(LinkageError ignored) { /* Qwen unavailable; Gemma can still run. */ }
        }
    }

    public static synchronized void start(Context c)
            throws Exception {
        Guardian.checkDevice(c);
        load(c,selected(c));
    }


    private static boolean available(Context c,String model) {
        return model.equals("gemma")?GemmaModelManager.exists(c):model.equals("qwen") && ModelManager.exists(c);
    }

    private static void load(Context c,String requested) throws Exception {

        if (requested.equals(active)) {
            if (requested.equals("gemma")
                && GemmaEngine.isReady()) return;

            if (requested.equals("qwen")
                && NativeEngine.isReady()) return;
        }

        stop();
        Guardian.checkDevice(c);
        if(requested.equals("gemma"))Guardian.verifyOnce(GemmaModelManager.modelFile(c),GemmaModelManager.EXPECTED_HASH,GemmaModelManager.EXPECTED_SIZE);
        else if(requested.equals("qwen"))ModelManager.verifyInstalled(c);
        else throw new IllegalArgumentException("Unknown AI model");

        if (requested.equals("gemma")) {
            GemmaEngine.load(
                c, GemmaModelManager.modelFile(c)
                    .getAbsolutePath()
            );
        } else {
            protectQwen(c,()->{
                StandaloneEngine.start(c);
                return null;
            });
        }

        active = requested;
        lastSwitch=android.os.SystemClock.elapsedRealtime();
    }

    public static synchronized String backend() {
        if (active.equals("gemma")) {
            return "Gemma 4 E2B | "
                + GemmaEngine.backendName();
        }

        return "Qwen3 1.7B | CPU";
    }

    public static synchronized String selfTest(
            Context c) throws Exception {
        if (active.equals("gemma")) {
            return GemmaEngine.selfTest();
        }

        if (active.equals("qwen")) {
            return protectQwen(c,StandaloneEngine::selfTest);
        }

        throw new IllegalStateException(
            "No active AI engine"
        );
    }

    public static synchronized String respond(
            Context c, JSONArray history,
            String question,
            java.util.function.Consumer<String> update
    ) throws Exception {
        Guardian.checkDevice(c);
        load(c,selected(c));
        return generate(c,history,question,update);
    }


    private static String generate(Context c,JSONArray history,String question,java.util.function.Consumer<String> update) throws Exception {

        if (active.equals("qwen")) {
            return protectQwen(c,()->
                StandaloneEngine.respond(c,history,question,update));
        }

        if (!active.equals("gemma")) {
            throw new IllegalStateException(
                "No active AI engine"
            );
        }

        String profile = Personality.selected(c);
        boolean changed = !profile.equals(lastPersonality);
        StringBuilder prompt = new StringBuilder();

        prompt.append(
            "You are Zeena, a helpful "
            + "personal AI assistant developed by MFdoomed. "
            + Personality.instructions(profile) + "Speak naturally. "
            + "Use contractions and conversational language. "
            + "Avoid robotic greetings and repetitive explanations. "
            + "Never prefix your response with Zeena or Assistant. "
            + "Use Markdown when it improves readability. "
            + "Prefer ordinary readable mathematical symbols. "
            + "Use fenced code blocks for programming. "
            + "Be accurate and relevant. "
            + "Admit uncertainty. Never invent capabilities. "
            + "Respect user corrections. "
            + "You operate locally without internet access. "
            + "Current device date and time: "
            + Intelligence.awareness()
            + "\n\n"
        );

        int start = Math.max(0, history.length() - 4);

        for (int i = start; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item == null) continue;

            String role = item.optString("role");

            if (!role.equals("user")
                && !role.equals("assistant")) continue;

            // Old assistant prose is not a style example for the current profile.
            if (role.equals("assistant") && (changed || !profile.equals(item.optString("personality")))) continue;
            String content = item.optString("content");

            if (content.length() > 1200) {
                content = content.substring(0, 1200);
            }

            prompt.append(
                role.equals("user") ? "User: " : "Zeena: "
            ).append(content).append("\n");
        }

        prompt.append("Current user request: ")
            .append(question);
        prompt.append("\n\nRespond to the current request in the selected style: ")
            .append(Personality.instructions(profile))
            .append("Keep facts accurate. Do not imitate earlier assistant wording. Answer the request directly.");
        android.util.Log.i("ZeenaIdentity", "Gemma profile="+profile+" changed="+changed+" promptChars="+prompt.length());

        String result = GemmaEngine.generateStreaming(
            prompt.toString(), update
        );
        lastPersonality=profile;
        return result;
    }
}
