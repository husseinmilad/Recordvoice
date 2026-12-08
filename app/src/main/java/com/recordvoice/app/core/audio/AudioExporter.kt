package com.recordvoice.app.core.audio

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import net.qiujuer.lame.Lame
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class AudioExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String
) {
    M4A("m4a", "audio/mp4", "M4A (فایل اصلی)"),
    MP3("mp3", "audio/mpeg", "MP3"),
    WAV("wav", "audio/wav", "WAV")
}

/**
 * Converts AAC/M4A recordings to MP3 or PCM WAV on the device.
 * Decoding uses Android MediaCodec; MP3 encoding uses the native LAME library.
 * No network access is used.
 */
object AudioExporter {

    private data class PcmInfo(val sampleRate: Int, val channels: Int)

    fun export(source: File, format: AudioExportFormat, output: OutputStream) {
        require(source.isFile && source.length() > 0L) { "فایل ضبط‌شده پیدا نشد." }
        if (format == AudioExportFormat.M4A) {
            FileInputStream(source).use { it.copyTo(output) }
            output.flush()
            return
        }

        val pcmFile = File.createTempFile("recordvoice_export_", ".pcm", source.parentFile)
        try {
            val info = decodeToPcm16(source, pcmFile)
            when (format) {
                AudioExportFormat.WAV -> writeWav(pcmFile, info, output)
                AudioExportFormat.MP3 -> encodeMp3(pcmFile, info, output)
                AudioExportFormat.M4A -> error("M4A is copied without conversion")
            }
            output.flush()
        } finally {
            pcmFile.delete()
        }
    }

    private fun decodeToPcm16(source: File, pcmFile: File): PcmInfo {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var decoderStarted = false
        var result: PcmInfo? = null

        try {
            extractor.setDataSource(source.absolutePath)
            var audioTrack = -1
            var audioFormat: MediaFormat? = null
            for (index in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(index)
                val mime = candidate.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = index
                    audioFormat = candidate
                    break
                }
            }
            require(audioTrack >= 0) { "مسیر صوتی در فایل پیدا نشد." }
            val selectedFormat = audioFormat ?: error("قالب صوتی در فایل پیدا نشد.")

            extractor.selectTrack(audioTrack)
            val mime = selectedFormat.getString(MediaFormat.KEY_MIME)
                ?: error("قالب صوتی ناشناخته است.")
            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(selectedFormat, null, null, 0)
            codec.start()
            decoderStarted = true

            var inputEnded = false
            var outputEnded = false
            val bufferInfo = MediaCodec.BufferInfo()

            FileOutputStream(pcmFile).use { pcmOutput ->
                while (!outputEnded) {
                    if (!inputEnded) {
                        val inputIndex = codec.dequeueInputBuffer(10_000)
                        if (inputIndex >= 0) {
                            val inputBuffer = codec.getInputBuffer(inputIndex)
                                ?: error("بافر ورودی رمزگشا در دسترس نیست.")
                            inputBuffer.clear()
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inputIndex, 0, 0, 0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputEnded = true
                            } else {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    sampleSize,
                                    extractor.sampleTime,
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }

                    when (val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)) {
                        MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val decodedFormat = codec.outputFormat
                            val sampleRate = decodedFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            val channels = decodedFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            require(sampleRate in 8_000..48_000) {
                                "نرخ نمونه‌برداری این فایل برای خروجی پشتیبانی نمی‌شود."
                            }
                            require(channels in 1..2) {
                                "خروجی فقط از صدای تک‌کاناله یا دوکاناله پشتیبانی می‌کند."
                            }
                            result = PcmInfo(sampleRate, channels)
                        }
                        MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
                        else -> if (outputIndex >= 0) {
                            val outputBuffer = codec.getOutputBuffer(outputIndex)
                            if (bufferInfo.size > 0 && outputBuffer != null) {
                                val format = codec.outputFormat
                                val pcmEncoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                    format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                } else {
                                    AudioFormat.ENCODING_PCM_16BIT
                                }
                                outputBuffer.position(bufferInfo.offset)
                                outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                                writePcm16(outputBuffer.slice().order(ByteOrder.LITTLE_ENDIAN), pcmEncoding, pcmOutput)
                            }
                            outputEnded =
                                (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec.releaseOutputBuffer(outputIndex, false)
                        }
                    }
                }
            }

