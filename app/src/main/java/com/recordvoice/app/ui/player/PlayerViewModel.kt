package com.recordvoice.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recordvoice.app.core.audio.AudioPlayer
import com.recordvoice.app.core.audio.AudioExporter
import com.recordvoice.app.core.audio.AudioExportFormat
import com.recordvoice.app.core.di.AppContainer
import com.recordvoice.app.data.local.Recording
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

/**
 * Player screen state: loads a recording, drives [AudioPlayer] and exposes
 * playback progress plus delete/share actions.
 */
class PlayerViewModel(container: AppContainer, private val recordingId: Long) : ViewModel() {

    private val repository = container.repository
    private val player = AudioPlayer()

    private val _recording = MutableStateFlow<Recording?>(null)
    val recording = _recording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs = _durationMs.asStateFlow()

    private val _fileMissing = MutableStateFlow(false)
    val fileMissing = _fileMissing.asStateFlow()

    private val _showDeleteConfirm = MutableStateFlow(false)
    val showDeleteConfirm = _showDeleteConfirm.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting = _isExporting.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    /** Observed by the screen to trigger navigation after deletion. */
    val deleted = _deleted.asStateFlow()

    init {
        player.setPositionCallback { pos, dur, playing ->
            _positionMs.value = pos
            _durationMs.value = dur
            _isPlaying.value = playing
        }
        player.setCompletionCallback {
            _isPlaying.value = false
            _positionMs.value = _durationMs.value
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            val rec = repository.getRecording(recordingId)
            _recording.value = rec
            if (rec == null) return@launch
            val file = File(repository.recordingsDir, rec.filePath)
            _fileMissing.value = !file.exists()
            if (file.exists()) {
                player.play(file)
            }
        }
    }

    fun togglePlayPause() {
        val rec = _recording.value ?: return
        val file = File(repository.recordingsDir, rec.filePath)
        if (file.exists()) {
            if (player.isPlaying) player.pause() else player.resume()
        } else {
            _fileMissing.value = true
        }
    }

    fun seek(ms: Long) {
        player.seekTo(ms)
    }

    fun requestDelete() {
        _showDeleteConfirm.value = true
    }

    fun dismissDelete() {
        _showDeleteConfirm.value = false
    }

    fun confirmDelete() {
        val rec = _recording.value ?: return
        _showDeleteConfirm.value = false
        viewModelScope.launch {
            repository.delete(rec)
            player.release()
            _deleted.value = true
        }
    }

    /** Creates an export in the requested format entirely on the device. */
    suspend fun exportTo(format: AudioExportFormat, output: OutputStream) {
        val rec = _recording.value ?: error("ضبطی برای خروجی گرفتن انتخاب نشده است.")
        val source = File(repository.recordingsDir, rec.filePath)
        val resumePlayback = player.isPlaying
        // Stop playback (including a pending async start) while MediaCodec/LAME
        // decode the same source file, then restore playback if it was active.
        player.pause()
        _isExporting.value = true
        try {
            withContext(Dispatchers.IO) { AudioExporter.export(source, format, output) }
        } finally {
            if (resumePlayback) player.resume()
            _isExporting.value = false
        }
    }
    /** File to share via FileProvider (null when the file is missing). */
    fun shareFile(): File? {
        val rec = _recording.value ?: return null
        val file = File(repository.recordingsDir, rec.filePath)
        return if (file.exists()) file else null
    }

    override fun onCleared() {
        player.release()
    }
}
