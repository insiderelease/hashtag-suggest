package com.hashtagsuggest.data.model.user

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Data class che rappresenta un utente Instagram.
 * 
 * @property id ID univoco dell'utente (pk)
 * @property username Username dell'account
 * @property fullName Nome completo
 * @property profilePicUrl URL della foto profilo
 * @property biography Biografia
 * @property followersCount Numero di follower
 * @property followingCount Numero di following
 * @property mediaCount Numero di post
 * @property isPrivate Account privato
 * @property isVerified Account verificato
 * @property isBusiness Account business
 * @property externalUrl URL esterno nella bio
 * @property lastPostTimestamp Timestamp dell'ultimo post
 */
@Parcelize
data class InstagramUser(
    val id: String,
    val username: String,
    val fullName: String = "",
    val profilePicUrl: String? = null,
    val biography: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val mediaCount: Int = 0,
    val isPrivate: Boolean = false,
    val isVerified: Boolean = false,
    val isBusiness: Boolean = false,
    val externalUrl: String? = null,
    val lastPostTimestamp: Long? = null
) : Parcelable {

    /**
     * Calcola il ratio followback (followers / following).
     * Valori alti indicano account più propensi a ricambiare il follow.
     * 
     * @return Ratio tra 0.0 e 1.0+, o 0.0 se following è 0
     */
    fun getFollowbackRatio(): Float {
        return if (followingCount > 0) {
            followersCount.toFloat() / followingCount.toFloat()
        } else {
            0.0f
        }
    }

    /**
     * Calcola il ratio in percentuale.
     */
    fun getFollowbackRatioPercent(): Float {
        return getFollowbackRatio() * 100
    }

    /**
     * Formatta il numero di follower in formato leggibile (K, M).
     */
    fun getFormattedFollowers(): String {
        return formatNumber(followersCount)
    }

    /**
     * Formatta il numero di following in formato leggibile.
     */
    fun getFormattedFollowing(): String {
        return formatNumber(followingCount)
    }

    /**
     * Calcola i giorni dall'ultimo post.
     * @return Giorni dall'ultimo post, o null se non disponibile
     */
    fun getDaysSinceLastPost(): Int? {
        return lastPostTimestamp?.let {
            val diff = System.currentTimeMillis() - (it * 1000) // Instagram usa secondi
            (diff / (1000 * 60 * 60 * 24)).toInt()
        }
    }

    /**
     * Verifica se l'utente matcha i filtri specificati.
     */
    fun matchesFilters(filters: UserFilters): Boolean {
        // Filtro followers
        if (followersCount < filters.minFollowers) return false
        
        // Filtro following
        if (filters.maxFollowing > 0 && followingCount > filters.maxFollowing) return false
        
        // Filtro ratio
        if (getFollowbackRatio() < filters.minRatio) return false
        
        // Filtro ultimo post
        if (filters.maxDaysLastPost > 0) {
            val daysSinceLastPost = getDaysSinceLastPost()
            if (daysSinceLastPost != null && daysSinceLastPost > filters.maxDaysLastPost) {
                return false
            }
        }
        
        // Filtro business
        if (filters.excludeBusiness && isBusiness) return false
        
        // Filtro verified
        if (filters.excludeVerified && isVerified) return false
        
        return true
    }

    private fun formatNumber(number: Int): String {
        return when {
            number >= 1_000_000 -> String.format("%.1fM", number / 1_000_000.0)
            number >= 1_000 -> String.format("%.1fK", number / 1_000.0)
            else -> number.toString()
        }
    }

    companion object {
        /**
         * Crea un utente vuoto/placeholder.
         */
        fun empty(): InstagramUser {
            return InstagramUser(
                id = "",
                username = ""
            )
        }
    }
}

/**
 * Data class per i filtri utente.
 */
data class UserFilters(
    val minFollowers: Int = 600,
    val maxFollowing: Int = 3000,
    val minRatio: Float = 0.35f,
    val maxDaysLastPost: Int = 21,
    val excludeBusiness: Boolean = true,
    val excludeVerified: Boolean = true
)
