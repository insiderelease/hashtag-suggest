package com.hashtagsuggest.app.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hashtagsuggest.data.local.session.SessionManager
import com.hashtagsuggest.domain.repository.AppTheme
import com.hashtagsuggest.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel per la schermata Impostazioni.
 * 
 * Gestisce:
 * - Backup/restore sessione
 * - Cancella sessione
 * - Tema app
 * - Informazioni app
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionManager: SessionManager,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    /**
     * Stato della schermata impostazioni.
     */
    data class SettingsState(
        val sessionValid: Boolean = false,
        val daysSinceLastUse: Int = 0,
        val appVersion: String = "",
        val theme: AppTheme = AppTheme.SYSTEM,
        val isLoading: Boolean = false,
        val message: String? = null,
        val exportIntent: Intent? = null,
        val sessionCleared: Boolean = false
    )

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        loadSettings()
    }

    /**
     * Carica le impostazioni iniziali.
     */
    private fun loadSettings() {
        viewModelScope.launch {
            // Stato sessione
            val sessionValid = sessionManager.hasValidSession()
            val daysSinceLastUse = sessionManager.getDaysSinceLastUse()
            
            // Versione app
            val version = try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
            } catch (e: Exception) {
                "1.0.0"
            }
            
            // Tema
            preferencesRepository.getTheme().collect { theme ->
                _state.value = _state.value.copy(
                    sessionValid = sessionValid,
                    daysSinceLastUse = daysSinceLastUse,
                    appVersion = version,
                    theme = theme
                )
            }
        }
    }

    /**
     * Esporta il backup della sessione.
     */
    fun exportBackup() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            
            val result = sessionManager.exportBackup()
            
            if (result.isSuccess) {
                val intent = result.getOrThrow()
                _state.value = _state.value.copy(
                    isLoading = false,
                    exportIntent = intent,
                    message = "Backup creato con successo"
                )
                Timber.d("Backup esportato")
            } else {
                _state.value = _state.value.copy(
                    isLoading = false,
                    message = "Errore nella creazione del backup"
                )
                Timber.e(result.exceptionOrNull(), "Errore nell'esportazione del backup")
            }
        }
    }

    /**
     * Importa un backup della sessione.
     * 
     * @param filePath Path del file JSON di backup
     */
    fun importBackup(filePath: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            
            try {
                val file = java.io.File(filePath)
                val result = sessionManager.importBackup(file)
                
                if (result.isSuccess) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        sessionValid = true,
                        message = "Backup importato con successo"
                    )
                    Timber.d("Backup importato")
                } else {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        message = "Errore nell'importazione del backup"
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    message = "Errore: ${e.message}"
                )
                Timber.e(e, "Errore nell'importazione del backup")
            }
        }
    }

    /**
     * Cancella la sessione corrente.
     */
    fun clearSession() {
        viewModelScope.launch {
            sessionManager.clearSession()
            _state.value = _state.value.copy(
                sessionValid = false,
                sessionCleared = true,
                message = "Sessione cancellata"
            )
            Timber.d("Sessione cancellata")
        }
    }

    /**
     * Cambia il tema dell'app.
     */
    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            preferencesRepository.saveTheme(theme)
            _state.value = _state.value.copy(theme = theme)
        }
    }

    /**
     * Consuma il messaggio (dopo averlo mostrato).
     */
    fun consumeMessage() {
        _state.value = _state.value.copy(message = null)
    }

    /**
     * Consuma l'intent di esportazione.
     */
    fun consumeExportIntent() {
        _state.value = _state.value.copy(exportIntent = null)
    }

    /**
     * Consuma l'evento sessione cancellata.
     */
    fun consumeSessionCleared() {
        _state.value = _state.value.copy(sessionCleared = false)
    }
}
