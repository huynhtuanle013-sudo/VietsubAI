package com.xianxiadub.studio.core

object WhisperNative {
    @Volatile
    private var loaded: Boolean = false

    init {
        loaded = try {
            System.loadLibrary("xianxia_whisper")
            true
        } catch (_: Throwable) {
            false
        }
    }

    external fun checkNativeIntegrity(): Int
    external fun freeContext(contextPtr: Long)
    external fun initContext(modelPath: String): Long
    external fun isNativeAvailable(): Boolean
    external fun transcribeAudio(
        contextPtr: Long,
        audioSamples: FloatArray,
        numThreads: Int,
        language: String,
        initialPrompt: String?
    ): String

    fun isLibraryLoaded(): Boolean {
        if (!loaded) return false
        return try {
            isNativeAvailable()
        } catch (_: Throwable) {
            false
        }
    }
}
