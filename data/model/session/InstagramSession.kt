package com.hashtagsuggest.data.model.session

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Data class che rappresenta una sessione Instagram.
 * Contiene tutti i cookie necessari per le richieste autenticate.
 * 
 * NOTA: I dati sensibili sono crittografati quando salvati in EncryptedSharedPreferences.
 * 
 * @property sessionId Il cookie sessionid principale (obbligatorio)
 * @property dsUserId ID utente Instagram (obbligatorio)
 * @property csrftoken Token CSRF per protezione (opzionale ma raccomandato)
 * @property mid Machine ID per tracciamento (opzionale)
 * @property rur RUR cookie (opzionale)
 * @property lastVerified Timestamp ultima verifica validità
 * @property isValid Stato di validità della sessione
 */
@Parcelize
data class InstagramSession(
    val sessionId: String,
    val dsUserId: String,
    val csrftoken: String = "",
    val mid: String = "",
    val rur: String? = null,
    val lastVerified: Long = 0,
    val isValid: Boolean = false
) : Parcelable {

    /**
     * Verifica se la sessione ha tutti i cookie essenziali
     */
    fun hasEssentialCookies(): Boolean {
        return sessionId.isNotBlank() && dsUserId.isNotBlank()
    }

    /**
     * Verifica se la sessione è completa (tutti i cookie presenti)
     */
    fun isComplete(): Boolean {
        return sessionId.isNotBlank() && 
               dsUserId.isNotBlank() && 
               csrftoken.isNotBlank() && 
               mid.isNotBlank()
    }

    companion object {
        /**
         * Crea una sessione vuota/invalida
         */
        fun empty(): InstagramSession {
            return InstagramSession(
                sessionId = "",
                dsUserId = "",
                isValid = false
            )
        }
    }
}
