package com.recordvoice.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recordvoice.app.core.di.AppContainer
import com.recordvoice.app.data.local.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Settings screen state: appearance prefs + storage management. */
class SettingsViewModel(container: AppContainer) : ViewModel() {

    private val repository = container.repository
    private val settings = container.settings

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode = _themeMode.asStateFlow()

    private val _persianDigits = MutableStateFlow(true)
    val persianDigits = _persianDigits.asStateFlow()

    private val _storagePath = MutableStateFlow("")
    val storagePath = _storagePath.asStateFlow()

    private val _storageSummary = MutableStateFlow("")
    val storageSummary = _storageSummary.asStateFlow()

    private val _version = MutableStateFlow(com.recordvoice.app.BuildConfig.VERSION_NAME)
    val version = _version.asStateFlow()

    init {
        viewModelScope.launch {
            settings.themeMode.collect { _themeMode.value = it }
        }
        viewModelScope.launch {
            settings.persianDigits.collect { _persianDigits.value = it }
        }
        viewModelScope.launch {
            _storagePath.value = repository.recordingsDir.absolutePath
            refreshStorageSummary()
        }
    }

    fun refreshStorageSummary() {
        viewModelScope.launch {
            val count = repository.totalCount()
            val size = repository.totalSizeBytes()
            _storageSummary.value =
                "تعداد: $count · حجم: ${com.recordvoice.app.core.util.PersianFormat.formatSize(size)}"
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setPersianDigits(enabled: Boolean) {
        _persianDigits.value = enabled
        viewModelScope.launch { settings.setPersianDigits(enabled) }
    }

    suspend fun clearCache(): Int = repository.clearCache()

    suspend fun clearAllData(): Int = repository.deleteAll()
}
