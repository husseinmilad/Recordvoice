package com.recordvoice.app.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recordvoice.app.core.di.AppContainer
import com.recordvoice.app.data.local.Recording
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Edit-recording screen: metadata CRUD (update) with validation. */
class EditViewModel(container: AppContainer, private val recordingId: Long) : ViewModel() {

    private val repository = container.repository

    private val _title = MutableStateFlow("")
    val title = _title.asStateFlow()

    private val _description = MutableStateFlow("")
    val description = _description.asStateFlow()

    private val _category = MutableStateFlow(Recording.Categories.VOICE)
    val category = _category.asStateFlow()

    private val _favorite = MutableStateFlow(false)
    val favorite = _favorite.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded = _loaded.asStateFlow()

    private val _validationError = MutableStateFlow(false)
    val validationError = _validationError.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved = _saved.asStateFlow()

    init {
        viewModelScope.launch {
            val rec = repository.getRecording(recordingId) ?: return@launch
            _title.value = rec.title
            _description.value = rec.description
            _category.value = rec.category
            _favorite.value = rec.favorite
            _loaded.value = true
        }
    }

    fun setTitle(value: String) {
        _title.value = value
        if (value.isNotBlank()) _validationError.value = false
    }

    fun setDescription(value: String) {
        _description.value = value
    }

    fun setCategory(value: String) {
        _category.value = value
    }

    fun setFavorite(value: Boolean) {
        _favorite.value = value
    }

    fun save() {
        if (_title.value.isBlank()) {
            _validationError.value = true
            return
        }
        viewModelScope.launch {
            val rec = repository.getRecording(recordingId) ?: return@launch
            val updated = rec.copy(
                title = _title.value.trim(),
                description = _description.value.trim(),
                category = _category.value,
                favorite = _favorite.value,
                updatedAt = System.currentTimeMillis()
            )
            repository.update(updated)
            _saved.value = true
        }
    }
}
