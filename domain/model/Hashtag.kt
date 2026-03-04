package com.hashtagsuggest.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.UUID

/**
 * Data class che rappresenta un hashtag monitorato.
 * 
 * @property id ID univoco dell'hashtag
 * @property name Nome dell'hashtag (senza #)
 * @property createdAt Data di creazione
 * @property lastScan Data dell'ultima scansione (null se mai scannerizzato)
 * @property scanCount Numero di scansioni effettuate
 * @property totalUsersFound Totale utenti trovati nelle scansioni
 */
@Parcelize
data class Hashtag(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val lastScan: Long? = null,
    val scanCount: Int = 0,
    val totalUsersFound: Int = 0
) : Parcelable {
    
    /**
     * Restituisce il nome con il prefisso #.
     */
    fun getDisplayName(): String = "#$name"
    
    /**
     * Verifica se l'hashtag è stato mai scannerizzato.
     */
    fun hasBeenScanned(): Boolean = lastScan != null
    
    companion object {
        /**
         * Crea un hashtag dal nome, normalizzandolo.
         */
        fun fromName(name: String): Hashtag {
            // Rimuovi # iniziale se presente, spazi e converti in lowercase
            val normalizedName = name
                .trim()
                .removePrefix("#")
                .replace(" ", "")
                .lowercase()
            
            return Hashtag(name = normalizedName)
        }
    }
}
