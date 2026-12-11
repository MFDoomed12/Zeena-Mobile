package com.mfdoomed.zeena;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.security.cert.CertificateException;

import javax.net.ssl.*;

import org.json.JSONObject;
import org.json.JSONArray;

public final class NexusClient {

    private static final int MAX_RESPONSE =
        262144;

    private final String endpoint;
    private final SSLSocketFactory factory;

    public NexusClient(
        String endpoint, String fingerprint
    ) throws Exception {

        URL url = new URL(endpoint);

        if (!"https".equals(url.getProtocol())
            || url.getPort() != 8765
            || url.getUserInfo() != null
            || url.getQuery() != null
            || url.getRef() != null
            || !url.getPath().isEmpty()) {

            throw new SecurityException(
                "Invalid Nexus endpoint"
            );
        }

        String host = url.getHost();

        if (!host.matches(
            "[0-9]{1,3}(\\.[0-9]{1,3}){3}"
        )) {
            throw new SecurityException(
                "Nexus requires a local IPv4 address"
            );
        }

        String[] parts = host.split("\\.");
        int[] octets = new int[4];

        for (int i = 0; i < 4; i++) {
            octets[i] = Integer.parseInt(parts[i]);

            if (octets[i] > 255) {
                throw new SecurityException(
                    "Invalid IP address"
                );
            }
        }

        boolean local =
            octets[0] == 10 ||
            (octets[0] == 172 &&
             octets[1] >= 16 &&
             octets[1] <= 31) ||
            (octets[0] == 192 &&
             octets[1] == 168);

        if (!local) {
            throw new SecurityException(
                "Public endpoints are not permitted"
            );
        }

        if (fingerprint == null ||
            !fingerprint.matches("[0-9a-fA-F]{64}")) {

            throw new SecurityException(
                "Invalid certificate fingerprint"
            );
        }

        final byte[] expected = new byte[32];

        for (int i = 0; i < 32; i++) {
            expected[i] = (byte) Integer.parseInt(
                fingerprint.substring(i*2, i*2+2),
                16
            );
        }

        TrustManager[] trust = new TrustManager[] {
            new X509TrustManager() {

                public X509Certificate[]
                    getAcceptedIssuers() {

                    return new X509Certificate[0];
                }

                public void checkClientTrusted(
                    X509Certificate[] chain,
                    String authType
                ) throws CertificateException {

                    throw new CertificateException(
                        "Client certificates unsupported"
                    );
                }

                public void checkServerTrusted(
                    X509Certificate[] chain,
                    String authType
                ) throws CertificateException {

                    try {
                        if (chain == null ||
                            chain.length != 1) {

                            throw new CertificateException(
                                "Unexpected certificate chain"
                            );
                        }

                        chain[0].checkValidity();

                        byte[] actual =
                            MessageDigest.getInstance(
                                "SHA-256"
                            ).digest(
                                chain[0].getEncoded()
                            );

                        if (!MessageDigest.isEqual(
                            expected, actual
                        )) {

                            throw new CertificateException(
                                "Nexus certificate mismatch"
                            );
                        }

                    } catch (CertificateException e) {
                        throw e;
                    } catch (Exception e) {
                        throw new CertificateException(e);
                    }
                }
            }
        };

        SSLContext ssl = SSLContext.getInstance("TLS");

        ssl.init(null, trust, new SecureRandom());

        this.factory = ssl.getSocketFactory();
        this.endpoint = endpoint;
    }

    private JSONObject request(
        String path,
        JSONObject body,
        String token,
        int timeout
    ) throws Exception {

        HttpsURLConnection connection =
            (HttpsURLConnection) new URL(
                endpoint + path
            ).openConnection(Proxy.NO_PROXY);

        try {
            connection.setSSLSocketFactory(factory);
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(
                "/health".equals(path) ? 1500 : 4000
            );
            connection.setReadTimeout(timeout);
            connection.setUseCaches(false);

            connection.setRequestProperty(
                "Accept", "application/json"
            );

            if (token != null) {
                if (!token.matches(
                    "[A-Za-z0-9_-]{43}"
                )) {
                    throw new SecurityException(
                        "Invalid Nexus token"
                    );
                }

                connection.setRequestProperty(
                    "Authorization", "Bearer " + token
                );
            }

            if (body != null) {
                byte[] data = body.toString().getBytes(
                    StandardCharsets.UTF_8
                );

                if (data.length > 65536) {
                    throw new IOException(
                        "Nexus request too large"
                    );
                }

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);

                connection.setRequestProperty(
                    "Content-Type", "application/json"
                );

                connection.setFixedLengthStreamingMode(
                    data.length
                );

                try (OutputStream out =
                    connection.getOutputStream()) {

                    out.write(data);
                }
            }

            int status = connection.getResponseCode();

            if (status != 200) {
                throw new IOException(
                    "Nexus HTTP " + status
                );
            }

            try (
                InputStream in =
                    connection.getInputStream();

                ByteArrayOutputStream out =
                    new ByteArrayOutputStream()
            ) {
                byte[] buffer = new byte[4096];
                int count;

                while ((count = in.read(buffer)) != -1) {

                    if (out.size() + count >
                        MAX_RESPONSE) {

                        throw new IOException(
                            "Nexus response too large"
                        );
                    }

                    out.write(buffer, 0, count);
                }

                return new JSONObject(
                    new String(
                        out.toByteArray(),
                        StandardCharsets.UTF_8
                    )
                );
            }

        } finally {
            connection.disconnect();
        }
    }

    public JSONObject pair(
        String secret, String name
    ) throws Exception {

        return request(
            "/pair",
            new JSONObject()
                .put("secret", secret)
                .put("name", name),
            null,
            10000
        );
    }

    public JSONObject health(String token)
        throws Exception {

        return request(
            "/health", null, token, 2000
        );
    }

    public JSONObject unityStatus(String token)
        throws Exception {

        return request(
            "/unity/status", null, token, 2000
        );
    }

    public JSONObject memory(String token)
        throws Exception {
        return request("/memory", null, token, 10000);
    }

    public JSONObject chat(
        String token, String message
    ) throws Exception {
        return chat(token, message, new JSONArray());
    }

    public JSONObject chat(
        String token, String message, JSONArray history
    ) throws Exception {
        return chat(token, message, history, null, false);
    }

    public JSONObject chat(
        String token, String message, JSONArray history,
        String personality, boolean sharedMemory
    ) throws Exception {

        if (message == null ||
            message.trim().isEmpty() ||
            message.length() > 8000) {

            throw new IllegalArgumentException(
                "Invalid Nexus message length"
            );
        }

        return request(
            "/chat",
            NexusContext.build(message, history)
                .put("personality", personality)
                .put("use_shared_memory", sharedMemory),
            token,
            300000
        );
    }
}
