
package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Locale;

public final class NexusMemory {

    private NexusMemory() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(
            "zeena_shared_memory",
            Context.MODE_PRIVATE
        );
    }

    public static boolean enabled(Context c) {
        return prefs(c).getBoolean("enabled", false);
    }

    public static synchronized void disable(Context c)
        throws Exception {

        if (!prefs(c).edit().clear().commit()) {
            throw new IllegalStateException(
                "Unable to clear shared memory"
            );
        }
    }

    private static synchronized void save(
        Context c, JSONObject data, String device
    ) throws Exception {

        JSONArray source = data.getJSONArray("memories");

        if (source.length() > 20) {
            throw new SecurityException(
                "Invalid memory snapshot"
            );
        }

        JSONArray checked = new JSONArray();

        for (int n = 0; n < source.length(); n++) {
            JSONObject item = source.getJSONObject(n);

            String content = item.getString("content");

            if (content.trim().isEmpty()
                || content.length() > 1000) {
                throw new SecurityException(
                    "Invalid memory content"
                );
            }

            checked.put(new JSONObject()
                .put("id", item.getInt("id"))
                .put("content", content)
                .put("category",
                    item.optString("category", "personal")));
        }

        JSONObject stored = new JSONObject()
            .put("device", device)
            .put("memories", checked)
            .put("updated", System.currentTimeMillis());

        String encrypted = NexusMemoryVault.encrypt(
            stored, prefs(c).contains("vault")
        );

        if (!stored.toString().equals(
            NexusMemoryVault.decrypt(encrypted).toString()
        )) {
            throw new SecurityException(
                "Memory encryption verification failed"
            );
        }

        if (!prefs(c).edit()
            .putString("vault", encrypted)
            .putBoolean("enabled", true)
            .commit()) {
            throw new IllegalStateException(
                "Unable to save shared memory"
            );
        }
    }

    public static synchronized String sync(Context c)
        throws Exception {

        JSONObject credentials = NexusVault.load(c);

        if (credentials == null) {
            return "Pair your desktop first.";
        }

        NexusPairing.health(c);

        NexusClient client = new NexusClient(
            credentials.getString("endpoint"),
            credentials.getString("fingerprint")
        );

        JSONObject result = client.memory(
            credentials.getString("device_token")
        );

        if (!result.getBoolean("enabled")) {
            disable(c);
            return "Your desktop has not authorised shared memory.";
        }

        save(c, result, credentials.getString("device_id"));

        return "Shared memory synchronised. "
            + result.getJSONArray("memories").length()
            + " memories available offline.";
    }

    private static synchronized JSONArray load(Context c)
        throws Exception {

        if (!enabled(c)) return new JSONArray();

        JSONObject credentials = NexusVault.load(c);

        if (credentials == null) {
            disable(c);
            return new JSONArray();
        }

        String encrypted = prefs(c).getString("vault", null);

        if (encrypted == null) {
            throw new IllegalStateException(
                "Shared memory recovery required"
            );
        }

        JSONObject data = NexusMemoryVault.decrypt(encrypted);

        if (!credentials.getString("device_id").equals(
            data.getString("device")
        )) {
            disable(c);
            return new JSONArray();
        }

        return data.getJSONArray("memories");
    }

    public static String command(Context c, String question)
        throws Exception {

        String text = question.trim()
            .toLowerCase(Locale.ROOT);

        switch (text) {

            case "sync shared memories":
            case "enable shared memory":
                return sync(c);

            case "disable shared memory":
            case "clear shared memories":
                disable(c);
                return "Shared memory disabled and the local "
                    + "cache cleared. Desktop originals remain.";

            case "show shared memories":
                JSONArray memories = load(c);

                if (memories.length() == 0) {
                    return "No shared memories available.";
                }

                StringBuilder result = new StringBuilder(
                    "Shared memories from your last sync:\n"
                );

                for (int n = 0; n < memories.length(); n++) {
                    JSONObject item = memories.getJSONObject(n);

                    result.append("\n- ")
                        .append(item.getInt("id"))
                        .append(": ")
                        .append(item.getString("content"));
                }

                return result.toString();

            case "show nexus device id":
                JSONObject credentials = NexusVault.load(c);

                return credentials == null
                    ? "Desktop not paired."
                    : "Nexus device ID: "
                        + credentials.getString("device_id");

            default:
                return null;
        }
    }
}
