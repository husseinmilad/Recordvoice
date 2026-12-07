package com.recordvoice.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recordvoice.app.core.di.AppContainer
import com.recordvoice.app.domain.model.StatsData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Stats dashboard state, populated from [StatsUseCase] aggregation. */
class StatsViewModel(container: AppContainer) : ViewModel() {

    private val statsUseCase = container.statsUseCase

    private val _stats = MutableStateFlow(StatsData.EMPTY)
    val stats = _stats.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            _stats.value = statsUseCase(recentDays = 30)
            _loading.value = false
        }
    }
}
