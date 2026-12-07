package com.mfdoomed.zeena;

import android.content.Context;
import android.os.Build;

import org.json.JSONObject;

public final class NexusPairing {

    private NexusPairing() {}

    public static synchronized JSONObject pair(
        Context context, String payload
    ) throws Exception {

        if (payload == null ||
            payload.length() > 4096) {

            throw new SecurityException(
                "Invalid pairing payload"
            );
        }

        if (NexusVault.paired(context)) {
            throw new IllegalStateException(
                "Disconnect existing device first"
            );
        }

        JSONObject qr = new JSONObject(payload);

        if (!"zeena-nexus".equals(
            qr.getString("protocol")
        )) {
            throw new SecurityException(
                "Unknown pairing protocol"
            );
        }

        if (!"0.2".equals(
            qr.getString("version")
        )) {
            throw new SecurityException(
                "Unsupported Nexus version"
            );
        }

        String endpoint =
            qr.getString("endpoint");

        String fingerprint =
            qr.getString("fingerprint");

        String secret =
            qr.getString("pairing_secret");

        if (!secret.matches(
            "[A-Za-z0-9_-]{43}"
        )) {
            throw new SecurityException(
                "Invalid pairing secret"
            );
        }

        NexusClient client = new NexusClient(
            endpoint, fingerprint
        );

        String name = Build.MANUFACTURER
            + " " + Build.MODEL;

        if (name.length() > 80) {
            name = name.substring(0, 80);
        }

        JSONObject device = client.pair(
            secret, name
        );

        String token =
            device.getString("device_token");

        String deviceId =
            device.getString("device_id");

        if (!token.matches(
            "[A-Za-z0-9_-]{43}"
        )) {
            throw new SecurityException(
                "Invalid device credential"
            );
        }

        java.util.UUID.fromString(deviceId);

        JSONObject health = client.health(token);

        if (!"Zeena Nexus".equals(
            health.getString("service")
        ) || !"0.2".equals(
            health.getString("version")
        ) || !"online".equals(
            health.getString("status")
        ) || !deviceId.equals(
            health.getString("device_id")
        )) {
            throw new SecurityException(
                "Desktop identity verification failed"
            );
        }

        JSONObject credentials = new JSONObject()
            .put("endpoint", endpoint)
            .put("fingerprint", fingerprint)
            .put("device_token", token)
            .put("device_id", deviceId)
            .put("paired_at",
                System.currentTimeMillis());

        NexusVault.save(context, credentials);

        return new JSONObject()
            .put("status", "paired")
            .put("device_id", deviceId)
            .put("endpoint", endpoint);
    }

    public static JSONObject health(
        Context context
    ) throws Exception {

        JSONObject credentials =
            NexusVault.load(context);

        if (credentials == null) {
            throw new IllegalStateException(
                "No desktop paired"
            );
        }

        NexusClient client = new NexusClient(
            credentials.getString("endpoint"),
            credentials.getString("fingerprint")
        );

        JSONObject result = client.health(
            credentials.getString("device_token")
        );

        if (!"Zeena Nexus".equals(
            result.getString("service")
        ) || !"0.2".equals(
            result.getString("version")
        ) || !"online".equals(
            result.getString("status")
        ) || !credentials.getString("device_id")
            .equals(result.getString("device_id"))) {

            throw new SecurityException(
                "Unexpected desktop identity"
            );
        }

        return result;
    }

    public static void disconnect(
        Context context
    ) throws Exception {

        NexusMemory.disable(context);
        NexusVault.clear(context);
    }
}
