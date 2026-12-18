package com.vietsub.ai.core

import com.vietsub.ai.model.DialogueLine
import java.io.File
import java.util.Locale

class MediaEngine {

    fun writeSrt(lines: List<DialogueLine>, srtFile: File) {
        val sb = StringBuilder()
        lines.forEachIndexed { index, line ->
            sb.append(index + 1).append('\n')
            sb.append(formatSrtTime(line.startMs))
                .append(" --> ")
                .append(formatSrtTime(line.endMs))
                .append('\n')
            sb.append(line.translatedText.ifBlank { line.originalText }).append("\n\n")
        }
        srtFile.writeText(sb.toString(), Charsets.UTF_8)
    }

    fun buildExportCommand(
        inputVideo: File,
        outputVideo: File,
        srtFile: File?,
        ttsAudio: File?,
        enableDucking: Boolean
    ): String {
        val inputs = StringBuilder("-y -i \"${inputVideo.absolutePath}\"")
        if (ttsAudio != null && ttsAudio.exists()) {
            inputs.append(" -i \"${ttsAudio.absolutePath}\"")
        }

        val vf = if (srtFile != null && srtFile.exists()) {
            "-vf \"subtitles='${srtFile.absolutePath}':force_style='FontSize=20,PrimaryColour=&HFFFFFF&'\""
        } else ""

        val af = if (ttsAudio != null && ttsAudio.exists()) {
            if (enableDucking) {
                "-filter_complex \"[0:a][1:a]sidechaincompress=threshold=0.02:ratio=6:attack=50:release=300[bg];[bg][1:a]amix=inputs=2:duration=first[aout]\" -map 0:v -map \"[aout]\""
            } else {
                "-filter_complex \"[0:a][1:a]amix=inputs=2:duration=first[aout]\" -map 0:v -map \"[aout]\""
            }
        } else ""

        return "$inputs $vf $af -c:v libx264 -preset ultrafast -c:a aac \"${outputVideo.absolutePath}\""
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun extractAudio16kPcm(inputVideo: File, outputPcm: File): Boolean {
        val cmd = "-y -i \"${inputVideo.absolutePath}\" -vn -acodec pcm_s16le -ar 16000 -ac 1 -f s16le \"${outputPcm.absolutePath}\""
        return executeFfmpeg(cmd)
    }

    fun readPcmAsFloatArray(pcmFile: File): FloatArray {
        val bytes = pcmFile.readBytes()
        val count = bytes.size / 2
        val floats = FloatArray(count)
        for (i in 0 until count) {
            val lo = bytes[i * 2].toInt() and 0xFF
            val hi = bytes[i * 2 + 1].toInt()
            val sample = (hi shl 8) or lo
            floats[i] = sample / 32768.0f
        }
        return floats
    }

    fun executeFfmpeg(command: String): Boolean {
        return try {
            val cls = Class.forName("com.arthenica.ffmpegkit.FFmpegKit")
            val method = cls.getMethod("execute", String::class.java)
            method.invoke(null, command)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun formatSrtTime(ms: Long): String {
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val remMs = ms % 1000
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", h, m, s, remMs)
    }
}
