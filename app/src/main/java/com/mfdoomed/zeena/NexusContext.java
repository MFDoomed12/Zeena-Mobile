package com.mfdoomed.zeena;

import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;

public final class NexusContext {

    private static final int MAX_MESSAGES = 12;
    private static final int MAX_CONTENT = 4000;
    private static final int MAX_BYTES = 65536;

    private NexusContext() {}

    private static int bytes(JSONObject value) {
        return value.toString()
            .getBytes(StandardCharsets.UTF_8).length;
    }

    private static String limit(String value) {
        if (value.length() <= MAX_CONTENT) {
            return value;
        }

        int end = MAX_CONTENT;

        if (Character.isHighSurrogate(
                value.charAt(end - 1))) {
            end--;
        }

        return value.substring(0, end);
    }

    public static JSONObject build(
        String message, JSONArray history
    ) throws Exception {

        JSONObject payload = new JSONObject()
            .put("message", message)
            .put("context_version", 1);

        JSONArray selected = new JSONArray();

        payload.put("history", selected);

        if (bytes(payload) > MAX_BYTES) {
            throw new java.io.IOException(
                "Nexus request too large"
            );
        }

        if (history == null) {
            return payload;
        }

        for (int i = history.length() - 1;
             i >= 0 && selected.length() < MAX_MESSAGES;
             i--) {

            JSONObject item = history.optJSONObject(i);

            if (item == null) continue;

            String role = item.optString("role");

            if (!"user".equals(role)
                && !"assistant".equals(role)) {
                continue;
            }

            Object raw = item.opt("content");

            if (!(raw instanceof String)) continue;

            String content = limit((String) raw);

            if (content.trim().isEmpty()) continue;

            JSONObject clean = new JSONObject()
                .put("role", role)
                .put("content", content);

            JSONArray candidate = new JSONArray();

            candidate.put(clean);

            for (int j = 0; j < selected.length(); j++) {
                candidate.put(selected.getJSONObject(j));
            }

            payload.put("history", candidate);

            if (bytes(payload) > MAX_BYTES) {
                payload.put("history", selected);
                break;
            }

            selected = candidate;
        }

        JSONArray finalHistory = new JSONArray();

        int start = 0;

        while (start < selected.length()
            && "assistant".equals(
                selected.getJSONObject(start)
                    .getString("role"))) {
            start++;
        }

        for (int i = start; i < selected.length(); i++) {
            finalHistory.put(selected.getJSONObject(i));
        }

        payload.put("history", finalHistory);

        return payload;
    }
}
