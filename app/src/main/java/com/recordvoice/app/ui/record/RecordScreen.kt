package com.recordvoice.app.ui.record

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recordvoice.app.R
import com.recordvoice.app.core.di.appViewModelFactory
import com.recordvoice.app.core.util.PersianFormat
import com.recordvoice.app.data.local.Recording
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    viewModel: RecordViewModel = viewModel(factory = appViewModelFactory(::RecordViewModel))
) {
    val state by viewModel.state.collectAsState()
    val title by viewModel.title.collectAsState()
    val description by viewModel.description.collectAsState()
    val category by viewModel.category.collectAsState()
    val elapsed by viewModel.elapsedMs.collectAsState()
    val error by viewModel.error.collectAsState()
    val savedId by viewModel.savedId.collectAsState()

    var snackbarText by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.start()
        else snackbarText = "برای ضبط صدا به مجوز میکروفون نیاز است"
    }

    // Navigate to the player once the recording is saved.
    LaunchedEffect(savedId) {
        val id = savedId
        if (id != null) {
            delay(400)
            viewModel.resetAfterSave()
            onSaved(id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.record_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (state) {
                RecordState.SAVING -> {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.record_saving))
                    }
                }

                RecordState.RECORDING, RecordState.PAUSED -> {
                    RecordingControls(
                        state = state,
                        elapsedMs = elapsed,
                        onPause = viewModel::pause,
                        onResume = viewModel::resume,
                        onStop = viewModel::stopAndSave,
                        onCancel = viewModel::cancel
                    )
                }

                else -> {
                    FormSection(
                        title = title,
                        description = description,
                        category = category,
                        onTitleChange = viewModel::setTitle,
                        onDescriptionChange = viewModel::setDescription,
                        onCategoryChange = viewModel::setCategory
                    )
                    Spacer(Modifier.height(24.dp))
                    RecordButton(
                        onClick = {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) viewModel.start()
                            else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    )
                }
            }
        }
    }

    LaunchedEffect(snackbarText) {
        val text = snackbarText
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            snackbarText = null
        }
    }

    LaunchedEffect(error) {
        error?.let { snackbarText = it }
    }
}

@Composable
private fun RecordingControls(
    state: RecordState,
    elapsedMs: Long,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            PersianFormat.toPersianDigits(PersianFormat.formatDurationMs(elapsedMs)),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (state == RecordState.RECORDING) "در حال ضبط…" else "توقف موقت",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(48.dp))

        if (state == RecordState.RECORDING) {
            RecordControlButton(
                icon = Icons.Default.Pause,
                label = stringResource(R.string.record_pause),
                onClick = onPause
            )
        } else {
            RecordControlButton(
                icon = Icons.Default.PlayArrow,
                label = "ادامه",
                onClick = onResume
            )
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            RecordControlButton(
                icon = Icons.Default.Stop,
                label = stringResource(R.string.record_stop),
                onClick = onStop,
                enabled = true
            )
            RecordControlButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = stringResource(R.string.record_cancel),
                onClick = onCancel
            )
        }
    }
}

@Composable
private fun RecordControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(84.dp),
            shape = androidx.compose.foundation.shape.CircleShape
        ) {
            Icon(icon, contentDescription = null)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FormSection(
    title: String,
    description: String,
    category: String,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = title,
        onValueChange = onTitleChange,
        label = { Text(stringResource(R.string.edit_field_title)) },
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
                    onClick = { onCategoryChange(cat) },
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
        onValueChange = onDescriptionChange,
        label = { Text(stringResource(R.string.edit_field_description)) },
        modifier = Modifier.fillMaxWidth().height(96.dp),
        minLines = 3
    )
}

@Composable
private fun RecordButton(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = androidx.compose.foundation.shape.CircleShape
        ) {
            Text(stringResource(R.string.record_start), fontWeight = FontWeight.Bold)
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
