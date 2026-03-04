package com.hashtagsuggest.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hashtagsuggest.app.viewmodel.OnboardingViewModel
import com.hashtagsuggest.ui.R

/**
 * Schermata di Onboarding per l'inserimento del sessionid.
 * 
 * @param viewModel ViewModel per la gestione dello stato
 * @param onOnboardingCompleted Callback quando l'onboarding è completato
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onOnboardingCompleted: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val sessionIdInput by viewModel.sessionIdInput.collectAsState()
    val dsUserIdInput by viewModel.dsUserIdInput.collectAsState()
    
    var showHelpDialog by remember { mutableStateOf(false) }

    // Gestisci stato successo
    LaunchedEffect(state) {
        if (state is OnboardingViewModel.OnboardingState.Success) {
            onOnboardingCompleted()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Benvenuto") },
                actions = {
                    TextButton(onClick = { showHelpDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Aiuto")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Titolo
            Text(
                text = "Configura la tua Sessione Instagram",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Per utilizzare l'app hai bisogno del tuo sessionid di Instagram. " +
                       "Questo metodo è più sicuro del login diretto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Card con istruzioni
            InstructionCard(
                step = 1,
                title = "Apri Chrome sul PC",
                description = "Vai su instagram.com e accedi al tuo account"
            )

            InstructionCard(
                step = 2,
                title = "Apri gli Strumenti di Sviluppo",
                description = "Premi F12 o clicca con il tasto destro → Ispeziona"
            )

            InstructionCard(
                step = 3,
                title = "Trova i Cookie",
                description = "Vai su Application → Cookies → https://instagram.com"
            )

            InstructionCard(
                step = 4,
                title = "Copia i Valori",
                description = "Copia sessionid, ds_user_id e csrftoken"
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Campi input
            OutlinedTextField(
                value = sessionIdInput,
                onValueChange = viewModel::onSessionIdChange,
                label = { Text("Cookie String o Session ID") },
                placeholder = { Text("sessionid=XXX; ds_user_id=YYY; ...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            OutlinedTextField(
                value = dsUserIdInput,
                onValueChange = viewModel::onDsUserIdChange,
                label = { Text("Il tuo ID Utente (ds_user_id)") },
                placeholder = { Text("1234567890") },
                modifier = Modifier.fillMaxWidth()
            )

            // Messaggio di errore
            if (state is OnboardingViewModel.OnboardingState.Error) {
                val errorMessage = (state as OnboardingViewModel.OnboardingState.Error).message
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pulsanti
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showHelpDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Aiuto")
                }

                Button(
                    onClick = { viewModel.verifyAndSaveSession() },
                    modifier = Modifier.weight(2f),
                    enabled = state !is OnboardingViewModel.OnboardingState.Verifying
                ) {
                    if (state is OnboardingViewModel.OnboardingState.Verifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Verifica e Salva")
                    }
                }
            }
        }
    }

    // Dialog aiuto
    if (showHelpDialog) {
        HelpDialog(onDismiss = { showHelpDialog = false })
    }
}

@Composable
private fun InstructionCard(
    step: Int,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Numero step
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = step.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Come ottenere il Session ID") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Metodo 1: Chrome DevTools",
                    fontWeight = FontWeight.Bold
                )
                Text("1. Apri Chrome sul PC e vai su instagram.com")
                Text("2. Accedi al tuo account")
                Text("3. Premi F12 per aprire gli Strumenti di Sviluppo")
                Text("4. Vai su Application → Cookies")
                Text("5. Seleziona https://instagram.com")
                Text("6. Cerca 'sessionid' e copia il valore")

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Metodo 2: Estensione EditThisCookie",
                    fontWeight = FontWeight.Bold
                )
                Text("1. Installa l'estensione 'EditThisCookie' su Chrome")
                Text("2. Vai su instagram.com e accedi")
                Text("3. Clicca sull'icona dell'estensione")
                Text("4. Cerca 'sessionid' e copia il valore")

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "⚠️ Importante:",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text("Non condividere mai il tuo sessionid! " +
                     "È come la password del tuo account.")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Ho Capito")
            }
        }
    )
}
