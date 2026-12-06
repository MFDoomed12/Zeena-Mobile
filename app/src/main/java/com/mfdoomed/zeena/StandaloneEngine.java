package com.mfdoomed.zeena;

import android.content.Context;
import java.io.File;
import org.json.JSONArray;

public final class StandaloneEngine {

    private StandaloneEngine() {}

    public static synchronized void start(
        Context context
    ) throws Exception {

        if (NativeEngine.isReady()) return;

        if (!ModelManager.exists(context)) {
            throw new IllegalStateException(
                "Import the Qwen model first"
            );
        }

        File model = ModelManager.modelFile(context);

        NativeEngine.load(model.getAbsolutePath());

        if (!NativeEngine.isReady()) {
            throw new IllegalStateException(
                "Native engine failed to initialise"
            );
        }
    }

    public static synchronized String selfTest() {

        if (!NativeEngine.isReady()) {
            throw new IllegalStateException(
                "Engine is not ready"
            );
        }

        String prompt = PromptBuilder.build(
            new JSONArray(),
            "Reply with exactly: ZEENA READY",
            0
        );

        String response =
            NativeEngine.generate(prompt, 32);

        if (response.isEmpty()) {
            throw new IllegalStateException(
                "Engine produced an empty response"
            );
        }

        return response;
    }

    public static synchronized String respond(
        Context context, JSONArray history,
        String question,
        java.util.function.Consumer<String> update
    ) {

        if (!NativeEngine.isReady()) {
            throw new IllegalStateException(
                "Engine is not ready"
            );
        }

        int[] limits = {4, 2, 0};

        for (int limit : limits) {
            try {
                String prompt = PromptBuilder.build(
                    history, question, limit, Personality.instructions(context)
                );

                String answer =
                    NativeEngine.generate(prompt,256,update);

                if (answer.isEmpty()) {
                    throw new IllegalStateException(
                        "Empty AI response"
                    );
                }

                return answer;

            } catch (IllegalStateException error) {

                String message = error.getMessage();

                if (limit == 0
                    || message == null
                    || !message.contains(
                        "exceeds context capacity"
                    )) {
                    throw error;
                }
            }
        }

        throw new IllegalStateException(
            "Unable to prepare conversation"
        );
    }

    public static synchronized void stop() {
        NativeEngine.unload();
    }
}
