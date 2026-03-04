package com.hashtagsuggest.domain.model

import com.hashtagsuggest.data.model.user.InstagramUser

/**
 * Sealed class che rappresenta i possibili risultati di una scansione.
 * Usata come stato del Flow durante la scansione.
 */
sealed class ScanResult {
    object Loading : ScanResult()
    data class UsersFound(val count: Int) : ScanResult()
    data class Progress(val current: Int, val total: Int, val currentUsername: String) : ScanResult()
    data class UserProcessed(val user: InstagramUser) : ScanResult()
    data class Warning(val message: String) : ScanResult()
    data class Success(val users: List<InstagramUser>) : ScanResult()
    data class Error(val message: String) : ScanResult()
}

/**
 * Stati della scansione per la UI.
 */
enum class ScanStatus {
    IDLE,
    SCANNING,
    PAUSED,
    FINISHED,
    ERROR
}

/**
 * Data class per lo stato completo della scansione.
 */
data class ScanState(
    val status: ScanStatus = ScanStatus.IDLE,
    val currentHashtag: String = "",
    val progress: Int = 0,
    val total: Int = 0,
    val currentUsername: String = "",
    val users: List<InstagramUser> = emptyList(),
    val logs: List<String> = emptyList(),
    val errorMessage: String? = null,
    val requestCount: Int = 0
) {
    val progressPercent: Float
        get() = if (total > 0) progress.toFloat() / total.toFloat() else 0f
}
