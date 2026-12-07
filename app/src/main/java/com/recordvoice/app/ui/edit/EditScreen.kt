package com.recordvoice.app.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recordvoice.app.R
import com.recordvoice.app.core.di.appViewModelFactory
import com.recordvoice.app.data.local.Recording
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    recordingId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditViewModel = viewModel(
        factory = appViewModelFactory { EditViewModel(it, recordingId) }
    )
) {
    val title by viewModel.title.collectAsState()
    val description by viewModel.description.collectAsState()
    val category by viewModel.category.collectAsState()
    val favorite by viewModel.favorite.collectAsState()
    val validationError by viewModel.validationError.collectAsState()
    val saved by viewModel.saved.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.saved)
    val scope = rememberCoroutineScope()

    LaunchedEffect(saved) {
        if (saved) {
            snackbarHostState.showSnackbar(savedMessage)
            onSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.edit_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = viewModel::setTitle,
                label = { Text(stringResource(R.string.edit_field_title)) },
                isError = validationError,
                supportingText = if (validationError) {
                    { Text(stringResource(R.string.edit_error_title)) }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            androidx.compose.foundation.horizontalscroll.HorizontalScroll(
                Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Recording.Categories.ALL.forEach { cat ->
                        FilterChip(
                            onClick = { viewModel.setCategory(cat) },
                            label = { Text(categoryLabel(cat)) },
                            selected = category == cat,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = if (category == cat)
                                    MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = if (category == cat)
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = description,
                onValueChange = viewModel::setDescription,
                label = { Text(stringResource(R.string.edit_field_description)) },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                minLines = 4
            )
            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.edit_field_favorite))
                    Text(
                        if (favorite) "به علاقه‌مندی‌ها افزوده شده" else "در علاقه‌مندی‌ها نیست",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = favorite, onCheckedChange = viewModel::setFavorite)
            }

            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = viewModel::save,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.edit_save))
                }
                Button(onClick = onBack, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.edit_cancel))
                }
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
