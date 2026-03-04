package com.hashtagsuggest.data.model.backup

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Data class per il backup della sessione in formato JSON.
 * Usata per esportare/importare la sessione tra dispositivi.
 * 
 * NOTA: Questo file JSON contiene dati sensibili. L'utente deve conservarlo in modo sicuro.
 * 
 * @property sessionId Il cookie sessionid principale
 * @property dsUserId ID utente Instagram
 * @property csrftoken Token CSRF
 * @property mid Machine ID
 * @property rur RUR cookie (opzionale)
 * @property lastVerified Timestamp ultima verifica
 * @property appVersion Versione dell'app che ha creato il backup
 * @property createdAt Timestamp creazione backup
 */
@JsonClass(generateAdapter = true)
data class SessionBackup(
    @Json(name = "sessionid")
    val sessionId: String,
    
    @Json(name = "ds_user_id")
    val dsUserId: String,
    
    @Json(name = "csrftoken")
    val csrftoken: String = "",
    
    @Json(name = "mid")
    val mid: String = "",
    
    @Json(name = "rur")
    val rur: String? = null,
    
    @Json(name = "last_verified")
    val lastVerified: Long = 0,
    
    @Json(name = "app_version")
    val appVersion: String = "1.0.0",
    
    @Json(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
) {
    
    /**
     * Verifica se il backup è valido (ha i campi essenziali)
     */
    fun isValid(): Boolean {
        return sessionId.isNotBlank() && dsUserId.isNotBlank()
    }

    companion object {
        // Versione del formato backup (per future migrazioni)
        const val BACKUP_FORMAT_VERSION = 1
    }
}
