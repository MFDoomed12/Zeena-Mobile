package com.mfdoomed.zeena;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import org.json.JSONObject;

/** Local authenticated encryption for shared memory storage. */
final class NexusMemoryVault {

    private static final String ALIAS =
        "zeena_shared_memory_vault_v1";

    private static final byte[] AAD =
        "Zeena.SharedMemoryVault.v1"
            .getBytes(StandardCharsets.UTF_8);

    private static synchronized SecretKey key(boolean create)
            throws Exception {

        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);

        if(store.containsAlias(ALIAS)) {
            java.security.Key existing = store.getKey(ALIAS,null);

            if(!(existing instanceof SecretKey))
                throw new IllegalStateException("Invalid vault key");

            return (SecretKey)existing;
        }

        if(!create)
            throw new IllegalStateException("Vault key unavailable");

        KeyGenerator generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore");

        generator.init(new KeyGenParameterSpec.Builder(
            ALIAS,
            KeyProperties.PURPOSE_ENCRYPT |
            KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build());

        return generator.generateKey();
    }

    static String encrypt(JSONObject data, boolean existing)
            throws Exception {

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key(!existing));
        cipher.updateAAD(AAD);

        byte[] iv = cipher.getIV();

        if(iv.length != 12)
            throw new IllegalStateException("Invalid vault nonce");

        byte[] plain = data.toString()
            .getBytes(StandardCharsets.UTF_8);

        try {
            byte[] encrypted = cipher.doFinal(plain);
            byte[] packed = new byte[1+iv.length+encrypted.length];

            packed[0]=1;

            System.arraycopy(iv,0,packed,1,iv.length);
            System.arraycopy(encrypted,0,packed,
                1+iv.length,encrypted.length);

            return Base64.encodeToString(packed,Base64.NO_WRAP);

        } finally {
            Arrays.fill(plain,(byte)0);
        }
    }

    static JSONObject decrypt(String encoded) throws Exception {

        byte[] packed = Base64.decode(encoded,Base64.NO_WRAP);

        if(packed.length < 29 || packed[0]!=1)
            throw new IllegalStateException("Invalid vault format");

        byte[] iv = Arrays.copyOfRange(packed,1,13);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

        cipher.init(Cipher.DECRYPT_MODE,key(false),
            new GCMParameterSpec(128,iv));

        cipher.updateAAD(AAD);

        byte[] plain = cipher.doFinal(
            packed,13,packed.length-13);

        try {
            return new JSONObject(
                new String(plain,StandardCharsets.UTF_8));
        } finally {
            Arrays.fill(plain,(byte)0);
        }
    }

    private NexusMemoryVault(){}
}
