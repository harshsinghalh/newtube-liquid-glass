package com.yuno.core;

/** Rust playback backend. String requests use bounded, operation-specific payloads. */
public final class YunoCore {
    private YunoCore() {}
    static { System.loadLibrary("yuno_core"); }
    public static native String request(String operation, String data);
    public static native long seek(long position, long delta, long duration);
    public static native int route(int flags);
}
