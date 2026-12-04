package com.mfdoomed.zeena;

public final class NativeEngine {

    static {
        System.loadLibrary("zeena_native");
    }

    private NativeEngine() {}

    public static native String probe();
}
