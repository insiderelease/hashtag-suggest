package com.hashtagsuggest.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hashtagsuggest.data.api.InstagramApiService
import com.hashtagsuggest.data.local.session.SessionManager
import com.hashtagsuggest.data.model.session.InstagramSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel per la schermata di onboarding/login.
 * 
 * Gestisce:
 * - Inserimento e verifica del sessionid
 * - Parsing dei cookie
 * - Salvataggio sessione
 * - Creazione backup automatico
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val apiService: InstagramApiService
) : ViewModel() {

    /**
     * Stati della schermata di onboarding.
     */
    sealed class OnboardingState {
        object Idle : OnboardingState()
        object Verifying : OnboardingState()
        object Success : OnboardingState()
        data class Error(val message: String) : OnboardingState()
    }

    private val _state = MutableStateFlow<OnboardingState>(OnboardingState.Idle)
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    // Input dell'utente
    private val _sessionIdInput = MutableStateFlow("")
    val sessionIdInput: StateFlow<String> = _sessionIdInput.asStateFlow()

    private val _dsUserIdInput = MutableStateFlow("")
    val dsUserIdInput: StateFlow<String> = _dsUserIdInput.asStateFlow()

    /**
     * Aggiorna l'input del sessionid.
     */
    fun onSessionIdChange(value: String) {
        _sessionIdInput.value = value
    }

    /**
     * Aggiorna l'input del ds_user_id.
     */
    fun onDsUserIdChange(value: String) {
        _dsUserIdInput.value = value
    }

    /**
     * Verifica e salva la sessione.
     * 
     * @param cookieString Stringa completa dei cookie (opzionale, se l'utente incolla tutto)
     * @param dsUserId ID utente Instagram
     */
    fun verifyAndSaveSession(
        cookieString: String = _sessionIdInput.value,
        dsUserId: String = _dsUserIdInput.value
    ) {
        viewModelScope.launch {
            _state.value = OnboardingState.Verifying

            try {
                // Valida input
                if (cookieString.isBlank()) {
                    _state.value = OnboardingState.Error("Inserisci il sessionid")
                    return@launch
                }

                if (dsUserId.isBlank()) {
                    _state.value = OnboardingState.Error("Inserisci il tuo ID utente")
                    return@launch
                }

                // Estrai i cookie dalla stringa
                val cookies = sessionManager.parseCookies(cookieString)
                val sessionId = cookies["sessionid"]

                if (sessionId.isNullOrBlank()) {
                    _state.value = OnboardingState.Error("Sessionid non trovato nella stringa cookie")
                    return@launch
                }

                // Crea la sessione
                val session = InstagramSession(
                    sessionId = sessionId,
                    dsUserId = dsUserId,
                    csrftoken = cookies["csrftoken"] ?: "",
                    mid = cookies["mid"] ?: "",
                    rur = cookies["rur"],
                    lastVerified = System.currentTimeMillis(),
                    isValid = true
                )

                // Salva la sessione (questo crea anche il backup automatico)
                val result = sessionManager.saveSession(session)

                if (result.isSuccess) {
                    Timber.d("Sessione verificata e salvata con successo")
                    _state.value = OnboardingState.Success
                } else {
                    val error = result.exceptionOrNull()
                    Timber.e(error, "Errore nel salvare la sessione")
                    _state.value = OnboardingState.Error(
                        error?.message ?: "Errore nel salvare la sessione"
                    )
                }

            } catch (e: Exception) {
                Timber.e(e, "Errore nella verifica sessione")
                _state.value = OnboardingState.Error(
                    e.message ?: "Errore durante la verifica"
                )
            }
        }
    }

    /**
     * Verifica la sessione con una chiamata API reale.
     * Questo è opzionale ma raccomandato per confermare che il sessionid funzioni.
     */
    fun verifySessionWithApi() {
        viewModelScope.launch {
            _state.value = OnboardingState.Verifying

            try {
                // Prova a fare una chiamata API di test
                val response = apiService.getWebProfileInfo("instagram")

                if (response.isSuccessful) {
                    Timber.d("Verifica API riuscita")
                    // Continua con il salvataggio
                    verifyAndSaveSession()
                } else {
                    val errorMsg = when (response.code()) {
                        429 -> "Troppe richieste. Attendi prima di riprovare."
                        401 -> "Sessione non valida. Verifica il sessionid."
                        403 -> "Accesso negato. Il sessionid potrebbe essere scaduto."
                        else -> "Errore ${response.code()}: ${response.message()}"
                    }
                    _state.value = OnboardingState.Error(errorMsg)
                }
            } catch (e: Exception) {
                Timber.e(e, "Errore nella verifica API")
                _state.value = OnboardingState.Error(
                    "Errore di rete: ${e.message ?: "Verifica la connessione"}"
                )
            }
        }
    }

    /**
     * Resetta lo stato (utile per riprovare).
     */
    fun resetState() {
        _state.value = OnboardingState.Idle
    }
}
