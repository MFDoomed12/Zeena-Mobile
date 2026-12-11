package com.mfdoomed.zeena;

import android.content.Context;
import org.json.JSONObject;

public final class UnityPresence {

    private UnityPresence() {}

    public static JSONObject read(Context c)
        throws Exception {

        JSONObject credentials = NexusVault.load(c);

        if (credentials == null) {
            throw new IllegalStateException(
                "Desktop not paired"
            );
        }

        NexusClient client = new NexusClient(
            credentials.getString("endpoint"),
            credentials.getString("fingerprint")
        );

        JSONObject data;

        try {
            data = client.unityStatus(
                credentials.getString("device_token")
            );
        } catch (java.io.IOException e) {

            // Older authenticated Nexus gateways.
            if ("Nexus HTTP 404".equals(e.getMessage())) {
                return null;
            }

            throw e;
        }

        if (!"zeena-unity".equals(
                data.getString("protocol"))
            || data.getInt("protocol_version") != 1
            || !"Zeena Desktop".equals(
                data.getString("service"))) {

            throw new SecurityException(
                "Unexpected Unity protocol"
            );
        }

        String state = data.getString("status");
        String route = data.getJSONObject("routing")
            .getString("recommendation");

        if ((!state.equals("online")
                && !state.equals("busy"))
            || (!route.equals("adaptive")
                && !route.equals("mobile"))) {

            throw new SecurityException(
                "Invalid Unity presence"
            );
        }

        return data;
    }

    public static boolean preferMobile(JSONObject data)
        throws Exception {

        if (data == null) return false;

        return data.getBoolean("gateway_busy")
            || "busy".equals(data.getString("status"))
            || "mobile".equals(
                data.getJSONObject("routing")
                    .getString("recommendation")
            );
    }

    public static String describe(JSONObject data)
        throws Exception {

        if (data == null) {
            return "Desktop online\n"
                + "Legacy Nexus connection";
        }

        JSONObject intelligence =
            data.getJSONObject("intelligence");

        JSONObject resources =
            data.getJSONObject("resources");

        int ram = resources.optInt(
            "ram_available_mib", -1
        );

        double cpu = resources.optDouble(
            "cpu_percent", -1
        );

        return (
            data.getBoolean("gateway_busy")
                ? "Desktop busy"
                : "Desktop online"
        )
            + "\nEdition: "
            + intelligence.getString("edition")
            + "\nPreferred model: "
            + intelligence.getString("preferred_model")
            + "\nAvailable RAM: "
            + (ram < 0 ? "Unknown" :
                String.format(
                    java.util.Locale.UK,
                    "%.1f GiB", ram/1024.0
                ))
            + "\nCPU: "
            + (cpu < 0 ? "Unknown" : cpu+"%")
            + "\n"
            + (preferMobile(data)
                ? "Mobile intelligence recommended"
                : "Desktop available");
    }
}
