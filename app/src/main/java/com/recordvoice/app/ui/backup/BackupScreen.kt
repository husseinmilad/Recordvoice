package com.recordvoice.app.ui.backup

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recordvoice.app.R
import com.recordvoice.app.core.di.appViewModelFactory
import com.recordvoice.app.ui.common.ConfirmDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen() {
    val context = LocalContext.current
    val viewModel: BackupViewModel = viewModel(
        factory = appViewModelFactory { BackupViewModel(it, context) }
    )
    val busy by viewModel.busy.collectAsState()
    val message by viewModel.message.collectAsState()
    val error by viewModel.error.collectAsState()
    val showImportConfirm by viewModel.showImportConfirm.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportTo(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.requestImport(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.backup_title)) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            BackupCard(
                icon = Icons.Default.Backup,
                title = stringResource(R.string.backup_export_title),
                description = stringResource(R.string.backup_export_desc),
                buttonLabel = stringResource(R.string.backup_export),
                enabled = !busy,
                onClick = { exportLauncher.launch("recordvoice_backup_${System.currentTimeMillis()}.zip") }
            )
            Spacer(Modifier.height(16.dp))
            BackupCard(
                icon = Icons.Default.Restore,
                title = stringResource(R.string.backup_import_title),
                description = stringResource(R.string.backup_import_desc),
                buttonLabel = stringResource(R.string.backup_import),
                enabled = !busy,
                onClick = {
                    importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                }
            )

            if (busy) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.loading),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    LaunchedEffect(message) {
        val text = message
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            viewModel.dismissMessage()
        }
    }

    LaunchedEffect(error) {
        val text = error
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            viewModel.dismissMessage()
        }
    }


    if (showImportConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.backup_confirm_import_title),
            message = stringResource(R.string.backup_confirm_import_message),
            confirmLabel = stringResource(R.string.backup_confirm_import_ok),
            cancelLabel = stringResource(R.string.cancel),
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::dismissImportConfirm
        )
    }
}

@Composable
private fun BackupCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    buttonLabel: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onClick, enabled = enabled) {
                Text(buttonLabel)
            }
        }
    }
}
