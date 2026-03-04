package com.hashtagsuggest.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hashtagsuggest.data.model.user.InstagramUser
import com.hashtagsuggest.domain.model.ScanHistory
import com.hashtagsuggest.domain.model.ScanStatus
import com.hashtagsuggest.domain.repository.ScanRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementazione del repository scan.
 * 
 * Salva i metadati delle scansioni in DataStore e gli utenti in file JSON separati.
 * Questo approccio bilancia performance e semplicità.
 */
@Singleton
class ScanRepositoryImpl @Inject constructor(
    private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val moshi: Moshi
) : ScanRepository {

    companion object {
        private val SCANS_KEY = stringPreferencesKey("scan_history")
        private const val USERS_DIR = "scan_users"
    }

    // Adapter per la lista di scansioni
    private val scanListAdapter = moshi.adapter<List<ScanHistory>>(
        Types.newParameterizedType(List::class.java, ScanHistory::class.java)
    )

    // Adapter per la lista di utenti
    private val userListAdapter = moshi.adapter<List<InstagramUser>>(
        Types.newParameterizedType(List::class.java, InstagramUser::class.java)
    )

    override fun getAllScans(): Flow<List<ScanHistory>> {
        return dataStore.data.map { preferences ->
            val json = preferences[SCANS_KEY] ?: "[]"
            try {
                scanListAdapter.fromJson(json)?.sortedByDescending { it.createdAt } ?: emptyList()
            } catch (e: Exception) {
                Timber.e(e, "Errore nel parsing delle scansioni")
                emptyList()
            }
        }
    }

    override suspend fun getScan(id: String): ScanHistory? {
        return getAllScans().first().find { it.id == id }
    }

    override suspend fun saveScan(scan: ScanHistory): Result<Unit> {
        return try {
            val currentList = getAllScans().first().toMutableList()
            currentList.add(0, scan) // Aggiungi in cima
            saveScans(currentList)
            
            Timber.d("Scansione salvata: ${scan.id}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nel salvare la scansione")
            Result.failure(e)
        }
    }

    override suspend fun updateScan(scan: ScanHistory): Result<Unit> {
        return try {
            val currentList = getAllScans().first().toMutableList()
            val index = currentList.indexOfFirst { it.id == scan.id }
            
            if (index != -1) {
                currentList[index] = scan
                saveScans(currentList)
                Timber.d("Scansione aggiornata: ${scan.id}")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nell'aggiornare la scansione")
            Result.failure(e)
        }
    }

    override suspend fun deleteScan(id: String): Result<Unit> {
        return try {
            val currentList = getAllScans().first().toMutableList()
            currentList.removeAll { it.id == id }
            saveScans(currentList)
            
            // Cancella anche il file utenti associato
            deleteUsersFile(id)
            
            Timber.d("Scansione eliminata: $id")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nell'eliminare la scansione")
            Result.failure(e)
        }
    }

    override suspend fun getScanUsers(scanId: String): List<InstagramUser> {
        return try {
            val file = getUsersFile(scanId)
            if (!file.exists()) return emptyList()
            
            val json = file.readText()
            userListAdapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            Timber.e(e, "Errore nel leggere gli utenti della scansione: $scanId")
            emptyList()
        }
    }

    override suspend fun saveScanUsers(scanId: String, users: List<InstagramUser>): Result<Unit> {
        return try {
            val file = getUsersFile(scanId)
            val json = userListAdapter.toJson(users)
            file.writeText(json)
            
            Timber.d("Utenti della scansione salvati: $scanId, ${users.size} utenti")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nel salvare gli utenti della scansione: $scanId")
            Result.failure(e)
        }
    }

    override fun getScansByHashtag(hashtagId: String): Flow<List<ScanHistory>> {
        return getAllScans().map { scans ->
            scans.filter { it.hashtagId == hashtagId }
        }
    }

    /**
     * Salva la lista di scansioni in DataStore.
     */
    private suspend fun saveScans(scans: List<ScanHistory>) {
        val json = scanListAdapter.toJson(scans)
        dataStore.edit { preferences ->
            preferences[SCANS_KEY] = json
        }
    }

    /**
     * Ottiene il file per salvare gli utenti di una scansione.
     */
    private fun getUsersFile(scanId: String): File {
        val dir = File(context.filesDir, USERS_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, "$scanId.json")
    }

    /**
     * Cancella il file utenti di una scansione.
     */
    private fun deleteUsersFile(scanId: String) {
        val file = getUsersFile(scanId)
        if (file.exists()) {
            file.delete()
        }
    }
}
