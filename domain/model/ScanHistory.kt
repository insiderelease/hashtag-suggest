package com.hashtagsuggest.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.UUID

/**
 * Data class che rappresenta una scansione salvata.
 * 
 * @property id ID univoco della scansione
 * @property hashtagId ID dell'hashtag scannerizzato
 * @property hashtagName Nome dell'hashtag (per visualizzazione)
 * @property createdAt Data di creazione
 * @property completedAt Data di completamento (null se non completata)
 * @property status Stato della scansione
 * @property totalUsersFound Numero totale di utenti trovati
 * @property totalUsersProcessed Numero di utenti processati
 * @property errorMessage Messaggio di errore (se presente)
 */
@Parcelize
data class ScanHistory(
    val id: String = UUID.randomUUID().toString(),
    val hashtagId: String,
    val hashtagName: String,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val status: ScanStatus = ScanStatus.IDLE,
    val totalUsersFound: Int = 0,
    val totalUsersProcessed: Int = 0,
    val errorMessage: String? = null
) : Parcelable {
    
    /**
     * Verifica se la scansione è completata.
     */
    fun isCompleted(): Boolean = status == ScanStatus.FINISHED
    
    /**
     * Verifica se la scansione ha errori.
     */
    fun hasError(): Boolean = status == ScanStatus.ERROR
    
    /**
     * Ottiene la durata della scansione in millisecondi.
     */
    fun getDuration(): Long? {
        return completedAt?.let { it - createdAt }
    }
    
    companion object {
        /**
         * Crea una nuova scansione per un hashtag.
         */
        fun create(hashtagId: String, hashtagName: String): ScanHistory {
            return ScanHistory(
                hashtagId = hashtagId,
                hashtagName = hashtagName,
                status = ScanStatus.SCANNING
            )
        }
    }
}
