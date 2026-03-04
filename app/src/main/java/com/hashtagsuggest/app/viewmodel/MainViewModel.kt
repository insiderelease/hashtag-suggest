package com.hashtagsuggest.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hashtagsuggest.data.local.session.SessionManager
import com.hashtagsuggest.data.local.session.SessionManager.SessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel principale per gestire lo stato globale dell'app.
 * 
 * Gestisce:
 * - Verifica sessione all'avvio
 * - Navigazione iniziale (Splash -> Onboarding o Home)
 * - Stato di autenticazione
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val sessionManager: SessionManager
) : ViewModel() {

    /**
     * Stati possibili dell'app all'avvio.
     */
    sealed class AppState {
        object Loading : AppState()
        object NeedsOnboarding : AppState() // Nessuna sessione o sessione invalida
        object Ready : AppState() // Sessione valida
        data class SessionExpired(val daysSinceLastUse: Int) : AppState()
    }

    private val _appState = MutableStateFlow<AppState>(AppState.Loading)
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    init {
        checkSession()
    }

    /**
     * Verifica lo stato della sessione all'avvio.
     */
    private fun checkSession() {
        viewModelScope.launch {
            val sessionState = sessionManager.sessionState.value
            
            _appState.value = when (sessionState) {
                is SessionState.Valid -> {
                    // Verifica se la sessione sta per scadere (> 20 giorni)
                    val daysSinceLastUse = sessionManager.getDaysSinceLastUse()
                    if (daysSinceLastUse > 20) {
                        AppState.SessionExpired(daysSinceLastUse)
                    } else {
                        AppState.Ready
                    }
                }
                is SessionState.Expired -> {
                    AppState.SessionExpired(sessionManager.getDaysSinceLastUse())
                }
                is SessionState.Invalid,
                SessionState.NoSession -> {
                    AppState.NeedsOnboarding
                }
            }
            
            Timber.d("Stato app: ${_appState.value}")
        }
    }

    /**
     * Chiamato quando l'onboarding è completato con successo.
     */
    fun onOnboardingCompleted() {
        _appState.value = AppState.Ready
    }

    /**
     * Chiamato quando la sessione viene cancellata.
     */
    fun onSessionCleared() {
        _appState.value = AppState.NeedsOnboarding
    }
}
