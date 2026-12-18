package com.vietsub.ai.network

import com.vietsub.ai.model.DownloadStatus
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Multi-platform video link parser & high-speed multi-threaded HTTP Range downloader.
 */
class MultiPlatformDownloader(private val outputDir: File) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var currentJob: Job? = null

    private val _status = MutableStateFlow(DownloadStatus())
    val status: StateFlow<DownloadStatus> = _status

    fun detectPlatform(url: String): String {
        val lower = url.lowercase()
        return when {
            "tiktok.com" in lower -> "TikTok"
            "douyin.com" in lower -> "Douyin"
            "youtube.com" in lower || "youtu.be" in lower -> "YouTube"
            "facebook.com" in lower || "fb.watch" in lower -> "Facebook"
            "instagram.com" in lower -> "Instagram"
            "bilibili.com" in lower || "b23.tv" in lower -> "Bilibili"
            else -> "Direct"
        }
    }

    fun startDownload(rawUrl: String, threads: Int = 6) {
        currentJob?.cancel()
        val taskId = UUID.randomUUID().toString().take(8)
        val platform = detectPlatform(rawUrl)

        _status.value = DownloadStatus(
            taskId = taskId,
            status = "parsing",
            platform = platform,
            title = "Đang phân tích liên kết $platform..."
        )

        currentJob = scope.launch {
            try {
                val resolvedUrl = resolveDirectMediaUrl(rawUrl, platform)
                val fileName = "${platform.lowercase()}_${System.currentTimeMillis()}.mp4"
                val destFile = File(outputDir, fileName)

                downloadMultiThreaded(taskId, platform, resolvedUrl, destFile, threads.coerceIn(1, 8))
            } catch (e: CancellationException) {
                _status.value = _status.value.copy(status = "cancelled", error = "Đã hủy tải xuống")
            } catch (e: Exception) {
                _status.value = _status.value.copy(status = "error", error = e.message ?: "Lỗi tải xuống")
            }
        }
    }

    fun cancelDownload() {
        currentJob?.cancel()
    }

    private fun resolveDirectMediaUrl(url: String, platform: String): String {
        val cleanUrl = url.trim()
        if (platform == "Direct" || cleanUrl.endsWith(".mp4", ignoreCase = true)) {
            return cleanUrl
        }

        // 1. TikTok / Douyin: Try TikWM no-watermark API first
        if (platform == "TikTok" || platform == "Douyin") {
            try {
                val apiUrl = "https://www.tikwm.com/api/?url=${java.net.URLEncoder.encode(cleanUrl, "UTF-8")}"
                val req = Request.Builder().url(apiUrl).get().build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string() ?: ""
                    val match = Regex("\"play\"\\s*:\\s*\"([^\"]+)\"").find(body)
                    val resolved = match?.groupValues?.getOrNull(1)?.replace("\\/", "/")
                    if (!resolved.isNullOrBlank()) return resolved
                }
            } catch (_: Exception) { }
        }

        // 2. Universal resolver (YouTube, Facebook, Instagram, Bilibili, TikTok fallback) via Cobalt API
        try {
            val jsonBody = """{"url":"$cleanUrl","videoQuality":"1080"}"""
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val req = Request.Builder()
                .url("https://api.cobalt.tools/")
                .addHeader("Accept", "application/json")
                .post(jsonBody.toRequestBody(mediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string() ?: ""
                val match = Regex("\"url\"\\s*:\\s*\"([^\"]+)\"").find(body)
                val resolved = match?.groupValues?.getOrNull(1)?.replace("\\/", "/")
                if (!resolved.isNullOrBlank()) return resolved
            }
        } catch (_: Exception) { }

        return cleanUrl
    }

    private suspend fun downloadMultiThreaded(
        taskId: String,
        platform: String,
        url: String,
        destFile: File,
        threadCount: Int
    ) = coroutineScope {
        val headReq = Request.Builder().url(url).head().build()
        val headResp = client.newCall(headReq).execute()
        val totalBytes = headResp.header("Content-Length")?.toLongOrNull() ?: -1L
        val acceptRanges = headResp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
        headResp.close()

        val downloaded = AtomicLong(0L)
        val startTime = System.currentTimeMillis()

        _status.value = _status.value.copy(
            status = "downloading",
            title = destFile.name,
            totalBytes = totalBytes
        )

        // Progress reporter coroutine
        val reporter = launch {
            while (isActive) {
                val bytes = downloaded.get()
                val elapsedSec = ((System.currentTimeMillis() - startTime) / 1000.0).coerceAtLeast(0.1)
                val speedMbps = (bytes / (1024.0 * 1024.0)) / elapsedSec
                val pct = if (totalBytes > 0) ((bytes * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
                _status.value = _status.value.copy(
                    progress = pct,
                    downloadedBytes = bytes,
                    speedMbps = (speedMbps * 100).toInt() / 100.0
                )
                delay(250)
            }
        }

        try {
            if (acceptRanges && totalBytes > 1024 * 512 && threadCount > 1) {
                RandomAccessFile(destFile, "rw").use { it.setLength(totalBytes) }
                val chunkSize = totalBytes / threadCount
                val jobs = (0 until threadCount).map { idx ->
                    val start = idx * chunkSize
                    val end = if (idx == threadCount - 1) totalBytes - 1 else (start + chunkSize - 1)
                    async(Dispatchers.IO) {
                        downloadChunk(url, destFile, start, end, downloaded)
                    }
                }
                jobs.awaitAll()
            } else {
                downloadSingleStream(url, destFile, downloaded)
            }
        } finally {
            reporter.cancel()
        }

        _status.value = _status.value.copy(
            status = "completed",
            progress = 100,
            downloadedBytes = destFile.length(),
            totalBytes = destFile.length(),
            filePath = destFile.absolutePath,
            fileUrl = "/api/v2/media/files/${destFile.name}"
        )
    }

    private fun downloadChunk(
        url: String,
        destFile: File,
        start: Long,
        end: Long,
        downloaded: AtomicLong
    ) {
        val req = Request.Builder()
            .url(url)
            .addHeader("Range", "bytes=$start-$end")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body ?: throw IllegalStateException("Empty response body")
            RandomAccessFile(destFile, "rw").use { raf ->
                raf.seek(start)
                val buffer = ByteArray(64 * 1024)
                body.byteStream().use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        raf.write(buffer, 0, read)
                        downloaded.addAndGet(read.toLong())
                    }
                }
            }
        }
    }

    private fun downloadSingleStream(
        url: String,
        destFile: File,
        downloaded: AtomicLong
    ) {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body ?: throw IllegalStateException("Empty response body")
            destFile.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                body.byteStream().use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        downloaded.addAndGet(read.toLong())
                    }
                }
            }
        }
    }
}
