package com.hashtagsuggest.domain.repository

import com.hashtagsuggest.domain.model.UserFilters
import kotlinx.coroutines.flow.Flow

/**
 * Interfaccia repository per le preferenze utente.
 */
interface PreferencesRepository {
    
    /**
     * Ottiene i filtri utente correnti.
     */
    fun getUserFilters(): Flow<UserFilters>
    
    /**
     * Salva i filtri utente.
     */
    suspend fun saveUserFilters(filters: UserFilters): Result<Unit>
    
    /**
     * Ottiene il tema corrente.
     */
    fun getTheme(): Flow<AppTheme>
    
    /**
     * Salva il tema.
     */
    suspend fun saveTheme(theme: AppTheme): Result<Unit>
    
    /**
     * Resetta i filtri ai valori di default.
     */
    suspend fun resetFilters(): Result<Unit>
}

/**
 * Enum per i temi dell'app.
 */
enum class AppTheme {
    LIGHT,
    DARK,
    SYSTEM
}
