package com.mfdoomed.zeena;

import android.content.Context;

import org.json.JSONObject;
import org.json.JSONArray;

public final class NexusIntelligence {

    private NexusIntelligence() {}

    public static boolean configured(Context c) {
        return NexusVault.paired(c);
    }

    public static JSONObject respond(
        Context context, String message
    ) throws Exception {
        return respond(context, message, new JSONArray());
    }

    public static JSONObject respond(
        Context context, String message, JSONArray history
    ) throws Exception {

        JSONObject credentials =
            NexusVault.load(context);

        if (credentials == null) {
            throw new IllegalStateException(
                "Desktop is not paired"
            );
        }

        NexusClient client = new NexusClient(
            credentials.getString("endpoint"),
            credentials.getString("fingerprint")
        );

        JSONObject result = client.chat(
            credentials.getString("device_token"),
            message, history,
            Personality.selected(context),
            NexusMemory.enabled(context)
        );

        String answer =
            result.getString("answer");

        if (answer.trim().isEmpty()) {
            throw new IllegalStateException(
                "Desktop returned an empty answer"
            );
        }

        return result;
    }
}
