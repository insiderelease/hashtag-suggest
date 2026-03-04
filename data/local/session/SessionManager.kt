package com.hashtagsuggest.data.local.session

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.security.crypto.EncryptedSharedPreferences
import com.hashtagsuggest.data.model.backup.SessionBackup
import com.hashtagsuggest.data.model.session.InstagramSession
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager centralizzato per la gestione della sessione Instagram.
 * 
 * Gestisce:
 * - Salvataggio sicuro dei cookie in EncryptedSharedPreferences
 * - Verifica validità sessione
 * - Backup e restore della sessione
 * - Esportazione/importazione file JSON
 * 
 * NOTA: Questa classe è critica per la sicurezza. I dati sensibili sono sempre crittografati.
 */
@Singleton
class SessionManager @Inject constructor(
    private val context: Context,
    private val encryptedPrefs: EncryptedSharedPreferences
) {
    companion object {
        // Chiavi per EncryptedSharedPreferences
        private const val KEY_SESSION_ID = "sessionid"
        private const val KEY_DS_USER_ID = "ds_user_id"
        private const val KEY_CSRF_TOKEN = "csrftoken"
        private const val KEY_MID = "mid"
        private const val KEY_RUR = "rur"
        private const val KEY_LAST_VERIFIED = "last_verified"
        private const val KEY_IS_VALID = "is_valid"
        
        // Costanti per il backup
        private const val BACKUP_FILE_PREFIX = "hashtagsuggest_backup_"
        private const val BACKUP_FILE_EXTENSION = ".json"
        private const val MAX_SESSION_AGE_DAYS = 20
        
        // Limite richieste per sessione
        const val MAX_REQUESTS_PER_SESSION = 80
        const val WARNING_REQUESTS_THRESHOLD = 60
    }

    // Moshi per la serializzazione JSON
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
    private val backupAdapter = moshi.adapter(SessionBackup::class.java)

    // StateFlow per osservare lo stato della sessione
    private val _sessionState = MutableStateFlow<SessionState>(SessionState.NoSession)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    // Contatore richieste per la sessione corrente
    private var requestCount = 0

    init {
        // Carica lo stato iniziale
        loadSessionState()
    }

    /**
     * Stati possibili della sessione
     */
    sealed class SessionState {
        object NoSession : SessionState()
        data class Valid(val session: InstagramSession) : SessionState()
        data class Expired(val lastUsed: Long) : SessionState()
        data class Invalid(val reason: String) : SessionState()
    }

    /**
     * Verifica se esiste una sessione valida
     */
    fun hasValidSession(): Boolean {
        val sessionId = encryptedPrefs.getString(KEY_SESSION_ID, null)
        val isValid = encryptedPrefs.getBoolean(KEY_IS_VALID, false)
        return !sessionId.isNullOrBlank() && isValid
    }

    /**
     * Ottiene la sessione corrente se valida
     */
    fun getCurrentSession(): InstagramSession? {
        if (!hasValidSession()) return null
        
        return InstagramSession(
            sessionId = encryptedPrefs.getString(KEY_SESSION_ID, "") ?: "",
            dsUserId = encryptedPrefs.getString(KEY_DS_USER_ID, "") ?: "",
            csrftoken = encryptedPrefs.getString(KEY_CSRF_TOKEN, "") ?: "",
            mid = encryptedPrefs.getString(KEY_MID, "") ?: "",
            rur = encryptedPrefs.getString(KEY_RUR, ""),
            lastVerified = encryptedPrefs.getLong(KEY_LAST_VERIFIED, 0),
            isValid = encryptedPrefs.getBoolean(KEY_IS_VALID, false)
        )
    }

    /**
     * Salva una nuova sessione dopo la verifica
     */
    suspend fun saveSession(session: InstagramSession): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            encryptedPrefs.edit().apply {
                putString(KEY_SESSION_ID, session.sessionId)
                putString(KEY_DS_USER_ID, session.dsUserId)
                putString(KEY_CSRF_TOKEN, session.csrftoken)
                putString(KEY_MID, session.mid)
                putString(KEY_RUR, session.rur)
                putLong(KEY_LAST_VERIFIED, System.currentTimeMillis())
                putBoolean(KEY_IS_VALID, true)
                apply()
            }
            
            _sessionState.value = SessionState.Valid(session)
            requestCount = 0
            
            // Crea automaticamente un backup
            createBackup()
            
            Timber.d("Sessione salvata con successo per utente: ${session.dsUserId}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nel salvare la sessione")
            Result.failure(e)
        }
    }

    /**
     * Estrae i cookie da una stringa completa (formato: "name=value; name2=value2")
     */
    fun parseCookies(cookieString: String): Map<String, String> {
        val cookies = mutableMapOf<String, String>()
        cookieString.split(";").forEach { cookie ->
            val parts = cookie.trim().split("=", limit = 2)
            if (parts.size == 2) {
                cookies[parts[0].trim()] = parts[1].trim()
            }
        }
        return cookies
    }

    /**
     * Salva la sessione da una stringa cookie completa
     */
    suspend fun saveSessionFromCookieString(cookieString: String, dsUserId: String): Result<Unit> {
        val cookies = parseCookies(cookieString)
        
        val session = InstagramSession(
            sessionId = cookies["sessionid"] ?: return Result.failure(IllegalArgumentException("sessionid mancante")),
            dsUserId = dsUserId,
            csrftoken = cookies["csrftoken"] ?: "",
            mid = cookies["mid"] ?: "",
            rur = cookies["rur"],
            lastVerified = System.currentTimeMillis(),
            isValid = true
        )
        
        return saveSession(session)
    }

    /**
     * Invalida la sessione corrente (es: dopo errore 429 o challenge)
     */
    suspend fun invalidateSession(reason: String = "Sessione invalidata") = withContext(Dispatchers.IO) {
        encryptedPrefs.edit().putBoolean(KEY_IS_VALID, false).apply()
        _sessionState.value = SessionState.Invalid(reason)
        Timber.w("Sessione invalidata: $reason")
    }

    /**
     * Cancella completamente la sessione
     */
    suspend fun clearSession() = withContext(Dispatchers.IO) {
        encryptedPrefs.edit().clear().apply()
        _sessionState.value = SessionState.NoSession
        requestCount = 0
        Timber.d("Sessione cancellata")
    }

    /**
     * Verifica se la sessione è scaduta (> 20 giorni)
     */
    fun isSessionExpired(): Boolean {
        val lastVerified = encryptedPrefs.getLong(KEY_LAST_VERIFIED, 0)
        if (lastVerified == 0L) return true
        
        val daysSinceLastUse = (System.currentTimeMillis() - lastVerified) / (1000 * 60 * 60 * 24)
        return daysSinceLastUse > MAX_SESSION_AGE_DAYS
    }

    /**
     * Ottiene i giorni dall'ultimo utilizzo
     */
    fun getDaysSinceLastUse(): Int {
        val lastVerified = encryptedPrefs.getLong(KEY_LAST_VERIFIED, 0)
        if (lastVerified == 0L) return Int.MAX_VALUE
        return ((System.currentTimeMillis() - lastVerified) / (1000 * 60 * 60 * 24)).toInt()
    }

    /**
     * Incrementa il contatore richieste e verifica il limite
     */
    fun incrementRequestCount(): Boolean {
        requestCount++
        Timber.d("Richieste sessione: $requestCount / $MAX_REQUESTS_PER_SESSION")
        return requestCount <= MAX_REQUESTS_PER_SESSION
    }

    /**
     * Ottiene il contatore corrente
     */
    fun getRequestCount(): Int = requestCount

    /**
     * Resetta il contatore richieste
     */
    fun resetRequestCount() {
        requestCount = 0
    }

    /**
     * Verifica se si sta avvicinando al limite
     */
    fun isNearLimit(): Boolean = requestCount >= WARNING_REQUESTS_THRESHOLD

    /**
     * Crea un backup della sessione in formato JSON
     */
    suspend fun createBackup(): Result<File> = withContext(Dispatchers.IO) {
        try {
            val session = getCurrentSession() 
                ?: return@withContext Result.failure(IllegalStateException("Nessuna sessione da backuppare"))

            val backup = SessionBackup(
                sessionId = session.sessionId,
                dsUserId = session.dsUserId,
                csrftoken = session.csrftoken,
                mid = session.mid,
                rur = session.rur,
                lastVerified = session.lastVerified,
                appVersion = getAppVersion(),
                createdAt = System.currentTimeMillis()
            )

            val json = backupAdapter.toJson(backup)
            
            // Nome file: hashtagsuggest_backup_YYYYMMDD.json
            val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            val fileName = "$BACKUP_FILE_PREFIX$dateStr$BACKUP_FILE_EXTENSION"
            
            // Salva nella directory Download
            val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val backupFile = File(downloadDir, fileName)
            
            backupFile.writeText(json)
            
            Timber.d("Backup creato: ${backupFile.absolutePath}")
            Result.success(backupFile)
        } catch (e: Exception) {
            Timber.e(e, "Errore nella creazione del backup")
            Result.failure(e)
        }
    }

    /**
     * Esporta il backup con condivisione tramite FileProvider
     */
    suspend fun exportBackup(): Result<Intent> = withContext(Dispatchers.IO) {
        try {
            val backupResult = createBackup()
            if (backupResult.isFailure) {
                return@withContext Result.failure(backupResult.exceptionOrNull()!!)
            }
            
            val backupFile = backupResult.getOrThrow()
            
            // Crea l'URI sicuro tramite FileProvider
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                backupFile
            )

            // Crea l'intent di condivisione
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Hashtag Suggest - Backup Sessione")
                putExtra(Intent.EXTRA_TEXT, "Ecco il backup della tua sessione Instagram per Hashtag Suggest")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            Result.success(shareIntent)
        } catch (e: Exception) {
            Timber.e(e, "Errore nell'esportazione del backup")
            Result.failure(e)
        }
    }

    /**
     * Importa una sessione da un file JSON di backup
     */
    suspend fun importBackup(file: File): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = file.readText()
            val backup = backupAdapter.fromJson(json)
                ?: return@withContext Result.failure(IllegalArgumentException("JSON backup non valido"))

            // Verifica che i campi obbligatori siano presenti
            if (backup.sessionId.isBlank() || backup.dsUserId.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Backup incompleto: sessionId o ds_user_id mancanti"))
            }

            // Crea e salva la sessione
            val session = InstagramSession(
                sessionId = backup.sessionId,
                dsUserId = backup.dsUserId,
                csrftoken = backup.csrftoken,
                mid = backup.mid,
                rur = backup.rur,
                lastVerified = backup.lastVerified,
                isValid = true
            )

            saveSession(session)
            
            Timber.d("Backup importato con successo per utente: ${backup.dsUserId}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Errore nell'importazione del backup")
            Result.failure(e)
        }
    }

    /**
     * Carica lo stato iniziale della sessione
     */
    private fun loadSessionState() {
        val sessionId = encryptedPrefs.getString(KEY_SESSION_ID, null)
        
        if (sessionId.isNullOrBlank()) {
            _sessionState.value = SessionState.NoSession
            return
        }

        val isValid = encryptedPrefs.getBoolean(KEY_IS_VALID, false)
        val lastVerified = encryptedPrefs.getLong(KEY_LAST_VERIFIED, 0)

        when {
            !isValid -> _sessionState.value = SessionState.Invalid("Sessione precedentemente invalidata")
            isSessionExpired() -> _sessionState.value = SessionState.Expired(lastVerified)
            else -> {
                val session = InstagramSession(
                    sessionId = sessionId,
                    dsUserId = encryptedPrefs.getString(KEY_DS_USER_ID, "") ?: "",
                    csrftoken = encryptedPrefs.getString(KEY_CSRF_TOKEN, "") ?: "",
                    mid = encryptedPrefs.getString(KEY_MID, "") ?: "",
                    rur = encryptedPrefs.getString(KEY_RUR, null),
                    lastVerified = lastVerified,
                    isValid = true
                )
                _sessionState.value = SessionState.Valid(session)
            }
        }
    }

    /**
     * Ottiene la versione dell'app
     */
    private fun getAppVersion(): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (e: Exception) {
            "1.0.0"
        }
    }

    /**
     * Genera la stringa cookie completa per le richieste HTTP
     */
    fun getCookieString(): String {
        val session = getCurrentSession() ?: return ""
        
        val cookies = mutableListOf<String>()
        cookies.add("sessionid=${session.sessionId}")
        if (session.dsUserId.isNotBlank()) cookies.add("ds_user_id=${session.dsUserId}")
        if (session.csrftoken.isNotBlank()) cookies.add("csrftoken=${session.csrftoken}")
        if (session.mid.isNotBlank()) cookies.add("mid=${session.mid}")
        session.rur?.let { cookies.add("rur=$it") }
        
        return cookies.joinToString("; ")
    }
}
