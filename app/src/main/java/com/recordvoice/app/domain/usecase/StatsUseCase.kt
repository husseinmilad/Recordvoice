package com.recordvoice.app.domain.usecase

import com.recordvoice.app.data.repository.RecordingRepository
import com.recordvoice.app.domain.model.StatsData

/**
 * Builds the aggregated statistics dashboard from the repository.
 * Pure aggregation — no UI knowledge — so it is unit-testable.
 */
class StatsUseCase(private val repository: RecordingRepository) {

    suspend operator fun invoke(recentDays: Int = 30): StatsData {
        if (repository.totalCount() == 0) return StatsData.EMPTY
        return StatsData(
            totalCount = repository.totalCount(),
            totalDurationMs = repository.totalDurationMs(),
            totalSizeBytes = repository.totalSizeBytes(),
            favoriteCount = repository.favoriteCount(),
            categoryCounts = repository.countByCategory().map {
                StatsData.CategoryStat(it.category, it.c.toLong())
            },
            categoryDurations = repository.durationByCategory().map {
                StatsData.CategoryStat(it.category, it.d)
            },
            dayBuckets = repository.countByDaySince(recentDays).map {
                StatsData.DayBucket(it.dayBucket, it.c)
            }
        )
    }
}
