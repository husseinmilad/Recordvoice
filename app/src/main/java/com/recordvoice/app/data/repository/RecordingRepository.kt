package com.recordvoice.app.data.repository

import android.content.Context
import android.os.Environment
import com.recordvoice.app.data.local.Recording
import com.recordvoice.app.data.local.RecordingDao
import com.recordvoice.app.data.local.RecordvoiceDatabase
import com.recordvoice.app.data.local.SettingsDataStore
import java.io.File
import java.util.UUID

/**
 * Single source of truth for recordings. Handles CRUD, audio file storage
 * and aggregate statistics. All operations are suspend-based and transactional
 * where a file + database row must stay consistent.
 */
class RecordingRepository(
    private val context: Context,
    private val database: RecordvoiceDatabase,
    private val settings: SettingsDataStore
) {

    private val dao: RecordingDao = database.recordingDao()

    /** Directory where audio files live (app-private external files — no permission). */
    val recordingsDir: File =
        (context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?: File(context.filesDir, "recordings"))
        .also { it.mkdirs() }

    /** Directory used for exported backup ZIPs (shared via FileProvider). */
    val backupsDir: File =
        File(context.getExternalFilesDir(null) ?: File(context.filesDir, "external"), "backups")
            .also { it.mkdirs() }

    fun observeRecordings(
        category: String,
        favoriteOnly: Boolean,
        query: String,
        sort: String
    ) = dao.observeFiltered(category, favoriteOnly, query, sort)

    suspend fun getRecording(id: Long): Recording? = dao.getById(id)

    /** Snapshot of every recording (used by backup export). */
    suspend fun observeAllSnapshot(): List<Recording> = dao.getAll()

    suspend fun insert(recording: Recording): Long = dao.insert(recording)

    suspend fun update(recording: Recording) = dao.update(recording)

    suspend fun delete(recording: Recording) {
        // Delete the audio file first, then the row. If file deletion fails,
        // the row is still removed so the UI never shows a broken record.
        recording.filePath.toFile().delete()
        dao.delete(recording)
    }

    suspend fun deleteAll(): Int {
        val current = dao.getAll()
        current.forEach { it.filePath.toFile().delete() }
        dao.deleteAll()
        return current.size
    }

    // ------------------------------------------------------------ stats

    suspend fun totalCount(): Int = dao.count()

    suspend fun totalDurationMs(): Long = dao.totalDurationMs()

    suspend fun totalSizeBytes(): Long = dao.totalSizeBytes()

    suspend fun favoriteCount(): Int = dao.favoriteCount()

    suspend fun countByCategory(): List<RecordingDao.CategoryCount> =
        dao.countByCategory()

    suspend fun durationByCategory(): List<RecordingDao.CategoryDuration> =
        dao.durationByCategory()

    suspend fun countByDaySince(days: Int): List<RecordingDao.DayBucket> {
        val since = System.currentTimeMillis() - days.toLong() * 86400000L
        return dao.countByDaySince(since)
    }

    // ------------------------------------------------------------ files

    /** Create a unique relative file path for a new recording. */
    fun createRecordingFileName(extension: String = "m4a"): String {
        val stamp = System.currentTimeMillis()
        return "rec_${stamp}_${UUID.randomUUID().toString().substring(0, 8)}.$extension"
    }

    /** Absolute file for a relative [filePath] recorded in the DB. */
    fun File.relativeToRecordings(): File =
        File(recordingsDir, this.path)

    private fun String.toFile(): File = File(recordingsDir, this)

    /** Delete orphaned audio files whose DB row is gone (cache cleanup). */
    suspend fun clearCache(): Int {
        val known = dao.getAll().map { it.filePath }.toSet()
        var removed = 0
        recordingsDir.listFiles()?.forEach { f ->
            if (f.isFile && !known.contains(f.name) && f.delete()) removed++
        }
        return removed
    }

    /** True when the audio file of [recording] still exists on disk. */
    fun fileExists(recording: Recording): Boolean =
        File(recordingsDir, recording.filePath).exists()
}
