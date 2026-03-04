package com.hashtagsuggest.domain.repository

import com.hashtagsuggest.data.model.api.WebProfileInfoResponse
import com.hashtagsuggest.data.model.user.InstagramUser
import com.hashtagsuggest.domain.model.ScanResult
import kotlinx.coroutines.flow.Flow

/**
 * Interfaccia repository per le operazioni con Instagram.
 * Definisce il contratto per le operazioni API.
 */
interface InstagramRepository {
    
    /**
     * Verifica se la sessione corrente è valida.
     * 
     * @return Result con true se valida, false altrimenti
     */
    suspend fun verifySession(): Result<Boolean>
    
    /**
     * Ottiene i post recenti di un hashtag.
     * 
     * @param hashtag Nome dell'hashtag (senza #)
     * @return Result con lista di utenti che hanno usato l'hashtag
     */
    suspend fun getHashtagRecentUsers(hashtag: String): Result<List<InstagramUser>>
    
    /**
     * Ottiene le informazioni dettagliate di un utente.
     * 
     * @param userId ID dell'utente
     * @return Result con le informazioni dell'utente
     */
    suspend fun getUserInfo(userId: String): Result<InstagramUser>
    
    /**
     * Ottiene la data dell'ultimo post di un utente.
     * 
     * @param userId ID dell'utente
     * @return Result con timestamp dell'ultimo post, null se nessun post
     */
    suspend fun getUserLastPostTimestamp(userId: String): Result<Long?>
    
    /**
     * Esegue una scansione completa di un hashtag.
     * 
     * @param hashtag Nome dell'hashtag
     * @return Flow che emette i risultati man mano che vengono trovati
     */
    fun scanHashtag(hashtag: String): Flow<ScanResult>
}
