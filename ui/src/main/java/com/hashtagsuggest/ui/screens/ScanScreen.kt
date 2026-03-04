package com.hashtagsuggest.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hashtagsuggest.app.viewmodel.ScanViewModel
import com.hashtagsuggest.domain.model.ScanStatus

/**
 * Schermata di scansione con progresso e log.
 * 
 * @param viewModel ViewModel per la gestione della scansione
 * @param onNavigateBack Callback per tornare indietro
 * @param onScanComplete Callback quando la scansione è completata
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    onNavigateBack: () -> Unit,
    onScanComplete: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showCancelDialog by remember { mutableStateOf(false) }

    // Gestisci completamento scansione
    LaunchedEffect(state.status) {
        if (state.status == ScanStatus.FINISHED) {
            // Naviga ai risultati dopo un breve delay
            kotlinx.coroutines.delay(1000)
            // onScanComplete(scanId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scansione: #${state.hashtagName}") },
                navigationIcon = {
                    IconButton(onClick = { 
                        if (state.status == ScanStatus.SCANNING) {
                            showCancelDialog = true
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Indietro")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Stato scansione
            StatusCard(state)

            // Progress bar
            if (state.status == ScanStatus.SCANNING || state.status == ScanStatus.PAUSED) {
                Column {
                    LinearProgressIndicator(
                        progress = { state.progressPercent },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${state.progress} / ${state.total} utenti",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Contatore richieste
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.isNearLimit) 
                        MaterialTheme.colorScheme.errorContainer 
                    else 
                        MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Richieste API")
                    Text(
                        text = "${state.requestCount} / 80",
                        fontWeight = FontWeight.Bold,
                        color = if (state.isNearLimit) 
                            MaterialTheme.colorScheme.error 
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Log
            Card(
                modifier = Modifier.weight(1f),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Log",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.logs) { log ->
                            Text(
                                text = log,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Pulsanti azione
            ActionButtons(
                status = state.status,
                onStart = { viewModel.startScan() },
                onPause = { viewModel.pauseScan() },
                onResume = { viewModel.resumeScan() },
                onCancel = { showCancelDialog = true }
            )
        }
    }

    // Dialog conferma annullamento
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Annullare la scansione?") },
            text = { Text("I progressi correnti andranno persi.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.cancelScan()
                        showCancelDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Annulla Scansione")
                }
            },
            dismissButton = {
                Button(onClick = { showCancelDialog = false }) {
                    Text("Continua")
                }
            }
        )
    }
}

@Composable
private fun StatusCard(state: com.hashtagsuggest.app.viewmodel.ScanViewModel.ScanUiState) {
    val (icon, title, color) = when (state.status) {
        ScanStatus.IDLE -> Triple(
            Icons.Default.PlayArrow,
            "Pronto per iniziare",
            MaterialTheme.colorScheme.primary
        )
        ScanStatus.SCANNING -> Triple(
            Icons.Default.PlayArrow,
            "Scansione in corso…",
            MaterialTheme.colorScheme.primary
        )
        ScanStatus.PAUSED -> Triple(
            Icons.Default.Pause,
            "Scansione in pausa",
            MaterialTheme.colorScheme.tertiary
        )
        ScanStatus.FINISHED -> Triple(
            Icons.Default.CheckCircle,
            "Scansione completata!",
            MaterialTheme.colorScheme.primary
        )
        ScanStatus.ERROR -> Triple(
            Icons.Default.Error,
            "Errore durante la scansione",
            MaterialTheme.colorScheme.error
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                if (state.currentUsername.isNotBlank() && state.status == ScanStatus.SCANNING) {
                    Text(
                        text = "Analizzando @${state.currentUsername}…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.status == ScanStatus.SCANNING) {
                CircularProgressIndicator(
                    modifier = Modifier.height(24.dp),
                    strokeWidth = 2.dp
                )
            }
        }
    }

    // Warning limite richieste
    AnimatedVisibility(
        visible = state.isNearLimit,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Ti stai avvicinando al limite di richieste",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun ActionButtons(
    status: ScanStatus,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (status) {
            ScanStatus.IDLE -> {
                Button(
                    onClick = onStart,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text("Avvia Scansione")
                }
            }
            ScanStatus.SCANNING -> {
                FilledTonalButton(
                    onClick = onPause,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Pause, contentDescription = null)
                    Text("Pausa")
                }
                TextButton(onClick = onCancel) {
                    Icon(Icons.Default.Cancel, contentDescription = null)
                    Text("Annulla")
                }
            }
            ScanStatus.PAUSED -> {
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text("Riprendi")
                }
                TextButton(onClick = onCancel) {
                    Icon(Icons.Default.Cancel, contentDescription = null)
                    Text("Annulla")
                }
            }
            ScanStatus.FINISHED, ScanStatus.ERROR -> {
                Button(
                    onClick = onStart,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text("Nuova Scansione")
                }
            }
        }
    }
}
