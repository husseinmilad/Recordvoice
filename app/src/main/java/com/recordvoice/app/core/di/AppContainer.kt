package com.recordvoice.app.core.di

import android.content.Context
import com.recordvoice.app.data.backup.BackupManager
import com.recordvoice.app.data.local.RecordvoiceDatabase
import com.recordvoice.app.data.local.SettingsDataStore
import com.recordvoice.app.data.repository.RecordingRepository
import com.recordvoice.app.domain.usecase.StatsUseCase

/**
 * Simple manual dependency container (no DI framework needed for this scale).
 * Created once in [com.recordvoice.app.ui.MainActivity] and shared via a
 * composition-local holder so screens get repository / use cases.
 */
class AppContainer(context: Context) {
    val database: RecordvoiceDatabase = RecordvoiceDatabase.getInstance(context)
    val settings: SettingsDataStore = SettingsDataStore(context)
    val repository: RecordingRepository = RecordingRepository(context.applicationContext, database, settings)
    val backupManager: BackupManager = BackupManager(repository)
    val statsUseCase: StatsUseCase = StatsUseCase(repository)
}
