package com.hashtagsuggest.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hashtagsuggest.data.local.session.SessionManager
import com.hashtagsuggest.data.model.user.InstagramUser
import com.hashtagsuggest.domain.model.ScanHistory
import com.hashtagsuggest.domain.model.ScanResult
import com.hashtagsuggest.domain.model.ScanStatus
import com.hashtagsuggest.domain.repository.HashtagRepository
import com.hashtagsuggest.domain.repository.InstagramRepository
import com.hashtagsuggest.domain.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel per la schermata di scansione.
 * 
 * Gestisce:
 * - Esecuzione della scansione
 * - Stato della scansione (idle, scanning, paused, finished, error)
 * - Log delle operazioni
 * - Salvataggio risultati
 */
@HiltViewModel
class ScanViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val instagramRepository: InstagramRepository,
    private val hashtagRepository: HashtagRepository,
    private val scanRepository: ScanRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    /**
     * Stato della schermata di scansione.
     */
    data class ScanUiState(
        val status: ScanStatus = ScanStatus.IDLE,
        val hashtagName: String = "",
        val hashtagId: String = "",
        val progress: Int = 0,
        val total: Int = 0,
        val currentUsername: String = "",
        val users: List<InstagramUser> = emptyList(),
        val logs: List<String> = emptyList(),
        val errorMessage: String? = null,
        val requestCount: Int = 0,
        val isNearLimit: Boolean = false
    )

    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    // Job della scansione corrente (per poterla cancellare)
    private var scanJob: Job? = null

    // ID della scansione corrente
    private var currentScanId: String? = null

    init {
        // Recupera l'hashtag dagli argomenti di navigazione
        val hashtagId: String = savedStateHandle["hashtagId"] ?: ""
        val hashtagName: String = savedStateHandle["hashtagName"] ?: ""
        
        _state.value = _state.value.copy(
            hashtagId = hashtagId,
            hashtagName = hashtagName
        )
    }

    /**
     * Avvia la scansione.
     */
    fun startScan() {
        if (scanJob?.isActive == true) return

        // Reset contatore richieste
        sessionManager.resetRequestCount()

        // Crea la scansione nel database
        viewModelScope.launch {
            val scan = ScanHistory.create(
                hashtagId = _state.value.hashtagId,
                hashtagName = _state.value.hashtagName
            )
            currentScanId = scan.id
            scanRepository.saveScan(scan)
        }

        _state.value = _state.value.copy(
            status = ScanStatus.SCANNING,
            progress = 0,
            users = emptyList(),
            logs = emptyList(),
            errorMessage = null
        )

        addLog("Avvio scansione per #${_state.value.hashtagName}")

        scanJob = viewModelScope.launch {
            instagramRepository.scanHashtag(_state.value.hashtagName)
                .catch { e ->
                    Timber.e(e, "Errore durante la scansione")
                    handleError(e.message ?: "Errore durante la scansione")
                }
                .collect { result ->
                    handleScanResult(result)
                }
        }
    }

    /**
     * Mette in pausa la scansione.
     */
    fun pauseScan() {
        scanJob?.cancel()
        _state.value = _state.value.copy(status = ScanStatus.PAUSED)
        addLog("Scansione in pausa")
        
        // Aggiorna la scansione nel database
        updateScanInDb()
    }

    /**
     * Riprende la scansione.
     */
    fun resumeScan() {
        startScan()
    }

    /**
     * Annulla la scansione.
     */
    fun cancelScan() {
        scanJob?.cancel()
        _state.value = _state.value.copy(status = ScanStatus.IDLE)
        addLog("Scansione annullata")
        
        // Aggiorna la scansione nel database
        updateScanInDb()
    }

    /**
     * Gestisce i risultati della scansione.
     */
    private fun handleScanResult(result: ScanResult) {
        when (result) {
            is ScanResult.Loading -> {
                addLog("Connessione a Instagram…")
            }
            is ScanResult.UsersFound -> {
                addLog("Trovati ${result.count} utenti")
                _state.value = _state.value.copy(total = result.count)
            }
            is ScanResult.Progress -> {
                _state.value = _state.value.copy(
                    progress = result.current,
                    currentUsername = result.currentUsername
                )
            }
            is ScanResult.UserProcessed -> {
                val updatedUsers = _state.value.users + result.user
                _state.value = _state.value.copy(users = updatedUsers)
                addLog("Processato @${result.user.username}")
            }
            is ScanResult.Warning -> {
                addLog("⚠️ ${result.message}")
                _state.value = _state.value.copy(isNearLimit = true)
            }
            is ScanResult.Success -> {
                _state.value = _state.value.copy(
                    status = ScanStatus.FINISHED,
                    users = result.users
                )
                addLog("✅ Scansione completata! ${result.users.size} utenti trovati")
                
                // Salva i risultati
                saveScanResults()
            }
            is ScanResult.Error -> {
                handleError(result.message)
            }
        }

        // Aggiorna contatore richieste
        _state.value = _state.value.copy(
            requestCount = sessionManager.getRequestCount()
        )
    }

    /**
     * Gestisce gli errori.
     */
    private fun handleError(message: String) {
        _state.value = _state.value.copy(
            status = ScanStatus.ERROR,
            errorMessage = message
        )
        addLog("❌ Errore: $message")
        
        // Aggiorna la scansione nel database
        updateScanInDb(errorMessage = message)
    }

    /**
     * Aggiunge un messaggio al log.
     */
    private fun addLog(message: String) {
        val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        val logEntry = "[$timestamp] $message"
        
        // Mantieni solo gli ultimi 10 log
        val updatedLogs = (_state.value.logs + logEntry).takeLast(10)
        _state.value = _state.value.copy(logs = updatedLogs)
    }

    /**
     * Salva i risultati della scansione.
     */
    private fun saveScanResults() {
        viewModelScope.launch {
            currentScanId?.let { scanId ->
                // Salva gli utenti
                scanRepository.saveScanUsers(scanId, _state.value.users)
                
                // Aggiorna la scansione
                updateScanInDb()
                
                // Aggiorna l'hashtag con le statistiche
                hashtagRepository.getHashtag(_state.value.hashtagId)?.let { hashtag ->
                    val updatedHashtag = hashtag.copy(
                        lastScan = System.currentTimeMillis(),
                        scanCount = hashtag.scanCount + 1,
                        totalUsersFound = hashtag.totalUsersFound + _state.value.users.size
                    )
                    hashtagRepository.updateHashtag(updatedHashtag)
                }
            }
        }
    }

    /**
     * Aggiorna la scansione nel database.
     */
    private fun updateScanInDb(errorMessage: String? = null) {
        viewModelScope.launch {
            currentScanId?.let { scanId ->
                val scan = scanRepository.getScan(scanId)
                scan?.let {
                    val updatedScan = it.copy(
                        status = _state.value.status,
                        completedAt = if (_state.value.status == ScanStatus.FINISHED) 
                            System.currentTimeMillis() else null,
                        totalUsersFound = _state.value.total,
                        totalUsersProcessed = _state.value.users.size,
                        errorMessage = errorMessage
                    )
                    scanRepository.updateScan(updatedScan)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
    }
}