            val info = result ?: PcmInfo(
                selectedFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                selectedFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            )
            require(pcmFile.length() > 0L) { "فایل صوتی داده‌ای برای تبدیل ندارد." }
            return info
        } finally {
            if (decoderStarted) {
                try { decoder?.stop() } catch (_: Exception) { }
            }
            try { decoder?.release() } catch (_: Exception) { }
            extractor.release()
        }
    }

    private fun writePcm16(buffer: ByteBuffer, encoding: Int, output: OutputStream) {
        when (encoding) {
            AudioFormat.ENCODING_PCM_16BIT -> {
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                output.write(bytes)
            }
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val samples = buffer.remaining() / 4
                val converted = ByteBuffer.allocate(samples * 2).order(ByteOrder.LITTLE_ENDIAN)
                repeat(samples) {
                    val value = buffer.float.coerceIn(-1f, 1f)
                    converted.putShort((value * 32767f).toInt().toShort())
                }
                output.write(converted.array())
            }
            else -> error("کدگذاری PCM این دستگاه پشتیبانی نمی‌شود.")
        }
    }

    private fun writeWav(pcmFile: File, info: PcmInfo, output: OutputStream) {
        val dataSize = pcmFile.length()
        require(dataSize <= 0xFFFF_FFFFL - 36L) { "حجم فایل WAV بیش از حد مجاز است." }
        val byteRate = info.sampleRate * info.channels * 2
        output.write("RIFF".toByteArray(Charsets.US_ASCII))
        output.writeIntLe((36L + dataSize).toInt())
        output.write("WAVEfmt ".toByteArray(Charsets.US_ASCII))
        output.writeIntLe(16)
        output.writeShortLe(1)
        output.writeShortLe(info.channels)
        output.writeIntLe(info.sampleRate)
        output.writeIntLe(byteRate)
        output.writeShortLe(info.channels * 2)
        output.writeShortLe(16)
        output.write("data".toByteArray(Charsets.US_ASCII))
        output.writeIntLe(dataSize.toInt())
        FileInputStream(pcmFile).use { it.copyTo(output) }
    }

    private fun encodeMp3(pcmFile: File, info: PcmInfo, output: OutputStream) {
        val encoder = Lame(
            info.sampleRate,
            info.channels,
            info.sampleRate,
            128,
            Lame.LameModel.AUTO,
            Lame.LameQuality.GOOD
        )
        try {
            FileInputStream(pcmFile).use { input ->
                val samplesPerChannel = 8_192
                val sampleCount = samplesPerChannel * info.channels
                val pcmBytes = ByteArray(sampleCount * 2)
                val pcm = ShortArray(sampleCount)
                val mp3 = ByteArray(encoder.getMp3bufferSize(samplesPerChannel))
                var totalMp3Bytes = 0L
                while (true) {
                    var bytesRead = 0
                    while (bytesRead < pcmBytes.size) {
                        val count = input.read(pcmBytes, bytesRead, pcmBytes.size - bytesRead)
                        if (count < 0) break
                        if (count == 0) continue
                        bytesRead += count
                    }
                    val completeBytes = bytesRead - (bytesRead % (2 * info.channels))
                    if (completeBytes == 0) break
                    val shortsRead = completeBytes / 2
                    val buffer = ByteBuffer.wrap(pcmBytes, 0, completeBytes).order(ByteOrder.LITTLE_ENDIAN)
                    for (index in 0 until shortsRead) pcm[index] = buffer.short
                    val frames = shortsRead / info.channels

                    // LAME's interleaved JNI entry point is for stereo input.
                    // Mono recordings must use lame_encode_buffer(left, right).
                    val encoded = if (info.channels == 1) {
                        encoder.encode(pcm, pcm, frames, mp3)
                    } else {
                        encoder.encodeInterleaved(pcm, frames, mp3)
                    }
                    if (encoded < 0) {
                        throw IOException("رمزگذار MP3 خطا داد (کد $encoded).")
                    }
                    if (encoded > 0) {
                        output.write(mp3, 0, encoded)
                        totalMp3Bytes += encoded
                    }
                    if (completeBytes < pcmBytes.size) break
                }
                val flushed = encoder.flush(mp3)
                if (flushed < 0) {
                    throw IOException("پایان‌بندی فایل MP3 ناموفق بود (کد $flushed).")
                }
                if (flushed > 0) {
                    output.write(mp3, 0, flushed)
                    totalMp3Bytes += flushed
                }
                if (totalMp3Bytes == 0L) {
                    throw IOException("رمزگذار هیچ داده‌ای در فایل MP3 ننوشت.")
                }
            }
        } finally {
            encoder.close()
        }
    }

    private fun OutputStream.writeShortLe(value: Int) {
        write(value and 0xFF)
        write((value ushr 8) and 0xFF)
    }

    private fun OutputStream.writeIntLe(value: Int) {
        write(value and 0xFF)
        write((value ushr 8) and 0xFF)
        write((value ushr 16) and 0xFF)
        write((value ushr 24) and 0xFF)
    }
}
