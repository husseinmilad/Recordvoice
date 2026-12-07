package com.recordvoice.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordingDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(recording: Recording): Long

    @Update
    suspend fun update(recording: Recording)

    @Delete
    suspend fun delete(recording: Recording)

    @Query("DELETE FROM recordings")
    suspend fun deleteAll()

    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Recording>>

    /** Filtered + sorted listing (server-side filtering for efficiency). */
    @Query(
        """
        SELECT * FROM recordings
        WHERE (:category = 'all' OR category = :category)
          AND (:favoriteOnly = 0 OR favorite = 1)
          AND (:query = '' OR title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')
        ORDER BY
          CASE WHEN :sort = 'newest' THEN createdAt END DESC,
          CASE WHEN :sort = 'oldest' THEN createdAt END ASC,
          CASE WHEN :sort = 'duration' THEN durationMs END DESC,
          CASE WHEN :sort = 'name' THEN title COLLATE NOCASE END ASC,
          createdAt DESC
        """
    )
    fun observeFiltered(
        category: String,
        favoriteOnly: Boolean,
        query: String,
        sort: String
    ): Flow<List<Recording>>

    @Query("SELECT * FROM recordings WHERE id = :id")
    suspend fun getById(id: Long): Recording?

    @Query("SELECT * FROM recordings")
    suspend fun getAll(): List<Recording>

    @Query("SELECT COUNT(*) FROM recordings")
    suspend fun count(): Int

    @Query("SELECT COALESCE(SUM(durationMs), 0) FROM recordings")
    suspend fun totalDurationMs(): Long

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM recordings")
    suspend fun totalSizeBytes(): Long

    @Query("SELECT COUNT(*) FROM recordings WHERE favorite = 1")
    suspend fun favoriteCount(): Int

    /** Count grouped by category: returns rows of (category, count). */
    @Query("SELECT category, COUNT(*) AS c FROM recordings GROUP BY category ORDER BY c DESC")
    suspend fun countByCategory(): List<CategoryCount>

    /** Duration grouped by category: returns rows of (category, totalMs). */
    @Query(
        "SELECT category, COALESCE(SUM(durationMs), 0) AS d FROM recordings " +
            "GROUP BY category ORDER BY d DESC"
    )
    suspend fun durationByCategory(): List<CategoryDuration>

    /** Recordings created on each of the last [days] days (epoch day buckets). */
    @Query(
        """
        SELECT (createdAt / 86400000) AS dayBucket, COUNT(*) AS c
        FROM recordings
        WHERE createdAt >= :sinceMillis
        GROUP BY dayBucket
        ORDER BY dayBucket ASC
        """
    )
    suspend fun countByDaySince(sinceMillis: Long): List<DayBucket>

    data class CategoryCount(val category: String, val c: Int)
    data class CategoryDuration(val category: String, val d: Long)
    data class DayBucket(val dayBucket: Long, val c: Int)
}
