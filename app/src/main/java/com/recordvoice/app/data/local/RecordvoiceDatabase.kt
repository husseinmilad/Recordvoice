package com.recordvoice.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database for recording metadata. Audio files are stored as files in
 * the app's external files directory; the database only holds metadata and
 * relative paths.
 */
@Database(
    entities = [Recording::class],
    version = 1,
    exportSchema = false
)
abstract class RecordvoiceDatabase : RoomDatabase() {

    abstract fun recordingDao(): RecordingDao

    companion object {
        @Volatile
        private var INSTANCE: RecordvoiceDatabase? = null

        fun getInstance(context: Context): RecordvoiceDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RecordvoiceDatabase::class.java,
                    "recordvoice.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
