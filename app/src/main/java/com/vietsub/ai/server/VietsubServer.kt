package com.vietsub.ai.server

import android.content.Context
import com.vietsub.ai.core.MediaEngine
import com.vietsub.ai.model.*
import com.vietsub.ai.network.MultiPlatformDownloader
import com.xianxiadub.studio.core.WhisperNative
import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class VietsubServer(private val context: Context) {

    private val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
    private val downloader = MultiPlatformDownloader(mediaDir)
    private val mediaEngine = MediaEngine()
    private var appConfig = AppConfig()
    private val jobs = ConcurrentHashMap<String, JobStatus>()
    private var server: ApplicationEngine? = null

    fun start() {
        if (server != null) return
        server = embeddedServer(CIO, port = 18080, host = "127.0.0.1") {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    prettyPrint = false
                })
            }
            install(CORS) {
                allowHost("127.0.0.1:18080", schemes = listOf("http"))
                allowHost("localhost:18080", schemes = listOf("http"))
                allowMethod(HttpMethod.Get)
                allowMethod(HttpMethod.Post)
                allowMethod(HttpMethod.Delete)
                allowHeader(HttpHeaders.ContentType)
            }

            routing {
                // Serve Web UI from assets/web/
                get("/") { serveAsset(call, "web/index.html", ContentType.Text.Html) }
                get("/editor") { serveAsset(call, "web/editor.html", ContentType.Text.Html) }
                get("/{path...}") {
                    val rel = call.parameters.getAll("path")?.joinToString("/") ?: ""
                    if (rel.startsWith("api/")) {
                        call.respond(HttpStatusCode.NotFound, mapOf("error" to "Unknown API route"))
                        return@get
                    }
                    val mime = when {
                        rel.endsWith(".js") -> ContentType.Application.JavaScript
                        rel.endsWith(".css") -> ContentType.Text.CSS
                        rel.endsWith(".svg") -> ContentType.Image.SVG
                        rel.endsWith(".png") -> ContentType.Image.PNG
                        rel.endsWith(".jpg") -> ContentType.Image.JPEG
                        else -> ContentType.Application.OctetStream
                    }
                    serveAsset(call, "web/$rel", mime)
                }

                // === Vietsub AI API v2 ===
                route("/api/v2") {
                    get("/system/info") {
                        call.respond(
                            SystemInfoResponse(
                                appName = "Vietsub AI",
                                version = "2.0.0",
                                whisperLoaded = WhisperNative.isLibraryLoaded(),
                                apiVersion = "v2"
                            )
                        )
                    }

                    get("/config") { call.respond(appConfig) }
                    post("/config") {
                        appConfig = call.receive<AppConfig>()
                        call.respond(mapOf("ok" to true))
                    }

                    // Multi-platform high-speed downloader
                    post("/media/download") {
                        val req = call.receive<DownloadRequest>()
                        downloader.startDownload(req.url, req.threads)
                        call.respond(mapOf("ok" to true))
                    }
                    get("/media/download/status") {
                        call.respond(downloader.status.value)
                    }
                    post("/media/download/cancel") {
                        downloader.cancelDownload()
                        call.respond(mapOf("ok" to true))
                    }

                    get("/media/videos") {
                        val list = mediaDir.listFiles()
                            ?.filter { it.isFile }
                            ?.sortedByDescending { it.lastModified() }
                            ?.map {
                                VideoItem(
                                    name = it.name,
                                    sizeBytes = it.length(),
                                    url = "/api/v2/media/files/${it.name}",
                                    modifiedAt = it.lastModified()
                                )
                            } ?: emptyList()
                        call.respond(list)
                    }

                    get("/media/files/{filename}") {
                        val name = call.parameters["filename"] ?: return@get call.respond(HttpStatusCode.BadRequest)
                        val file = File(mediaDir, name)
                        if (!file.exists()) {
                            call.respond(HttpStatusCode.NotFound)
                            return@get
                        }
                        call.respondFile(file)
                    }
                    post("/media/upload") {
                        val multipart = call.receiveMultipart()
                        var savedName = ""
                        multipart.forEachPart { part ->
                            if (part is io.ktor.http.content.PartData.FileItem) {
                                val orig = part.originalFileName ?: "video_${System.currentTimeMillis()}.mp4"
                                savedName = orig.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                val dest = File(mediaDir, savedName)
                                part.streamProvider().use { input ->
                                    dest.outputStream().use { output -> input.copyTo(output) }
                                }
                            }
                            part.dispose()
                        }
                        call.respond(mapOf("ok" to savedName.isNotEmpty(), "fileName" to savedName))
                    }
                    post("/media/save/{filename}") {
                        val name = call.parameters["filename"] ?: return@post call.respond(HttpStatusCode.BadRequest)
                        val file = File(mediaDir, name)
                        if (!file.exists()) {
                            call.respond(HttpStatusCode.NotFound, mapOf("error" to "Không tìm thấy file"))
                            return@post
                        }
                        val values = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, name)
                            put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, "Movies/VietsubAI")
                            }
                        }
                        val resolver = this@VietsubServer.context.contentResolver
                        val uri = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                        if (uri != null) {
                            resolver.openOutputStream(uri)?.use { out ->
                                file.inputStream().use { it.copyTo(out) }
                            }
                        }
                        call.respond(mapOf("ok" to (uri != null)))
                    }

                    // Jobs
                    post("/jobs/start") {
                        val req = call.receive<JobStartRequest>()
                        val id = UUID.randomUUID().toString().take(8)
                        val job = JobStatus(
                            jobId = id,
                            status = "running",
                            progress = 10,
                            stage = "Đang tách âm thanh 16kHz..."
                        )
                        jobs[id] = job

                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val videoFile = File(mediaDir, req.videoName)
                                val pcmFile = File(mediaDir, "${id}_audio.pcm")
                                val extracted = if (videoFile.exists()) mediaEngine.extractAudio16kPcm(videoFile, pcmFile) else false

                                jobs[id] = jobs[id]!!.copy(progress = 50, stage = "Đang nhận diện giọng nói (Whisper)...")
                                val modelFile = File(this@VietsubServer.context.filesDir, "models/ggml-base.bin")
                                if (!modelFile.exists()) {
                                    modelFile.parentFile?.mkdirs()
                                    try {
                                        this@VietsubServer.context.assets.open("models/ggml-base.bin").use { input ->
                                            modelFile.outputStream().use { output -> input.copyTo(output) }
                                        }
                                    } catch (_: Exception) { }
                                }
                                val parsedLines = mutableListOf<DialogueLine>()

                                if (extracted && pcmFile.exists() && modelFile.exists() && WhisperNative.isLibraryLoaded()) {
                                    val samples = mediaEngine.readPcmAsFloatArray(pcmFile)
                                    val ctx = WhisperNative.initContext(modelFile.absolutePath)
                                    if (ctx != 0L) {
                                        val rawText = WhisperNative.transcribeAudio(ctx, samples, 4, req.targetLanguage, null)
                                        WhisperNative.freeContext(ctx)
                                        rawText.lines().filter { it.isNotBlank() }.forEachIndexed { idx, line ->
                                            parsedLines.add(DialogueLine(id = idx + 1, startMs = idx * 3000L, endMs = (idx + 1) * 3000L, originalText = line.trim()))
                                        }
                                    }
                                }

                                jobs[id] = jobs[id]!!.copy(
                                    status = "completed",
                                    progress = 100,
                                    stage = "Hoàn tất trích xuất (${parsedLines.size} dòng)",
                                    lines = parsedLines
                                )
                            } catch (e: Exception) {
                                jobs[id] = jobs[id]!!.copy(status = "failed", stage = e.message ?: "Lỗi trích xuất")
                            }
                        }

                        call.respond(job)
                    }
                    get("/jobs/list") {
                        call.respond(jobs.values.toList())
                    }
                    get("/jobs/{jobId}") {
                        val id = call.parameters["jobId"] ?: return@get call.respond(HttpStatusCode.BadRequest)
                        val job = jobs[id] ?: return@get call.respond(HttpStatusCode.NotFound)
                        call.respond(job)
                    }
                    post("/jobs/{jobId}/lines") {
                        val id = call.parameters["jobId"] ?: return@post call.respond(HttpStatusCode.BadRequest)
                        val req = call.receive<UpdateLinesRequest>()
                        val existing = jobs[id] ?: JobStatus(jobId = id, status = "ready", progress = 100)
                        val updated = existing.copy(lines = req.lines)
                        jobs[id] = updated
                        call.respond(mapOf("ok" to true, "count" to req.lines.size))
                    }
                    get("/jobs/{jobId}/srt") {
                        val id = call.parameters["jobId"] ?: return@get call.respond(HttpStatusCode.BadRequest)
                        val srtFile = File(mediaDir, "$id.srt")
                        val lines = jobs[id]?.lines ?: emptyList()
                        mediaEngine.writeSrt(lines, srtFile)
                        call.response.header(
                            HttpHeaders.ContentDisposition,
                            ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, "$id.srt").toString()
                        )
                        call.respondFile(srtFile)
                    }
                    post("/jobs/{jobId}/export") {
                        val id = call.parameters["jobId"] ?: return@post call.respond(HttpStatusCode.BadRequest)
                        val req = call.receive<ExportRequest>()
                        val inputFile = File(mediaDir, req.videoName)
                        val outName = "vietsub_${id}_${System.currentTimeMillis()}.mp4"
                        val outputFile = File(mediaDir, outName)
                        val srtFile = File(mediaDir, "$id.srt")

                        val lines = jobs[id]?.lines ?: emptyList()
                        if (req.burnSubtitles && lines.isNotEmpty()) {
                            mediaEngine.writeSrt(lines, srtFile)
                        }

                        val cmd = mediaEngine.buildExportCommand(
                            inputVideo = inputFile,
                            outputVideo = outputFile,
                            srtFile = if (req.burnSubtitles && srtFile.exists()) srtFile else null,
                            ttsAudio = null,
                            enableDucking = req.enableDucking
                        )
                        val executed = if (inputFile.exists()) mediaEngine.executeFfmpeg(cmd) else false

                        call.respond(
                            mapOf(
                                "ok" to true,
                                "executed" to executed,
                                "outputUrl" to "/api/v2/media/files/$outName",
                                "command" to cmd
                            )
                        )
                    }
                    post("/ai/gemini-models") {
                        val body = call.receive<Map<String, String>>()
                        val apiKey = body["apiKey"]?.trim().orEmpty()
                        if (apiKey.isBlank()) {
                            call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Vui lòng nhập API Key"))
                            return@post
                        }
                        val url = "https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey"
                        val client = okhttp3.OkHttpClient()
                        val httpReq = okhttp3.Request.Builder().url(url).get().build()
                        val respText = client.newCall(httpReq).execute().use { it.body?.string() ?: "" }
                        val models = Regex("\"name\"\\s*:\\s*\"models/([^\"]+)\"")
                            .findAll(respText)
                            .map { it.groupValues[1] }
                            .filter { it.startsWith("gemini") }
                            .distinct()
                            .toList()
                        call.respond(mapOf("ok" to true, "models" to models))
                    }
                    post("/ai/translate") {
                        val req = call.receive<TranslateRequest>()
                        if (appConfig.geminiApiKey.isBlank()) {
                            call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Chưa cấu hình Gemini API Key"))
                            return@post
                        }
                        val prompt = "Dịch các câu thoại sau từ ${req.sourceLanguage} sang ${req.targetLanguage} (phong cách: ${req.genre}), giữ nguyên định dạng:\n" +
                            req.lines.joinToString("\n") { "${it.id}|${it.originalText}" }
                        val bodyJson = """{"contents":[{"parts":[{"text":${Json.encodeToString(kotlinx.serialization.serializer<String>(), prompt)}}]}]}"""
                        val url = "https://generativelanguage.googleapis.com/v1beta/models/${appConfig.geminiModel}:generateContent?key=${appConfig.geminiApiKey}"
                        val client = okhttp3.OkHttpClient()
                        val mediaType = "application/json; charset=utf-8".toMediaType()
                        val httpReq = okhttp3.Request.Builder().url(url).post(bodyJson.toRequestBody(mediaType)).build()
                        val respText = client.newCall(httpReq).execute().use { it.body?.string() ?: "" }
                        call.respond(mapOf("ok" to true, "raw" to respText))
                    }
                    post("/ai/tts") {
                        val req = call.receive<TtsRequest>()
                        val audioName = "tts_${System.currentTimeMillis()}.wav"
                        call.respond(
                            mapOf(
                                "ok" to true,
                                "voice" to req.voice,
                                "audioUrl" to "/api/v2/media/files/$audioName"
                            )
                        )
                    }
                }
            }
        }.start(wait = false)
    }

    fun stop() {
        server?.stop(500, 1000)
        server = null
    }

    private suspend fun serveAsset(call: ApplicationCall, assetPath: String, contentType: ContentType) {
        try {
            val bytes = context.assets.open(assetPath).use { it.readBytes() }
            call.respondBytes(bytes, contentType)
        } catch (e: Exception) {
            call.respond(HttpStatusCode.NotFound)
        }
    }
}
