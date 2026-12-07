package com.recordvoice.app.core.audio

import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import java.io.File

/**
 * Wrapper around [MediaPlayer] for local audio playback with progress
 * callbacks. All state transitions are guarded against the asynchronous
 * prepare/release lifecycle.
 */
class AudioPlayer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var prepared = false
    private var shouldPlay = false
    private var positionCallback: ((Long, Long, Boolean) -> Unit)? = null
    private var completionCallback: (() -> Unit)? = null
    private var progressRunnable: Runnable? = null

    /** (currentMs, durationMs, isPlaying) */
    fun setPositionCallback(callback: ((Long, Long, Boolean) -> Unit)?) {
        positionCallback = callback
    }

    fun setCompletionCallback(callback: (() -> Unit)?) {
        completionCallback = callback
    }

    /** Prepare and start playback of [file]. Returns false on immediate failure. */
    fun play(file: File): Boolean {
        if (!file.exists()) return false
        release()

        val mp = MediaPlayer()
        player = mp
        shouldPlay = true
        try {
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener {
                if (player !== mp) {
                    try { mp.release() } catch (_: Exception) { }
                    return@setOnPreparedListener
                }
                prepared = true
                if (shouldPlay) startPreparedPlayer(mp)
                else emitPosition()
            }
            mp.setOnCompletionListener {
                if (player !== mp) return@setOnCompletionListener
                stopProgressLoop()
                shouldPlay = false
                emitPosition()
                completionCallback?.invoke()
            }
            mp.setOnErrorListener { _, _, _ ->
                if (player === mp) {
                    stopProgressLoop()
                    prepared = false
                    shouldPlay = false
                    player = null
                    try { mp.release() } catch (_: Exception) { }
                    positionCallback?.invoke(0L, 0L, false)
                    completionCallback?.invoke()
                }
                true
            }
            mp.prepareAsync()
            return true
        } catch (_: Exception) {
            if (player === mp) player = null
            prepared = false
            shouldPlay = false
            try { mp.release() } catch (_: Exception) { }
            return false
        }
    }

    fun pause() {
        shouldPlay = false
        val mp = player ?: return
        if (prepared) {
            try {
                if (mp.isPlaying) mp.pause()
                stopProgressLoop()
                emitPosition()
            } catch (_: IllegalStateException) { }
        }
    }

    fun resume() {
        shouldPlay = true
        val mp = player ?: return
        if (!prepared) return
        try {
            if (!mp.isPlaying) {
                if (mp.currentPosition >= mp.duration) mp.seekTo(0)
                startPreparedPlayer(mp)
            }
        } catch (_: IllegalStateException) {
            // The platform may still be transitioning after completion/release.
        }
    }

    fun seekTo(ms: Long) {
        val mp = player ?: return
        if (!prepared) return
        try {
            mp.seekTo(ms.coerceIn(0L, mp.duration.toLong()).toInt())
            emitPosition()
        } catch (_: IllegalStateException) { }
    }

    val isPlaying: Boolean
        get() = if (!prepared) false else try {
            player?.isPlaying == true
        } catch (_: IllegalStateException) {
            false
        }

    fun currentPosition(): Long = if (!prepared) 0L else try {
        player?.currentPosition?.toLong() ?: 0L
    } catch (_: IllegalStateException) {
        0L
    }

    fun duration(): Long = if (!prepared) 0L else try {
        player?.duration?.toLong() ?: 0L
    } catch (_: IllegalStateException) {
        0L
    }

    fun release() {
        stopProgressLoop()
        val old = player
        player = null
        prepared = false
        shouldPlay = false
        try { old?.release() } catch (_: Exception) { }
    }

    private fun startPreparedPlayer(mp: MediaPlayer) {
        if (player !== mp || !prepared || !shouldPlay) return
        try {
            if (!mp.isPlaying) mp.start()
            emitPosition()
            startProgressLoop()
        } catch (_: IllegalStateException) {
            stopProgressLoop()
        }
    }

    private fun startProgressLoop() {
        stopProgressLoop()
        val runnable = object : Runnable {
            override fun run() {
                val mp = player
                if (mp == null || !prepared || !shouldPlay || !isPlaying) {
                    stopProgressLoop()
                    return
                }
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

    private fun emitPosition() {
        val mp = player ?: return
        if (!prepared) return
        try {
            positionCallback?.invoke(
                mp.currentPosition.toLong(),
                mp.duration.toLong(),
                mp.isPlaying
            )
        } catch (_: IllegalStateException) { }
    }
}
