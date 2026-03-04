package com.hashtagsuggest.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hashtagsuggest.domain.model.UserFilters
import com.hashtagsuggest.domain.repository.AppTheme
import com.hashtagsuggest.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementazione del repository preferenze usando DataStore.
 */
@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : PreferencesRepository {

    companion object {
        // Chiavi per i filtri
        private val MIN_FOLLOWERS_KEY = intPreferencesKey("min_followers")
        private val MAX_FOLLOWING_KEY = intPreferencesKey("max_following")
        private val MIN_RATIO_KEY = stringPreferencesKey("min_ratio")
        private val MAX_DAYS_LAST_POST_KEY = intPreferencesKey("max_days_last_post")
        private val EXCLUDE_BUSINESS_KEY = stringPreferencesKey("exclude_business")
        private val EXCLUDE_VERIFIED_KEY = stringPreferencesKey("exclude_verified")
        
        // Chiave tema
        private val THEME_KEY = stringPreferencesKey("app_theme")
        
        // Valori default
        private const val DEFAULT_MIN_FOLLOWERS = 600
        private const val DEFAULT_MAX_FOLLOWING = 3000
        private const val DEFAULT_MIN_RATIO = 0.35f
        private const val DEFAULT_MAX_DAYS_LAST_POST = 21
        private const val DEFAULT_EXCLUDE_BUSINESS = true
        private const val DEFAULT_EXCLUDE_VERIFIED = true
    }

    override fun getUserFilters(): Flow<UserFilters> {
        return dataStore.data.map { preferences ->
            UserFilters(
                minFollowers = preferences[MIN_FOLLOWERS_KEY] ?: DEFAULT_MIN_FOLLOWERS,
                maxFollowing = preferences[MAX_FOLLOWING_KEY] ?: DEFAULT_MAX_FOLLOWING,
                minRatio = preferences[MIN_RATIO_KEY]?.toFloatOrNull() ?: DEFAULT_MIN_RATIO,
                maxDaysLastPost = preferences[MAX_DAYS_LAST_POST_KEY] ?: DEFAULT_MAX_DAYS_LAST_POST,
                excludeBusiness = preferences[EXCLUDE_BUSINESS_KEY]?.toBooleanStrictOrNull() 
                    ?: DEFAULT_EXCLUDE_BUSINESS,
                excludeVerified = preferences[EXCLUDE_VERIFIED_KEY]?.toBooleanStrictOrNull() 
                    ?: DEFAULT_EXCLUDE_VERIFIED
            )
        }
    }

    override suspend fun saveUserFilters(filters: UserFilters): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences[MIN_FOLLOWERS_KEY] = filters.minFollowers
                preferences[MAX_FOLLOWING_KEY] = filters.maxFollowing
                preferences[MIN_RATIO_KEY] = filters.minRatio.toString()
                preferences[MAX_DAYS_LAST_POST_KEY] = filters.maxDaysLastPost
                preferences[EXCLUDE_BUSINESS_KEY] = filters.excludeBusiness.toString()
                preferences[EXCLUDE_VERIFIED_KEY] = filters.excludeVerified.toString()
            }
            Timber.d("Filtri salvati: $filters")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nel salvare i filtri")
            Result.failure(e)
        }
    }

    override fun getTheme(): Flow<AppTheme> {
        return dataStore.data.map { preferences ->
            val themeName = preferences[THEME_KEY] ?: AppTheme.SYSTEM.name
            try {
                AppTheme.valueOf(themeName)
            } catch (e: IllegalArgumentException) {
                AppTheme.SYSTEM
            }
        }
    }

    override suspend fun saveTheme(theme: AppTheme): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences[THEME_KEY] = theme.name
            }
            Timber.d("Tema salvato: $theme")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nel salvare il tema")
            Result.failure(e)
        }
    }

    override suspend fun resetFilters(): Result<Unit> {
        return saveUserFilters(
            UserFilters(
                minFollowers = DEFAULT_MIN_FOLLOWERS,
                maxFollowing = DEFAULT_MAX_FOLLOWING,
                minRatio = DEFAULT_MIN_RATIO,
                maxDaysLastPost = DEFAULT_MAX_DAYS_LAST_POST,
                excludeBusiness = DEFAULT_EXCLUDE_BUSINESS,
                excludeVerified = DEFAULT_EXCLUDE_VERIFIED
            )
        )
    }
}
