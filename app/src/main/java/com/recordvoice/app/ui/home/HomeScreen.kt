package com.recordvoice.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Search
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recordvoice.app.R
import com.recordvoice.app.core.di.appViewModelFactory
import com.recordvoice.app.core.di.LocalAppContainer
import com.recordvoice.app.data.local.Recording
import com.recordvoice.app.ui.common.ConfirmDialog
import com.recordvoice.app.ui.common.EmptyState
import com.recordvoice.app.ui.common.RecordingCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onRecordClick: () -> Unit,
    onOpenPlayer: (Long) -> Unit,
    onOpenEdit: (Long) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = appViewModelFactory(::HomeViewModel))
) {
    val recordings by viewModel.recordings.collectAsState()
    val query by viewModel.query.collectAsState()
    val category by viewModel.category.collectAsState()
    val favoriteOnly by viewModel.favoriteOnly.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val deletionTarget by viewModel.deletionTarget.collectAsState()
    val persianDigits by LocalAppContainer.current.settings.persianDigits.collectAsState(initial = true)

    var menuExpanded by remember { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.home_title), fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    ExposedDropdownMenuBox(expanded = menuExpanded, onExpandedChange = {
                        menuExpanded = it
                    }) {
                        OutlinedTextField(
                            value = sortLabel(sort),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.sort_name)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuExpanded) },
                            modifier = Modifier.menuAnchor(),
                            singleLine = true
                        )
                        ExposedDropdownMenu(expanded = menuExpanded, onExpandedChange = {
                            menuExpanded = it
                        }) {
                            SORT_OPTIONS.forEach { (value, labelRes) ->
                                ExposedDropdownMenuItem(
                                    text = { Text(stringResource(labelRes)) },
                                    onClick = {
                                        viewModel.setSort(value)
                                        menuExpanded = false
                                    },
                                    selected = sort == value
                                )
                            }
                        }
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onRecordClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.record_start)) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                label = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipRow(category, favoriteOnly, viewModel)
            }
            Spacer(Modifier.height(4.dp))

            if (recordings.isEmpty()) {
                EmptyState(
                    title = if (query.isNotBlank()) {
                        stringResource(R.string.empty_search)
                    } else {
                        stringResource(R.string.empty_recordings)
                    },
                    hint = if (query.isNotBlank()) null
                    else stringResource(R.string.empty_recordings_hint),
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        bottom = 80.dp
                    )
                ) {
                    items(recordings, key = { it.id }) { recording ->
                        RecordingCard(
                            recording = recording,
                            persianDigits = persianDigits,
                            onPlay = { onOpenPlayer(recording.id) },
                            onEdit = { onOpenEdit(recording.id) },
                            onDelete = { viewModel.requestDelete(recording) }
                        )
                    }
                }
            }
        }
    }

    deletionTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.delete_title),
            message = stringResource(R.string.delete_message),
            confirmLabel = stringResource(R.string.delete_confirm),
            cancelLabel = stringResource(R.string.delete_cancel),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }
}

@Composable
private fun sortLabel(sort: String): String = when (sort) {
    "newest" -> "جدیدترین"
    "oldest" -> "قدیمی‌ترین"
    "duration" -> "مدت ضبط"
    else -> "نام"
}

@Composable
private fun FilterChipRow(
    selected: String,
    favoriteOnly: Boolean,
    viewModel: HomeViewModel
) {
    // Scrollable row of category chips.
    androidx.compose.foundation.horizontalscroll.HorizontalScroll(
        Modifier.fillMaxWidth()
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val categories = listOf("all") + Recording.Categories.ALL
            categories.forEach { cat ->
                val isSelected = cat == selected && !favoriteOnly
                FilterChip(
                    onClick = { viewModel.setCategory(cat) },
                    label = { Text(categoryLabel(cat)) },
                    selected = isSelected,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
            InputChip(
                selected = favoriteOnly,
                onClick = { viewModel.setFavoriteOnly(!favoriteOnly) },
                label = { Text("علاقه‌مندی") },
                colors = InputChipDefaults.inputChipColors(
                    containerColor = if (favoriteOnly) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = if (favoriteOnly) MaterialTheme.colorScheme.onTertiaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun categoryLabel(category: String): String = when (category) {
    "all" -> "همه"
    Recording.Categories.VOICE -> "صدای ضبط‌شده"
    Recording.Categories.MUSIC -> "موسیقی"
    Recording.Categories.NOTE -> "یادداشت"
    Recording.Categories.INTERVIEW -> "مصاحبه"
    Recording.Categories.MEETING -> "جلسات"
    else -> "دیگر"
}

private val SORT_OPTIONS = listOf(
    "newest" to R.string.sort_newest,
    "oldest" to R.string.sort_oldest,
    "duration" to R.string.sort_duration,
    "name" to R.string.sort_name
)
