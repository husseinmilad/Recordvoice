package com.recordvoice.app.core.audio

import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import java.io.File

/**
 * Wrapper around [MediaPlayer] for local audio playback with progress
 * callbacks. Used by the player screen. Call [release] when done to free
 * the underlying resource.
 */
class AudioPlayer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var positionCallback: ((Long, Long, Boolean) -> Unit)? = null
    private var completionCallback: (() -> Unit)? = null

    /** (currentMs, durationMs, isPlaying) */
    fun setPositionCallback(callback: ((Long, Long, Boolean) -> Unit)?) {
        positionCallback = callback
    }

    fun setCompletionCallback(callback: (() -> Unit)?) {
        completionCallback = callback
    }

    /** Prepare and start playback of [file]. Returns false on failure. */
    fun play(file: File): Boolean {
        if (!file.exists()) return false
        release()
        val mp = MediaPlayer()
        try {
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener {
                mp.start()
                emitPosition()
                startProgressLoop()
            }
            mp.setOnCompletionListener {
                stopProgressLoop()
                positionCallback?.invoke(mp.duration.toLong(), mp.duration.toLong(), false)
                completionCallback?.invoke()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopProgressLoop()
                completionCallback?.invoke()
                true
            }
            mp.prepareAsync()
            player = mp
            return true
        } catch (e: Exception) {
            try { mp.release() } catch (_: Exception) { }
            player = null
            return false
        }
    }

    fun pause() {
        player?.let { if (it.isPlaying) it.pause() }
        emitPosition()
    }

    fun resume() {
        player?.let { if (!it.isPlaying) it.start() }
        emitPosition()
        startProgressLoop()
    }

    fun seekTo(ms: Long) {
        player?.let {
            if (it.isPlaying) {
                it.seekTo(ms.toInt())
                it.start()
            } else {
                it.seekTo(ms.toInt())
            }
            emitPosition()
        }
    }

    val isPlaying: Boolean get() = player?.isPlaying == true

    fun currentPosition(): Long = player?.currentPosition?.toLong() ?: 0L

    fun duration(): Long = player?.duration?.toLong() ?: 0L

    fun release() {
        stopProgressLoop()
        player?.let {
            try { it.release() } catch (_: Exception) { }
        }
        player = null
    }

    private fun startProgressLoop() {
        stopProgressLoop()
        val runnable = object : Runnable {
            override fun run() {
                emitPosition()
                mainHandler.postDelayed(this, 200)
            }
        }
        progressRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopProgressLoop() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private var progressRunnable: Runnable? = null

    private fun emitPosition() {
        val mp = player ?: return
        positionCallback?.invoke(
            mp.currentPosition.toLong(),
            mp.duration.toLong(),
            mp.isPlaying
        )
    }
}
