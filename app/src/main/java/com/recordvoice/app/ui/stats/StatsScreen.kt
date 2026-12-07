package com.recordvoice.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recordvoice.app.R
import com.recordvoice.app.core.di.appViewModelFactory
import com.recordvoice.app.core.util.PersianFormat
import com.recordvoice.app.data.local.Recording
import com.recordvoice.app.domain.model.StatsData
import com.recordvoice.app.ui.common.EmptyState
import com.recordvoice.app.ui.common.SectionTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    onOpenPlayer: (Long) -> Unit,
    viewModel: StatsViewModel = viewModel(factory = appViewModelFactory(::StatsViewModel))
) {
    val stats by viewModel.stats.collectAsState()
    val loading by viewModel.loading.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.stats_title)) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (loading && stats == StatsData.EMPTY) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (stats.totalCount == 0) {
                EmptyState(
                    title = stringResource(R.string.stats_empty),
                    modifier = Modifier.padding(top = 40.dp)
                )
            } else {
                StatCards(stats)

                Spacer(Modifier.height(24.dp))

                SectionTitle(stringResource(R.string.stats_by_category))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        val counts = stats.categoryCounts
                        val maxCount = counts.maxOf { it.value.toInt() }.coerceAtLeast(1)
                        counts.forEach { stat ->
                            CategoryRow(
                                label = categoryLabel(stat.key),
                                value = stat.value.toInt(),
                                fraction = stat.value.toFloat() / maxCount
                            )
                            if (stat !== counts.last()) Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                SectionTitle(stringResource(R.string.stats_by_day))
                DayChart(dayBuckets = stats.dayBuckets)
            }
        }
    }
}

@Composable
private fun StatCards(stats: StatsData) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            value = stats.totalCount.toString(),
            label = stringResource(R.string.stats_total_recordings),
            modifier = Modifier.weight(1f)
        )
        StatCard(
            value = PersianFormat.toPersianDigits(
                PersianFormat.formatDurationMs(stats.totalDurationMs)
            ),
            label = stringResource(R.string.stats_total_duration),
            modifier = Modifier.weight(1.2f)
        )
    }
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            value = PersianFormat.toPersianDigits(
                PersianFormat.formatSize(stats.totalSizeBytes)
            ),
            label = stringResource(R.string.stats_total_size),
            modifier = Modifier.weight(1.2f)
        )
        StatCard(
            value = stats.favoriteCount.toString(),
            label = stringResource(R.string.stats_favorites),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun CategoryRow(label: String, value: Int, fraction: Float) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                value.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

/** Bar chart of recordings created over the last 30 days (Canvas-drawn). */
@Composable
private fun DayChart(dayBuckets: List<StatsData.DayBucket>) {
    val todayBucket = Math.floorDiv(System.currentTimeMillis(), 86400000L)
    val bars = List(30) { i ->
        val bucket = todayBucket - (29 - i)
        val count = dayBuckets.firstOrNull { it.dayBucket == bucket }?.count ?: 0
        Pair(bucket, count)
    }
    val maxCount = bars.maxOf { it.second }.coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val barWidth = size.width / bars.size
                val gap = barWidth * 0.3f
                val usable = size.width - gap
                bars.forEachIndexed { i, (_, count) ->
                    if (count <= 0) return@forEachIndexed
                    val barHeight = (count.toFloat() / maxCount) * size.height * 0.85
                    val x = i * barWidth + (barWidth - gap) / 2
                    val y = size.height - barHeight
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x.toFloat(), y.toFloat()),
                        size = Size(gap.toFloat(), barHeight.toFloat()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "آخرین " + stringResource(R.string.stats_by_day),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "بزرگترین: ${PersianFormat.toPersianDigits(maxCount.toString())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun categoryLabel(category: String): String = when (category) {
    Recording.Categories.VOICE -> "صدای ضبط‌شده"
    Recording.Categories.MUSIC -> "موسیقی"
    Recording.Categories.NOTE -> "یادداشت"
    Recording.Categories.INTERVIEW -> "مصاحبه"
    Recording.Categories.MEETING -> "جلسات"
    else -> "دیگر"
}
