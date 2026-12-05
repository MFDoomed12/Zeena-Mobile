package com.mfdoomed.zeena;

import android.content.Context;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;

public final class EngineRouter {

    private static String active = "";

    public static String selected(Context c) {
        return c.getSharedPreferences(
            "zeena_engine", Context.MODE_PRIVATE
        ).getString("model", "gemma");
    }

    public static void select(Context c, String model) {
        c.getSharedPreferences(
            "zeena_engine", Context.MODE_PRIVATE
        ).edit().putString("model", model).apply();
    }

    public static boolean exists(Context c) {
        return selected(c).equals("gemma")
            ? GemmaModelManager.exists(c)
            : ModelManager.exists(c);
    }

    public static String name(Context c) {
        return selected(c).equals("gemma")
            ? "Gemma 4 E2B"
            : "Qwen3 1.7B";
    }

    public static synchronized void importModel(
        Context c, Uri uri, ModelManager.Progress progress
    ) throws Exception {
        if (selected(c).equals("gemma")) {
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
            if (NativeEngine.isReady()) {
                StandaloneEngine.stop();
            }
        }
    }

    public static synchronized void start(Context c)
        throws Exception {

        String requested = selected(c);

        if (requested.equals(active)) {
            if (requested.equals("gemma")
                && GemmaEngine.isReady()) return;

            if (requested.equals("qwen")
                && NativeEngine.isReady()) return;
        }

        stop();

        if (requested.equals("gemma")) {
            GemmaEngine.load(
                c, GemmaModelManager.modelFile(c)
                    .getAbsolutePath()
            );
        } else {
            StandaloneEngine.start(c);
        }

        active = requested;
    }

    public static synchronized String backend() {
        if (active.equals("gemma")) {
            return "Gemma 4 E2B | "
                + GemmaEngine.backendName();
        }

        return "Qwen3 1.7B | CPU";
    }

    public static synchronized String selfTest() {
        if (active.equals("gemma")) {
            return GemmaEngine.selfTest();
        }

        if (active.equals("qwen")) {
            return StandaloneEngine.selfTest();
        }

        throw new IllegalStateException(
            "No active AI engine"
        );
    }

    public static synchronized String respond(
        JSONArray history, String question,
        java.util.function.Consumer<String> update
    ) throws Exception {

        if (active.equals("qwen")) {
            return StandaloneEngine.respond(
                history, question
            );
        }

        if (!active.equals("gemma")) {
            throw new IllegalStateException(
                "No active AI engine"
            );
        }

        StringBuilder prompt = new StringBuilder();

        prompt.append(
            "You are Zeena, a warm, confident, helpful "
            + "personal AI assistant developed by MFdoomed. "
            + "Speak naturally, like a friendly human assistant. "
            + "Use contractions and conversational language. "
            + "Avoid robotic greetings and repetitive explanations. "
            + "Never prefix your response with Zeena or Assistant. "
            + "Use Markdown when it improves readability. "
            + "Prefer ordinary readable mathematical symbols. "
            + "Use fenced code blocks for programming. "
            + "Be accurate and concise. "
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

        return GemmaEngine.generateStreaming(
            prompt.toString(), update
        );
    }
}
