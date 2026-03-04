package com.hashtagsuggest.domain.repository

import com.hashtagsuggest.data.model.user.InstagramUser
import com.hashtagsuggest.domain.model.ScanHistory
import kotlinx.coroutines.flow.Flow

/**
 * Interfaccia repository per la gestione delle scansioni salvate.
 */
interface ScanRepository {
    
    /**
     * Ottiene tutte le scansioni salvate.
     */
    fun getAllScans(): Flow<List<ScanHistory>>
    
    /**
     * Ottiene una scansione specifica.
     */
    suspend fun getScan(id: String): ScanHistory?
    
    /**
     * Salva una nuova scansione.
     */
    suspend fun saveScan(scan: ScanHistory): Result<Unit>
    
    /**
     * Aggiorna una scansione esistente.
     */
    suspend fun updateScan(scan: ScanHistory): Result<Unit>
    
    /**
     * Rimuove una scansione.
     */
    suspend fun deleteScan(id: String): Result<Unit>
    
    /**
     * Ottiene gli utenti di una scansione.
     */
    suspend fun getScanUsers(scanId: String): List<InstagramUser>
    
    /**
     * Salva gli utenti di una scansione.
     */
    suspend fun saveScanUsers(scanId: String, users: List<InstagramUser>): Result<Unit>
    
    /**
     * Ottiene le scansioni per un hashtag specifico.
     */
    fun getScansByHashtag(hashtagId: String): Flow<List<ScanHistory>>
}
