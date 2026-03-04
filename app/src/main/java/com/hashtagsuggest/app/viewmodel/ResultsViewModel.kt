package com.hashtagsuggest.app.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hashtagsuggest.data.model.user.InstagramUser
import com.hashtagsuggest.data.model.user.UserFilters
import com.hashtagsuggest.domain.repository.PreferencesRepository
import com.hashtagsuggest.domain.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel per la schermata dei risultati.
 * 
 * Gestisce:
 * - Visualizzazione utenti trovati
     * Filtri e ordinamento
 * - Apertura profili Instagram
 */
@HiltViewModel
class ResultsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val scanRepository: ScanRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    /**
     * Tipo di ordinamento.
     */
    enum class SortType {
        RATIO_DESC,           // Ratio decrescente
        FOLLOWERS_DESC,       // Followers decrescente
        LAST_POST_RECENT,     // Ultimo post più recente
        USERNAME_ASC          // Username A-Z
    }

    /**
     * Stato della schermata risultati.
     */
    data class ResultsState(
        val users: List<InstagramUser> = emptyList(),
        val filteredUsers: List<InstagramUser> = emptyList(),
        val filters: UserFilters = UserFilters(),
        val sortType: SortType = SortType.RATIO_DESC,
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val showFiltersDialog: Boolean = false,
        val viewMode: ViewMode = ViewMode.LIST
    )

    /**
     * Modalità di visualizzazione.
     */
    enum class ViewMode {
        LIST, GRID
    }

    private val _state = MutableStateFlow(ResultsState())
    val state: StateFlow<ResultsState> = _state.asStateFlow()

    // ID della scansione
    private val scanId: String = savedStateHandle["scanId"] ?: ""

    init {
        loadUsers()
        loadFilters()
    }

    /**
     * Carica gli utenti della scansione.
     */
    private fun loadUsers() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            
            try {
                val users = scanRepository.getScanUsers(scanId)
                _state.value = _state.value.copy(
                    users = users,
                    isLoading = false
                )
                applyFiltersAndSort()
                
                Timber.d("Caricati ${users.size} utenti")
            } catch (e: Exception) {
                Timber.e(e, "Errore nel caricare gli utenti")
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Errore nel caricare i risultati"
                )
            }
        }
    }

    /**
     * Carica i filtri salvati.
     */
    private fun loadFilters() {
        viewModelScope.launch {
            preferencesRepository.getUserFilters()
                .collect { filters ->
                    _state.value = _state.value.copy(filters = filters)
                    applyFiltersAndSort()
                }
        }
    }

    /**
     * Applica filtri e ordinamento.
     */
    private fun applyFiltersAndSort() {
        val users = _state.value.users
        val filters = _state.value.filters
        
        // Applica filtri
        var filtered = users.filter { it.matchesFilters(filters) }
        
        // Applica ordinamento
        filtered = when (_state.value.sortType) {
            SortType.RATIO_DESC -> filtered.sortedByDescending { it.getFollowbackRatio() }
            SortType.FOLLOWERS_DESC -> filtered.sortedByDescending { it.followersCount }
            SortType.LAST_POST_RECENT -> filtered.sortedByDescending { it.lastPostTimestamp ?: 0 }
            SortType.USERNAME_ASC -> filtered.sortedBy { it.username.lowercase() }
        }
        
        _state.value = _state.value.copy(filteredUsers = filtered)
    }

    /**
     * Cambia il tipo di ordinamento.
     */
    fun setSortType(sortType: SortType) {
        _state.value = _state.value.copy(sortType = sortType)
        applyFiltersAndSort()
    }

    /**
     * Mostra il dialog dei filtri.
     */
    fun showFiltersDialog() {
        _state.value = _state.value.copy(showFiltersDialog = true)
    }

    /**
     * Nasconde il dialog dei filtri.
     */
    fun hideFiltersDialog() {
        _state.value = _state.value.copy(showFiltersDialog = false)
    }

    /**
     * Aggiorna i filtri.
     */
    fun updateFilters(filters: UserFilters) {
        viewModelScope.launch {
            preferencesRepository.saveUserFilters(filters)
            _state.value = _state.value.copy(filters = filters)
            applyFiltersAndSort()
        }
    }

    /**
     * Cambia la modalità di visualizzazione.
     */
    fun toggleViewMode() {
        val newMode = if (_state.value.viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
        _state.value = _state.value.copy(viewMode = newMode)
    }

    /**
     * Apre il profilo Instagram di un utente.
     * 
     * @param username Username dell'utente
     * @return Intent per aprire il profilo
     */
    fun openInstagramProfile(username: String): Intent {
        // Prova ad aprire con il deeplink dell'app Instagram
        val instagramIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("instagram://user?username=$username")
            setPackage("com.instagram.android")
        }
        
        // Se l'app Instagram non è installata, usa il link web
        return if (instagramIntent.resolveActivity(context.packageManager) != null) {
            instagramIntent
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/$username/"))
        }
    }

    /**
     * Ottiene il colore del badge in base al ratio.
     */
    fun getRatioColor(ratio: Float): RatioColor {
        return when {
            ratio > 0.75f -> RatioColor.EXCELLENT
            ratio >= 0.35f -> RatioColor.GOOD
            else -> RatioColor.POOR
        }
    }

    /**
     * Colori possibili per il ratio.
     */
    enum class RatioColor {
        EXCELLENT, GOOD, POOR
    }
}
