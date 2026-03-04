package com.hashtagsuggest.domain.repository

import com.hashtagsuggest.domain.model.Hashtag
import kotlinx.coroutines.flow.Flow

/**
 * Interfaccia repository per la gestione degli hashtag.
 */
interface HashtagRepository {
    
    /**
     * Ottiene tutti gli hashtag salvati.
     */
    fun getAllHashtags(): Flow<List<Hashtag>>
    
    /**
     * Ottiene un hashtag specifico.
     */
    suspend fun getHashtag(id: String): Hashtag?
    
    /**
     * Aggiunge un nuovo hashtag.
     */
    suspend fun addHashtag(name: String): Result<Hashtag>
    
    /**
     * Rimuove un hashtag.
     */
    suspend fun removeHashtag(id: String): Result<Unit>
    
    /**
     * Aggiorna un hashtag.
     */
    suspend fun updateHashtag(hashtag: Hashtag): Result<Unit>
    
    /**
     * Verifica se un hashtag esiste già.
     */
    suspend fun hasHashtag(name: String): Boolean
}
