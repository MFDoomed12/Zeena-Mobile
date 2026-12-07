package com.mfdoomed.zeena;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import org.json.JSONObject;

public final class NexusVault {

    private static final String ALIAS =
        "zeena_nexus_vault_v1";

    private static final String PREFS =
        "zeena_nexus_security";

    private static final byte[] AAD =
        "Zeena.NexusVault.v1".getBytes(
            StandardCharsets.UTF_8
        );

    private NexusVault() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        );
    }

    private static SecretKey key(boolean create)
        throws Exception {

        KeyStore ks = KeyStore.getInstance(
            "AndroidKeyStore"
        );

        ks.load(null);

        if (ks.containsAlias(ALIAS)) {
            return (SecretKey) ks.getKey(ALIAS, null);
        }

        if (!create) {
            throw new SecurityException(
                "Nexus encryption key unavailable"
            );
        }

        KeyGenerator generator =
            KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
            );

        generator.init(
            new KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT |
                KeyProperties.PURPOSE_DECRYPT
            )
            .setKeySize(256)
            .setBlockModes(
                KeyProperties.BLOCK_MODE_GCM
            )
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setRandomizedEncryptionRequired(true)
            .build()
        );

        return generator.generateKey();
    }

    public static synchronized void save(
        Context c, JSONObject credentials
    ) throws Exception {

        Cipher cipher = Cipher.getInstance(
            "AES/GCM/NoPadding"
        );

        cipher.init(
            Cipher.ENCRYPT_MODE,
            key(!prefs(c).contains("credentials"))
        );

        cipher.updateAAD(AAD);

        byte[] plain = credentials.toString()
            .getBytes(StandardCharsets.UTF_8);

        try {
            byte[] encrypted = cipher.doFinal(plain);
            byte[] iv = cipher.getIV();

            if (iv.length != 12) {
                throw new SecurityException(
                    "Unexpected encryption IV"
                );
            }

            byte[] packed = ByteBuffer.allocate(
                1 + iv.length + encrypted.length
            )
            .put((byte) 1)
            .put(iv)
            .put(encrypted)
            .array();

            String encoded = Base64.encodeToString(
                packed, Base64.NO_WRAP
            );

            if (!prefs(c).edit()
                .putString("credentials", encoded)
                .commit()) {

                throw new IllegalStateException(
                    "Cannot save Nexus credentials"
                );
            }

        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    public static synchronized JSONObject load(
        Context c
    ) throws Exception {

        String encoded = prefs(c).getString(
            "credentials", null
        );

        if (encoded == null) return null;

        byte[] packed = Base64.decode(
            encoded, Base64.NO_WRAP
        );

        if (packed.length < 29 || packed[0] != 1) {
            throw new SecurityException(
                "Invalid Nexus vault"
            );
        }

        byte[] iv = Arrays.copyOfRange(
            packed, 1, 13
        );

        byte[] encrypted = Arrays.copyOfRange(
            packed, 13, packed.length
        );

        Cipher cipher = Cipher.getInstance(
            "AES/GCM/NoPadding"
        );

        cipher.init(
            Cipher.DECRYPT_MODE,
            key(false),
            new GCMParameterSpec(128, iv)
        );

        cipher.updateAAD(AAD);

        byte[] plain = cipher.doFinal(encrypted);

        try {
            return new JSONObject(
                new String(
                    plain, StandardCharsets.UTF_8
                )
            );
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    public static synchronized boolean paired(
        Context c
    ) {
        return prefs(c).contains("credentials");
    }

    public static synchronized void clear(
        Context c
    ) throws Exception {

        if (!prefs(c).edit().clear().commit()) {
            throw new IllegalStateException(
                "Cannot clear Nexus credentials"
            );
        }

        KeyStore ks = KeyStore.getInstance(
            "AndroidKeyStore"
        );

        ks.load(null);
        ks.deleteEntry(ALIAS);
    }
}
