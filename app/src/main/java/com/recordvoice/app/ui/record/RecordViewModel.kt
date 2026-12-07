package com.recordvoice.app.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recordvoice.app.core.audio.AudioRecorder
import com.recordvoice.app.core.di.AppContainer
import com.recordvoice.app.data.local.Recording
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Recording session states. */
enum class RecordState { IDLE, RECORDING, PAUSED, SAVING, ERROR }

/**
 * Handles the recording session: title/category inputs, timer, start/stop/
 * pause/cancel and persisting the finished recording to Room + disk.
 */
class RecordViewModel(container: AppContainer) : ViewModel() {

    private val repository = container.repository
    private val recorder = AudioRecorder()

    private val _state = MutableStateFlow(RecordState.IDLE)
    val state = _state.asStateFlow()

    private val _title = MutableStateFlow("")
    val title = _title.asStateFlow()

    private val _description = MutableStateFlow("")
    val description = _description.asStateFlow()

    private val _category = MutableStateFlow(Recording.Categories.VOICE)
    val category = _category.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs = _elapsedMs.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    /** Set after a successful save; the screen navigates when it changes. */
    private val _savedId = MutableStateFlow<Long?>(null)
    val savedId = _savedId.asStateFlow()

    private val _savedTitle = MutableStateFlow("")
    val savedTitle = _savedTitle.asStateFlow()

    /** Cold flow combining state+elapsed so the UI can react to ticks. */
    val displayElapsed = _elapsedMs.stateIn(
        viewModelScope, SharingStarted.Eagerly, 0L
    )

    private var sessionStartMs = 0L
    private var pauseStartMs = 0L
    private var pausedTotalMs = 0L

    init {
        recorder.setTickCallback { now ->
            if (_state.value == RecordState.RECORDING) {
                _elapsedMs.value = now - sessionStartMs - pausedTotalMs
            }
        }
        recorder.setErrorCallback {
            _error.value = "ضبط صدا به‌صورت غیرمنتظره متوقف شد"
            _state.value = RecordState.ERROR
        }
    }

    fun setTitle(value: String) {
        _title.value = value
    }

    fun setDescription(value: String) {
        _description.value = value
    }

    fun setCategory(value: String) {
        _category.value = value
    }

    fun dismissError() {
        _error.value = null
    }

    fun start() {
        if (_state.value != RecordState.IDLE && _state.value != RecordState.ERROR) return
        _state.value = RecordState.IDLE
        if (_title.value.isBlank()) {
            _error.value = "برای ضبط، یک عنوان وارد کنید"
            return
        }
        try {
            val fileName = repository.createRecordingFileName("m4a")
            val file = java.io.File(repository.recordingsDir, fileName)
            recorder.start(file)
            sessionStartMs = System.currentTimeMillis()
            pausedTotalMs = 0
            pauseStartMs = 0
            _elapsedMs.value = 0
            _state.value = RecordState.RECORDING
            _error.value = null
        } catch (e: Exception) {
            _error.value = "خطا در راه‌اندازی ضبط صدا"
            _state.value = RecordState.ERROR
        }
    }

    fun pause() {
        if (_state.value != RecordState.RECORDING) return
        recorder.pause()
        pauseStartMs = System.currentTimeMillis()
        _state.value = RecordState.PAUSED
    }

    fun resume() {
        if (_state.value != RecordState.PAUSED) return
        if (pauseStartMs > 0) {
            pausedTotalMs += System.currentTimeMillis() - pauseStartMs
        }
        pauseStartMs = 0
        recorder.resume()
        _state.value = RecordState.RECORDING
    }

    fun stopAndSave() {
        if (_state.value !in setOf(RecordState.RECORDING, RecordState.PAUSED)) return
        _state.value = RecordState.SAVING
        _error.value = null
        val result = recorder.stop(cancel = false)
        if (result == null) {
            _error.value = "خطا در ذخیره‌سازی فایل صوتی"
            _state.value = RecordState.ERROR
            return
        }
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val id = repository.insert(
                    Recording(
                        title = _title.value.trim(),
                        description = _description.value.trim(),
                        category = _category.value,
                        filePath = result.file.name,
                        fileName = result.file.name,
                        durationMs = result.durationMs,
                        sizeBytes = result.sizeBytes,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                _savedId.value = id
                _savedTitle.value = _title.value.trim()
                _state.value = RecordState.IDLE
            } catch (e: Exception) {
                result.file.delete()
                _error.value = "خطا در ذخیره‌سازی ثبت"
                _state.value = RecordState.ERROR
            }
        }
    }

    fun cancel() {
        recorder.stop(cancel = true)
        _state.value = RecordState.IDLE
        _elapsedMs.value = 0
        _error.value = null
    }

    fun resetAfterSave() {
        _savedId.value = null
        _title.value = ""
        _description.value = ""
        _category.value = Recording.Categories.VOICE
        _elapsedMs.value = 0
    }

    override fun onCleared() {
        recorder.release()
    }
}
