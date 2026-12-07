package com.recordvoice.app.data.backup

import com.recordvoice.app.data.local.Recording
import com.recordvoice.app.data.repository.RecordingRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Backup & restore of all recordings (metadata + audio files) as a ZIP:
 *   - `manifest.json` : serialized [BackupData]
 *   - `audio/<fileName>` : the original audio file for each recording
 *
 * Import merges entries into the database with fresh row ids and re-copies
 * audio files into the app storage, so backups are portable across devices.
 */
class BackupManager(private val repository: RecordingRepository) {

    @Serializable
    data class BackupData(
        val version: Int = 1,
        val exportedAt: Long,
        val recordings: List<BackupRecording>
    )

    @Serializable
    data class BackupRecording(
        val title: String,
        val description: String,
        val category: String,
        val fileName: String,
        val durationMs: Long,
        val sizeBytes: Long,
        val createdAt: Long,
        val updatedAt: Long,
        val favorite: Boolean
    )

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** Export the full backup into [targetFile]; returns the file written. */
    suspend fun exportToFile(targetFile: File): File {
        targetFile.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(targetFile)).use { zos ->
            val recordings = repository.observeAllSnapshot()
            zos.putNextEntry(ZipEntry("manifest.json"))
            val data = BackupData(
                exportedAt = System.currentTimeMillis(),
                recordings = recordings.map { it.toBackupRecording() }
            )
            zos.write(json.encodeToString(BackupData.serializer(), data).toByteArray())
            zos.closeEntry()

            for (r in recordings) {
                val src = File(repository.recordingsDir, r.filePath)
                if (src.exists()) {
                    zos.putNextEntry(ZipEntry("audio/${r.fileName}"))
                    src.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        return targetFile
    }

    /** Default export location: app backups dir with a timestamped name. */
    suspend fun exportDefault(): File {
        val cal = Calendar.getInstance()
        val name = "recordvoice_backup_%04d%02d%02d_%02d%02d%02d.zip".format(
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), cal.get(Calendar.SECOND)
        )
        return exportToFile(File(repository.backupsDir, name))
    }

    /**
     * Import a backup ZIP. Audio files present in the archive are restored
     * with new unique names; missing audio still imports as metadata-only.
     * Returns the number of imported recordings.
     */
    suspend fun importFromFile(zipFile: File): Int {
        ZipFile(zipFile).use { zip ->
            val manifestEntry = zip.getEntry("manifest.json")
                ?: throw IllegalArgumentException("Backup manifest not found")
            val manifestText = zip.getInputStream(manifestEntry).use {
                String(it.readBytes(), Charsets.UTF_8)
            }
            val data = json.decodeFromString(BackupData.serializer(), manifestText)

            var imported = 0
            for (backup in data.recordings) {
                val audioEntry = zip.getEntry("audio/${backup.fileName}")
                val newFileName = repository.createRecordingFileName(
                    backup.fileName.substringAfterLast('.', "m4a")
                )
                var restoredPath = ""
                if (audioEntry != null) {
                    val dest = File(repository.recordingsDir, newFileName)
                    zip.getInputStream(audioEntry).use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    restoredPath = newFileName
                }
                val now = System.currentTimeMillis()
                val recording = Recording(
                    title = backup.title,
                    description = backup.description,
                    category = backup.category,
                    filePath = restoredPath,
                    fileName = backup.fileName,
                    durationMs = backup.durationMs,
                    sizeBytes = backup.sizeBytes,
                    createdAt = backup.createdAt.ifZeroOrNegative { now },
                    updatedAt = backup.updatedAt.ifZeroOrNegative { now },
                    favorite = backup.favorite
                )
                repository.insert(recording)
                imported++
            }
            return imported
        }
    }

    private fun Recording.toBackupRecording() = BackupRecording(
        title = title,
        description = description,
        category = category,
        fileName = fileName,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        createdAt = createdAt,
        updatedAt = updatedAt,
        favorite = favorite
    )

    private fun Long.ifZeroOrNegative(fallback: () -> Long): Long =
        if (this <= 0) fallback() else this

    companion object {
        fun newSessionTag(): String = UUID.randomUUID().toString().substring(0, 8)
    }
}
