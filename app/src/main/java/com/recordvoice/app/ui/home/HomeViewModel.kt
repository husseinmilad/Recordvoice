package com.recordvoice.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recordvoice.app.core.di.AppContainer
import com.recordvoice.app.data.local.Recording
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Home screen state: list of recordings with live filtering/sorting plus
 * delete confirmation flow.
 */
class HomeViewModel(container: AppContainer) : ViewModel() {

    private val repository = container.repository
    private val settings = container.settings

    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    private val _category = MutableStateFlow(Recording.Categories.VOICE)
    val category = _category.asStateFlow()

    private val _favoriteOnly = MutableStateFlow(false)
    val favoriteOnly = _favoriteOnly.asStateFlow()

    private val _sort = MutableStateFlow("newest")
    val sort = _sort.asStateFlow()

    private val _recordings = MutableStateFlow<List<Recording>>(emptyList())
    val recordings = _recordings.asStateFlow()

    private val _deletionTarget = MutableStateFlow<Recording?>(null)
    val deletionTarget = _deletionTarget.asStateFlow()

    init {
        viewModelScope.launch {
            settings.sortBy.collect { s -> _sort.value = s }
        }
        viewModelScope.launch {
            combine(_query, _category, _favoriteOnly, _sort) { q, c, f, s ->
                FilterParams(q, c, f, s)
            }
                .flatMapLatest { params ->
                    repository.observeRecordings(params.category, params.favorite, params.query, params.sort)
                }
                .collect { list -> _recordings.value = list }
        }
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setCategory(value: String) {
        _category.value = value
    }

    fun setFavoriteOnly(value: Boolean) {
        _favoriteOnly.value = value
    }

    fun setSort(value: String) {
        _sort.value = value
        viewModelScope.launch { settings.setSortBy(value) }
    }

    fun requestDelete(recording: Recording) {
        _deletionTarget.value = recording
    }

    fun confirmDelete() {
        val target = _deletionTarget.value ?: return
        viewModelScope.launch {
            repository.delete(target)
            _deletionTarget.value = null
        }
    }

    fun dismissDelete() {
        _deletionTarget.value = null
    }

    private data class FilterParams(
        val query: String,
        val category: String,
        val favorite: Boolean,
        val sort: String
    )
}
