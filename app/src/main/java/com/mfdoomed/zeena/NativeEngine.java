package com.mfdoomed.zeena;

import java.nio.charset.StandardCharsets;

public final class NativeEngine {

    static {
        System.loadLibrary("zeena_native");
    }

    private NativeEngine() {}

    public static native String probe();

    private static native void loadNative(byte[] path);

    private static native byte[] generateNative(
        byte[] prompt, int maxTokens
    );

    public static native boolean isReady();

    public static native void unload();

    public static void load(String path) {
        loadNative(
            path.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static String generate(
        String prompt, int maxTokens
    ) {
        byte[] result = generateNative(
            prompt.getBytes(StandardCharsets.UTF_8),
            maxTokens
        );

        if (result == null) {
            throw new IllegalStateException(
                "Native engine returned no response"
            );
        }

        return new String(
            result, StandardCharsets.UTF_8
        ).trim();
    }

    public static native void requestCancellation();

    public static native void resetCancellation();

}
