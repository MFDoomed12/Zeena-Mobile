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
        byte[] prompt, int maxTokens,
        java.util.function.Consumer<byte[]> callback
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
        return generate(prompt,maxTokens,null);
    }

    public static String generate(
        String prompt,int maxTokens,
        java.util.function.Consumer<String> update
    ){
        java.util.function.Consumer<byte[]> callback=
            update==null?null:bytes->{
                java.nio.charset.CharsetDecoder decoder=
                    StandardCharsets.UTF_8.newDecoder();

                decoder.onMalformedInput(
                    java.nio.charset.CodingErrorAction.REPORT
                );

                try{
                    String partial=decoder.decode(
                        java.nio.ByteBuffer.wrap(bytes)
                    ).toString();

                    update.accept(partial.trim());
                }catch(java.nio.charset.CharacterCodingException
                    incomplete){
                    // Wait for the next complete UTF-8 update.
                }
            };

        byte[] result=generateNative(
            prompt.getBytes(StandardCharsets.UTF_8),
            maxTokens,callback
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
