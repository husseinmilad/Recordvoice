package com.recordvoice.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single voice recording stored locally. Audio files live in the app's
 * external files directory (no storage permission needed); this table keeps
 * the metadata plus the relative file path.
 */
@Entity(tableName = "recordings")
data class Recording(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String,
    /** Relative path of the audio file inside the app's recordings dir. */
    val filePath: String,
    val fileName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val favorite: Boolean = false
) {
    /** Directory name of categories used across the app. */
    object Categories {
        const val VOICE = "voice"
        const val MUSIC = "music"
        const val NOTE = "note"
        const val INTERVIEW = "interview"
        const val MEETING = "meeting"
        const val OTHER = "other"

        val ALL = listOf(VOICE, MUSIC, NOTE, INTERVIEW, MEETING, OTHER)
    }
}
