package com.recordvoice.app.ui.backup

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recordvoice.app.core.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/** Backup/restore screen state. */
class BackupViewModel(
    container: AppContainer,
    private val context: Context
) : ViewModel() {

    private val backupManager = container.backupManager
    private val repository = container.repository

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _showImportConfirm = MutableStateFlow(false)
    val showImportConfirm = _showImportConfirm.asStateFlow()

    private var pendingImportUri: Uri? = null

    init {
        viewModelScope.launch {
            val count = repository.totalCount()
            if (count == 0) {
                _message.value = "برای پشتیبان‌گیری، ابتدا ثبت‌هایی ایجاد کنید."
            }
        }
    }

    fun dismissMessage() {
        _message.value = null
        _error.value = null
    }

    /** Export the full backup to the user-selected document [uri]. */
    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            try {
                val tmp = File(context.cacheDir, "recordvoice_export_${System.currentTimeMillis()}.zip")
                backupManager.exportToFile(tmp)
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    tmp.inputStream().use { it.copyTo(output) }
                } ?: throw IllegalStateException("Cannot open output stream")
                tmp.delete()
                _message.value = "پشتیبان با موفقیت ایجاد شد"
            } catch (e: Exception) {
                _error.value = "عملیات پشتیبان‌گیری ناموفق بود"
            } finally {
                _busy.value = false
            }
        }
    }

    fun requestImport(uri: Uri) {
        pendingImportUri = uri
        _showImportConfirm.value = true
    }

    fun dismissImportConfirm() {
        _showImportConfirm.value = false
        pendingImportUri = null
    }

    fun confirmImport() {
        val uri = pendingImportUri ?: return
        _showImportConfirm.value = false
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            try {
                val tmp = File(context.cacheDir, "recordvoice_import_${System.currentTimeMillis()}.zip")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Cannot open input stream")
                val count = backupManager.importFromFile(tmp)
                tmp.delete()
                _message.value = "بازیابی با موفقیت انجام شد ($count ثبت)"
            } catch (e: Exception) {
                _error.value = "عملیات بازیابی ناموفق بود"
            } finally {
                _busy.value = false
                pendingImportUri = null
            }
        }
    }
}
