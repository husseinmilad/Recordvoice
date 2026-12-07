package com.recordvoice.app.domain.model

/** Aggregated statistics for the dashboard. */
data class StatsData(
    val totalCount: Int,
    val totalDurationMs: Long,
    val totalSizeBytes: Long,
    val favoriteCount: Int,
    val categoryCounts: List<CategoryStat>,
    val categoryDurations: List<CategoryStat>,
    /** Recordings created per day over the recent window (epoch day buckets). */
    val dayBuckets: List<DayBucket>
) {
    data class CategoryStat(val key: String, val value: Long)
    data class DayBucket(val dayBucket: Long, val count: Int)

    companion object {
        val EMPTY = StatsData(0, 0, 0, 0, emptyList(), emptyList(), emptyList())
    }
}
