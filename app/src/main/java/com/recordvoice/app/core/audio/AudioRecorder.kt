package com.recordvoice.app.core.audio

import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.io.File

/** Result of a finished recording session. */
data class RecordingResult(
    val file: File,
    val durationMs: Long,
    val sizeBytes: Long
)

/**
 * Thin wrapper around [MediaRecorder] with pause/resume support (API 24+)
 * and a tick callback for the timer UI. All calls happen on the main
 * thread; the session tracks its own state so invalid calls are ignored.
 */
class AudioRecorder {

    enum class State { IDLE, RECORDING, PAUSED }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recorder: MediaRecorder? = null
    private var state = State.IDLE
    private var currentFile: File? = null
    private var tickCallback: ((Long) -> Unit)? = null
    private var errorCallback: ((String) -> Unit)? = null
    private var tickRunnable: Runnable? = null

    val isRecording: Boolean get() = state != State.IDLE

    /** Set/clear the timer tick callback (invoked every 200ms while active). */
    fun setTickCallback(callback: ((Long) -> Unit)?) {
        tickCallback = callback
    }

    fun setErrorCallback(callback: ((String) -> Unit)?) {
        errorCallback = callback
    }

    /**
     * Start recording into [file]. Throws if already busy or the recorder
     * cannot be prepared (e.g. microphone unavailable).
     */
    fun start(file: File) {
        check(state == State.IDLE) { "Recorder is busy" }
        val rec = MediaRecorder()
        currentFile = file
        lastError = null
        try {
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(file.absolutePath)
            rec.setOnErrorListener { _, what, extra ->
                mainHandler.post { handleError("Recorder error $what/$extra") }
            }
            rec.prepare()
            rec.start()
            recorder = rec
            state = State.RECORDING
            startTicking()
        } catch (e: Exception) {
            releaseQuietly(rec)
            recorder = null
            currentFile = null
            state = State.IDLE
            file.delete()
            throw e
        }
    }

    fun pause() {
        if (state != State.RECORDING) return
        try {
            recorder?.pause()
            state = State.PAUSED
        } catch (_: RuntimeException) {
            handleError("Recorder pause failed")
        }
    }

    fun resume() {
        if (state != State.PAUSED) return
        try {
            recorder?.resume()
            state = State.RECORDING
            startTicking()
        } catch (_: RuntimeException) {
            handleError("Recorder resume failed")
        }
    }

    /**
     * Stop the session. If [cancel] is true the file is deleted and the
     * session is discarded (returns null). Otherwise the accurate duration
     * and file size are returned.
     */
    fun stop(cancel: Boolean = false): RecordingResult? {
        val rec = recorder ?: return null
        try {
            rec.stop()
        } catch (_: RuntimeException) {
            // stop() failed (e.g. no valid audio data) — discard.
            releaseQuietly(rec)
            recorder = null
            stopTicking()
            state = State.IDLE
            currentFile?.delete()
            currentFile = null
            return null
        }
        releaseQuietly(rec)
        recorder = null
        stopTicking()
        state = State.IDLE

        val file = currentFile ?: return null
        if (cancel) {
            file.delete()
            currentFile = null
            return null
        }
        val durationMs = readDurationMs(file)
        val sizeBytes = file.length()
        currentFile = null
        return RecordingResult(file = file, durationMs = durationMs, sizeBytes = sizeBytes)
    }

    fun release() {
        releaseQuietly(recorder)
        recorder = null
        stopTicking()
        currentFile?.delete()
        currentFile = null
        state = State.IDLE
    }

    var lastError: String? = null
        private set

    private fun handleError(message: String) {
        releaseQuietly(recorder)
        recorder = null
        stopTicking()
        state = State.IDLE
        currentFile?.delete()
        currentFile = null
        lastError = message
        errorCallback?.invoke(message)
    }

    private fun startTicking() {
        stopTicking()
        val runnable = object : Runnable {
            override fun run() {
                if (state == State.RECORDING) {
                    tickCallback?.invoke(System.currentTimeMillis())
                    mainHandler.postDelayed(this, 200)
                }
            }
        }
        tickRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopTicking() {
        tickRunnable?.let { mainHandler.removeCallbacks(it) }
        tickRunnable = null
    }

    private fun releaseQuietly(rec: MediaRecorder?) {
        try { rec?.release() } catch (_: Exception) { }
    }

    /** Duration in ms read from the recorded file. */
    private fun readDurationMs(file: File): Long {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(file.absolutePath)
            val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?: return 0L
            raw.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
