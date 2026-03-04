package com.hashtagsuggest.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hashtagsuggest.domain.model.Hashtag
import com.hashtagsuggest.domain.repository.HashtagRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementazione del repository hashtag usando DataStore.
 * 
 * Salva gli hashtag come JSON in DataStore Preferences.
 * Questo è sufficiente per la quantità di dati prevista (decine di hashtag).
 * Per scale maggiori, considerare Room Database.
 */
@Singleton
class HashtagRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val moshi: Moshi
) : HashtagRepository {

    companion object {
        private val HASHTAGS_KEY = stringPreferencesKey("hashtags")
    }

    // Adapter Moshi per la lista di hashtag
    private val hashtagListAdapter = moshi.adapter<List<Hashtag>>(
        Types.newParameterizedType(List::class.java, Hashtag::class.java)
    )

    override fun getAllHashtags(): Flow<List<Hashtag>> {
        return dataStore.data.map { preferences ->
            val json = preferences[HASHTAGS_KEY] ?: "[]"
            try {
                hashtagListAdapter.fromJson(json) ?: emptyList()
            } catch (e: Exception) {
                Timber.e(e, "Errore nel parsing degli hashtag")
                emptyList()
            }
        }
    }

    override suspend fun getHashtag(id: String): Hashtag? {
        return getAllHashtags().first().find { it.id == id }
    }

    override suspend fun addHashtag(name: String): Result<Hashtag> {
        return try {
            // Normalizza il nome
            val normalizedName = name.trim().removePrefix("#").replace(" ", "").lowercase()
            
            // Verifica duplicati
            if (hasHashtag(normalizedName)) {
                return Result.failure(IllegalArgumentException("Hashtag già presente"))
            }
            
            // Crea il nuovo hashtag
            val newHashtag = Hashtag.fromName(normalizedName)
            
            // Aggiungi alla lista
            val currentList = getAllHashtags().first().toMutableList()
            currentList.add(newHashtag)
            
            // Salva
            saveHashtags(currentList)
            
            Timber.d("Hashtag aggiunto: $normalizedName")
            Result.success(newHashtag)
        } catch (e: Exception) {
            Timber.e(e, "Errore nell'aggiunta dell'hashtag")
            Result.failure(e)
        }
    }

    override suspend fun removeHashtag(id: String): Result<Unit> {
        return try {
            val currentList = getAllHashtags().first().toMutableList()
            currentList.removeAll { it.id == id }
            saveHashtags(currentList)
            
            Timber.d("Hashtag rimosso: $id")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nella rimozione dell'hashtag")
            Result.failure(e)
        }
    }

    override suspend fun updateHashtag(hashtag: Hashtag): Result<Unit> {
        return try {
            val currentList = getAllHashtags().first().toMutableList()
            val index = currentList.indexOfFirst { it.id == hashtag.id }
            
            if (index != -1) {
                currentList[index] = hashtag
                saveHashtags(currentList)
                Timber.d("Hashtag aggiornato: ${hashtag.name}")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nell'aggiornamento dell'hashtag")
            Result.failure(e)
        }
    }

    override suspend fun hasHashtag(name: String): Boolean {
        val normalizedName = name.trim().removePrefix("#").replace(" ", "").lowercase()
        return getAllHashtags().first().any { 
            it.name.equals(normalizedName, ignoreCase = true) 
        }
    }

    /**
     * Salva la lista di hashtag in DataStore.
     */
    private suspend fun saveHashtags(hashtags: List<Hashtag>) {
        val json = hashtagListAdapter.toJson(hashtags)
        dataStore.edit { preferences ->
            preferences[HASHTAGS_KEY] = json
        }
    }
}
