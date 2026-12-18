package com.vietsub.ai.model

import kotlinx.serialization.Serializable

@Serializable
data class SystemInfoResponse(
    val appName: String = "Vietsub AI",
    val version: String = "2.0.0",
    val whisperLoaded: Boolean = false,
    val apiVersion: String = "v2"
)

@Serializable
data class AppConfig(
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.0-flash",
    val claudeApiKey: String = "",
    val openaiApiKey: String = "",
    val targetLanguage: String = "vi",
    val genre: String = "general",
    val ttsVoice: String = "vi-VN-HoaiMyNeural",
    val downloadThreads: Int = 6
)

@Serializable
data class DownloadRequest(
    val url: String,
    val platform: String = "auto",
    val threads: Int = 6,
    val quality: String = "best"
)

@Serializable
data class DownloadStatus(
    val taskId: String = "",
    val status: String = "idle", // idle, parsing, downloading, completed, error, cancelled
    val platform: String = "",
    val title: String = "",
    val progress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedMbps: Double = 0.0,
    val filePath: String = "",
    val fileUrl: String = "",
    val error: String? = null
)

@Serializable
data class VideoItem(
    val name: String,
    val sizeBytes: Long,
    val url: String,
    val modifiedAt: Long
)

@Serializable
data class TranslateRequest(
    val lines: List<DialogueLine>,
    val sourceLanguage: String = "auto",
    val targetLanguage: String = "vi",
    val genre: String = "general"
)

@Serializable
data class DialogueLine(
    val id: Int,
    val startMs: Long,
    val endMs: Long,
    val originalText: String,
    val translatedText: String = ""
)

@Serializable
data class JobStartRequest(
    val videoName: String,
    val mode: String = "whisper_and_ocr", // whisper, ocr, whisper_and_ocr
    val targetLanguage: String = "vi"
)

@Serializable
data class JobStatus(
    val jobId: String,
    val status: String, // queued, running, completed, failed
    val progress: Int = 0,
    val stage: String = "",
    val lines: List<DialogueLine> = emptyList(),
    val outputUrl: String = ""
)

@Serializable
data class TtsRequest(
    val text: String,
    val voice: String = "vi-VN-HoaiMyNeural",
    val speed: Double = 1.0
)

@Serializable
data class UpdateLinesRequest(
    val lines: List<DialogueLine>
)

@Serializable
data class ExportRequest(
    val videoName: String,
    val enableDucking: Boolean = true,
    val duckingDb: Int = -14,
    val burnSubtitles: Boolean = true
)
