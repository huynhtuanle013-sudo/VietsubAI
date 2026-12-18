package com.xianxiadub.studio.core;

import kotlin.Metadata;

/* JADX INFO: loaded from: classes.dex */
@Metadata(d1 = {"\u0000:\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0004\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\t\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u0014\n\u0002\b\t\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\r\u0010\u0005\u001a\u00020\u0004¢\u0006\u0004\b\u0005\u0010\u0006J\r\u0010\b\u001a\u00020\u0007¢\u0006\u0004\b\b\u0010\tJ\u0010\u0010\n\u001a\u00020\u0004H\u0086 ¢\u0006\u0004\b\n\u0010\u0006J\u0010\u0010\u000b\u001a\u00020\u0007H\u0086 ¢\u0006\u0004\b\u000b\u0010\tJ\u0018\u0010\u000f\u001a\u00020\u000e2\u0006\u0010\r\u001a\u00020\fH\u0086 ¢\u0006\u0004\b\u000f\u0010\u0010J\u0018\u0010\u0013\u001a\u00020\u00122\u0006\u0010\u0011\u001a\u00020\u000eH\u0086 ¢\u0006\u0004\b\u0013\u0010\u0014J:\u0010\u001a\u001a\u00020\f2\u0006\u0010\u0011\u001a\u00020\u000e2\u0006\u0010\u0016\u001a\u00020\u00152\u0006\u0010\u0017\u001a\u00020\u00072\u0006\u0010\u0018\u001a\u00020\f2\b\u0010\u0019\u001a\u0004\u0018\u00010\fH\u0086 ¢\u0006\u0004\b\u001a\u0010\u001bR\u0016\u0010\u001c\u001a\u00020\u00048\u0002@\u0002X\u0082\u000e¢\u0006\u0006\n\u0004\b\u001c\u0010\u001d¨\u0006\u001e"}, d2 = {"Lcom/xianxiadub/studio/core/WhisperNative;", "", "<init>", "()V", "", "isLibraryLoaded", "()Z", "", "safeNativeIntegrityFlags", "()I", "isNativeAvailable", "checkNativeIntegrity", "", "modelPath", "", "initContext", "(Ljava/lang/String;)J", "contextPtr", "Lo/tP;", "freeContext", "(J)V", "", "audioSamples", "numThreads", "language", "initialPrompt", "transcribeAudio", "(J[FILjava/lang/String;Ljava/lang/String;)Ljava/lang/String;", "loaded", "Z", "app_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
public final class WhisperNative {
    public static final WhisperNative INSTANCE = new WhisperNative();
    private static volatile boolean loaded;

    static {
        try {
            System.loadLibrary("xianxia_whisper");
            loaded = true;
        } catch (Throwable unused) {
            loaded = false;
        }
    }

    private WhisperNative() {
    }

    public final native int checkNativeIntegrity();

    public final native void freeContext(long contextPtr);

    public final native long initContext(String modelPath);

    public final boolean isLibraryLoaded() {
        boolean zIsNativeAvailable;
        if (!loaded) {
            return false;
        }
        try {
            zIsNativeAvailable = isNativeAvailable();
        } catch (Throwable unused) {
            zIsNativeAvailable = false;
        }
        return zIsNativeAvailable;
    }

    public final native boolean isNativeAvailable();

    public final int safeNativeIntegrityFlags() {
        if (!loaded) {
            return 0;
        }
        try {
            return checkNativeIntegrity();
        } catch (Throwable unused) {
            return 0;
        }
    }

    public final native String transcribeAudio(long contextPtr, float[] audioSamples, int numThreads, String language, String initialPrompt);
}
