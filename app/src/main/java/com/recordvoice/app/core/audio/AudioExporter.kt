package com.recordvoice.app.core.audio

import io.github.yuroyami.kiteaudio.codec.AudioKodec
import io.github.yuroyami.kiteaudio.codec.DecodeOptions
import io.github.yuroyami.kiteaudio.codec.EncodeTarget
import io.github.yuroyami.kiteaudio.codec.Pcm
import io.github.yuroyami.kiteaudio.core.AudioFormat
import java.io.File

enum class AudioExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String
) {
    M4A("m4a", "audio/mp4", "M4A"),
    MP3("mp3", "audio/mpeg", "MP3"),
    WAV("wav", "audio/wav", "WAV"),
    FLAC("flac", "audio/flac", "FLAC"),
    OGG("ogg", "audio/ogg", "OGG (Vorbis)")
}

/**
 * Converts existing AAC/M4A recordings to common audio formats entirely
 * on-device. No network service or external application is required.
 */
object AudioExporter {
    private const val MAX_INPUT_BYTES = 96L * 1024L * 1024L
    private const val MAX_DECODE_BYTES = 256L * 1024L * 1024L

    fun export(source: File, format: AudioExportFormat): ByteArray {
        require(source.isFile && source.length() > 0L) { "فایل ضبط‌شده پیدا نشد." }
        if (format == AudioExportFormat.M4A) return source.readBytes()
        require(source.length() <= MAX_INPUT_BYTES) {
            "حجم فایل برای تبدیل مستقیم زیاد است؛ فایل‌های طولانی را به چند بخش تقسیم کنید."
        }

        val input = source.readBytes()
        val decoded = AudioKodec.decode(
            input,
            DecodeOptions(maxAllocationBytes = MAX_DECODE_BYTES)
        )
        val target = when (format) {
            AudioExportFormat.MP3 -> EncodeTarget.mp3(bitrate = 192_000)
            AudioExportFormat.WAV -> EncodeTarget.wav(bitDepth = 16)
            AudioExportFormat.FLAC -> EncodeTarget.flac(bitDepth = 16)
            AudioExportFormat.OGG -> EncodeTarget.vorbis(quality = 4f)
            AudioExportFormat.M4A -> error("M4A is copied without conversion")
        }

        if (format == AudioExportFormat.MP3 &&
            decoded.format.sampleRate !in setOf(32_000, 44_100, 48_000)
        ) {
            require(decoded.format.channels in 1..2) {
                "برای تبدیل MP3، فایل باید تک‌کاناله یا دوکاناله باشد."
            }
            val converted = Pcm.resample(
                decoded.samples,
                decoded.format.channels,
                decoded.format.sampleRate,
                44_100
            )
            return AudioKodec.encode(
                converted,
                AudioFormat(44_100, decoded.format.channels),
                target
            )
        }
        return AudioKodec.encode(decoded, target)
    }
}
