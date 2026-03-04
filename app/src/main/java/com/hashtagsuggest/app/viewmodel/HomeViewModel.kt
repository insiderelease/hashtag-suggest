package com.hashtagsuggest.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hashtagsuggest.domain.model.Hashtag
import com.hashtagsuggest.domain.repository.HashtagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel per la schermata Home.
 * 
 * Gestisce:
 * - Lista degli hashtag monitorati
 * - Aggiunta/rimozione hashtag
 * - Navigazione alla scansione
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val hashtagRepository: HashtagRepository
) : ViewModel() {

    /**
     * Stati della schermata Home.
     */
    data class HomeState(
        val hashtags: List<Hashtag> = emptyList(),
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val showAddDialog: Boolean = false,
        val newHashtagInput: String = "",
        val addError: String? = null
    )

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init {
        loadHashtags()
    }

    /**
     * Carica la lista degli hashtag.
     */
    private fun loadHashtags() {
        hashtagRepository.getAllHashtags()
            .onEach { hashtags ->
                _state.value = _state.value.copy(
                    hashtags = hashtags,
                    isLoading = false
                )
            }
            .catch { e ->
                Timber.e(e, "Errore nel caricare gli hashtag")
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Errore nel caricare gli hashtag"
                )
            }
            .launchIn(viewModelScope)
    }

    /**
     * Mostra il dialog per aggiungere un hashtag.
     */
    fun showAddDialog() {
        _state.value = _state.value.copy(
            showAddDialog = true,
            newHashtagInput = "",
            addError = null
        )
    }

    /**
     * Nasconde il dialog.
     */
    fun hideAddDialog() {
        _state.value = _state.value.copy(
            showAddDialog = false,
            newHashtagInput = "",
            addError = null
        )
    }

    /**
     * Aggiorna l'input del nuovo hashtag.
     */
    fun onNewHashtagChange(value: String) {
        _state.value = _state.value.copy(
            newHashtagInput = value,
            addError = null
        )
    }

    /**
     * Aggiunge un nuovo hashtag.
     */
    fun addHashtag() {
        val name = _state.value.newHashtagInput.trim()
        
        if (name.isBlank()) {
            _state.value = _state.value.copy(addError = "Inserisci un hashtag")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            
            val result = hashtagRepository.addHashtag(name)
            
            if (result.isSuccess) {
                Timber.d("Hashtag aggiunto: $name")
                hideAddDialog()
            } else {
                val error = result.exceptionOrNull()
                Timber.e(error, "Errore nell'aggiungere l'hashtag")
                _state.value = _state.value.copy(
                    isLoading = false,
                    addError = error?.message ?: "Errore nell'aggiungere l'hashtag"
                )
            }
        }
    }

    /**
     * Rimuove un hashtag.
     */
    fun removeHashtag(hashtagId: String) {
        viewModelScope.launch {
            val result = hashtagRepository.removeHashtag(hashtagId)
            
            if (result.isSuccess) {
                Timber.d("Hashtag rimosso: $hashtagId")
            } else {
                Timber.e(result.exceptionOrNull(), "Errore nella rimozione dell'hashtag")
            }
        }
    }

    /**
     * Avvia una scansione multipla di tutti gli hashtag.
     */
    fun startMultiScan() {
        // Navigazione gestita dalla UI
        Timber.d("Avvio scansione multipla")
    }

    /**
     * Avvia la scansione di un singolo hashtag.
     */
    fun scanHashtag(hashtag: Hashtag) {
        // Navigazione gestita dalla UI
        Timber.d("Avvio scansione per: ${hashtag.name}")
    }
}
