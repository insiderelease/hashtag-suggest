package com.hashtagsuggest.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hashtagsuggest.app.viewmodel.SettingsViewModel

/**
 * Schermata Impostazioni con backup/restore e opzioni.
 * 
 * @param viewModel ViewModel per la gestione delle impostazioni
 * @param onNavigateBack Callback per tornare indietro
 * @param onSessionCleared Callback quando la sessione viene cancellata
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    onSessionCleared: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    
    var showClearDialog by remember { mutableStateOf(false) }

    // Gestisci messaggi
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    // Gestisci export intent
    LaunchedEffect(state.exportIntent) {
        state.exportIntent?.let { intent ->
            context.startActivity(Intent.createChooser(intent, "Condividi backup"))
            viewModel.consumeExportIntent()
        }
    }

    // Gestisci sessione cancellata
    LaunchedEffect(state.sessionCleared) {
        if (state.sessionCleared) {
            onSessionCleared()
            viewModel.consumeSessionCleared()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Impostazioni") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Indietro")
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
                .verticalScroll(rememberScrollState())
        ) {
            // Sezione Sessione
            SettingsSection(title = "Sessione") {
                // Stato sessione
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.sessionValid)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (state.sessionValid) 
                                    Icons.Default.Info 
                                else 
                                    Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (state.sessionValid)
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else
                                    MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.sessionValid) 
                                    "Sessione attiva" 
                                else 
                                    "Nessuna sessione",
                                fontWeight = FontWeight.Bold,
                                color = if (state.sessionValid)
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else
                                    MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        
                        if (state.sessionValid && state.daysSinceLastUse > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Ultimo utilizzo: ${state.daysSinceLastUse} giorni fa",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            
                            if (state.daysSinceLastUse > 20) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "⚠️ La sessione potrebbe essere scaduta",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Pulsanti backup
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.exportBackup() },
                        modifier = Modifier.weight(1f),
                        enabled = state.sessionValid
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Esporta")
                    }
                    
                    OutlinedButton(
                        onClick = { /* TODO: Import file picker */ },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Importa")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Cancella sessione
                TextButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Cancella Sessione",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // Sezione Info
            SettingsSection(title = "Informazioni") {
                ListItem(
                    headlineContent = { Text("Versione") },
                    supportingContent = { Text(state.appVersion) }
                )
                
                ListItem(
                    headlineContent = { Text("Sviluppato da") },
                    supportingContent = { Text("Hashtag Suggest Team") }
                )
                
                ListItem(
                    headlineContent = { Text("Licenza") },
                    supportingContent = { Text("MIT License") }
                )
            }
        }
    }

    // Dialog conferma cancellazione
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Cancellare la sessione?") },
            text = { 
                Text("Questa azione è irreversibile. Dovrai reinserire il sessionid per utilizzare l'app.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearSession()
                        showClearDialog = false
                    }
                ) {
                    Text("Cancella", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                Button(onClick = { showClearDialog = false }) {
                    Text("Annulla")
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        content()
    }
}
