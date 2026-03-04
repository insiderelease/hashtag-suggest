package com.hashtagsuggest.data.repository

import com.hashtagsuggest.data.api.InstagramApiService
import com.hashtagsuggest.data.local.session.SessionManager
import com.hashtagsuggest.data.model.api.InstagramErrorResponse
import com.hashtagsuggest.data.model.api.InstagramErrorType
import com.hashtagsuggest.data.model.user.InstagramUser
import com.hashtagsuggest.domain.model.ScanResult
import com.hashtagsuggest.domain.repository.InstagramRepository
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementazione del repository Instagram.
 * 
 * Gestisce:
 * - Chiamate API a Instagram
 * - Gestione errori (429, challenge, login_required)
 * - Rate limiting e conteggio richieste
 * - Mapping da risposte API a modelli di dominio
 * 
 * NOTA: Tutte le chiamate sono protette da try-catch per gestire graceful degradation.
 */
@Singleton
class InstagramRepositoryImpl @Inject constructor(
    private val apiService: InstagramApiService,
    private val sessionManager: SessionManager,
    private val moshi: Moshi
) : InstagramRepository {

    companion object {
        // Codici errore HTTP
        private const val HTTP_TOO_MANY_REQUESTS = 429
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_FORBIDDEN = 403
        private const val HTTP_NOT_FOUND = 404
    }

    /**
     * Verifica la validità della sessione corrente.
     * Usa l'endpoint web_profile_info con un username di test.
     */
    override suspend fun verifySession(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            // Verifica che esista una sessione
            if (!sessionManager.hasValidSession()) {
                return@withContext Result.failure(IllegalStateException("Nessuna sessione disponibile"))
            }

            // Verifica il limite richieste
            if (!sessionManager.incrementRequestCount()) {
                return@withContext Result.failure(IllegalStateException("Limite richieste raggiunto"))
            }

            // Prova a fare una chiamata di test (usa "instagram" come username test)
            val response = apiService.getWebProfileInfo("instagram")

            if (response.isSuccessful) {
                Timber.d("Sessione verificata con successo")
                Result.success(true)
            } else {
                val error = parseError(response.errorBody()?.string())
                handleApiError(error, response.code())
                Result.failure(mapErrorToException(error, response.code()))
            }
        } catch (e: Exception) {
            Timber.e(e, "Errore nella verifica sessione")
            Result.failure(e)
        }
    }

    /**
     * Ottiene i post recenti di un hashtag e estrae gli utenti.
     */
    override suspend fun getHashtagRecentUsers(hashtag: String): Result<List<InstagramUser>> = 
        withContext(Dispatchers.IO) {
            try {
                // Verifica limite richieste
                if (!sessionManager.incrementRequestCount()) {
                    return@withContext Result.failure(IllegalStateException("Limite richieste raggiunto"))
                }

                Timber.d("Recupero post recenti per hashtag: $hashtag")
                
                val response = apiService.getHashtagRecent(hashtag)

                if (response.isSuccessful) {
                    val body = response.body()
                    val users = mutableListOf<InstagramUser>()
                    
                    // Estrai gli utenti dai post
                    body?.recent?.sections?.forEach { section ->
                        section.layoutContent?.medias?.forEach { mediaWrapper ->
                            mediaWrapper.media?.user?.let { mediaUser ->
                                users.add(
                                    InstagramUser(
                                        id = mediaUser.pk ?: "",
                                        username = mediaUser.username ?: "",
                                        fullName = mediaUser.fullName ?: "",
                                        profilePicUrl = mediaUser.profilePicUrl,
                                        isPrivate = mediaUser.isPrivate ?: false,
                                        isVerified = mediaUser.isVerified ?: false
                                    )
                                )
                            }
                        }
                    }

                    Timber.d("Trovati ${users.size} utenti per #$hashtag")
                    Result.success(users.distinctBy { it.id }) // Rimuovi duplicati
                } else {
                    val error = parseError(response.errorBody()?.string())
                    handleApiError(error, response.code())
                    Result.failure(mapErrorToException(error, response.code()))
                }
            } catch (e: Exception) {
                Timber.e(e, "Errore nel recupero hashtag recent")
                Result.failure(e)
            }
        }

    /**
     * Ottiene le informazioni dettagliate di un utente.
     */
    override suspend fun getUserInfo(userId: String): Result<InstagramUser> = 
        withContext(Dispatchers.IO) {
            try {
                // Verifica limite richieste
                if (!sessionManager.incrementRequestCount()) {
                    return@withContext Result.failure(IllegalStateException("Limite richieste raggiunto"))
                }

                Timber.d("Recupero info utente: $userId")
                
                val response = apiService.getUserInfo(userId)

                if (response.isSuccessful) {
                    val userInfo = response.body()?.user
                        ?: return@withContext Result.failure(IllegalStateException("Risposta vuota"))

                    val user = InstagramUser(
                        id = userInfo.pk ?: userId,
                        username = userInfo.username ?: "",
                        fullName = userInfo.fullName ?: "",
                        profilePicUrl = userInfo.profilePicUrl,
                        biography = userInfo.biography,
                        followersCount = userInfo.followerCount ?: 0,
                        followingCount = userInfo.followingCount ?: 0,
                        mediaCount = userInfo.mediaCount ?: 0,
                        isPrivate = userInfo.isPrivate ?: false,
                        isVerified = userInfo.isVerified ?: false,
                        isBusiness = userInfo.isBusiness ?: false,
                        externalUrl = userInfo.externalUrl
                    )

                    Result.success(user)
                } else {
                    val error = parseError(response.errorBody()?.string())
                    handleApiError(error, response.code())
                    Result.failure(mapErrorToException(error, response.code()))
                }
            } catch (e: Exception) {
                Timber.e(e, "Errore nel recupero info utente: $userId")
                Result.failure(e)
            }
        }

    /**
     * Ottiene la data dell'ultimo post di un utente.
     */
    override suspend fun getUserLastPostTimestamp(userId: String): Result<Long?> = 
        withContext(Dispatchers.IO) {
            try {
                // Verifica limite richieste
                if (!sessionManager.incrementRequestCount()) {
                    return@withContext Result.failure(IllegalStateException("Limite richieste raggiunto"))
                }

                val response = apiService.getUserFeed(userId)

                if (response.isSuccessful) {
                    val items = response.body()?.items
                    val lastPostTimestamp = items?.firstOrNull()?.takenAt
                    Result.success(lastPostTimestamp)
                } else {
                    val error = parseError(response.errorBody()?.string())
                    handleApiError(error, response.code())
                    Result.failure(mapErrorToException(error, response.code()))
                }
            } catch (e: Exception) {
                Timber.e(e, "Errore nel recupero feed utente: $userId")
                Result.failure(e)
            }
        }

    /**
     * Esegue una scansione completa di un hashtag.
     * Emette i risultati man mano che vengono trovati.
     */
    override fun scanHashtag(hashtag: String): Flow<ScanResult> = flow {
        emit(ScanResult.Loading)

        try {
            // 1. Ottieni gli utenti dal hashtag
            val usersResult = getHashtagRecentUsers(hashtag)
            
            if (usersResult.isFailure) {
                emit(ScanResult.Error(usersResult.exceptionOrNull()?.message ?: "Errore sconosciuto"))
                return@flow
            }

            val users = usersResult.getOrThrow()
            emit(ScanResult.UsersFound(users.size))

            // 2. Per ogni utente, ottieni le info dettagliate
            val detailedUsers = mutableListOf<InstagramUser>()
            
            users.forEachIndexed { index, user ->
                // Verifica se siamo vicini al limite
                if (sessionManager.isNearLimit()) {
                    emit(ScanResult.Warning("Avvicinandosi al limite richieste"))
                }

                // Verifica se abbiamo superato il limite
                if (sessionManager.getRequestCount() >= SessionManager.MAX_REQUESTS_PER_SESSION) {
                    emit(ScanResult.Error("Limite richieste sessione raggiunto"))
                    return@flow
                }

                emit(ScanResult.Progress(index + 1, users.size, user.username))

                // Ottieni info dettagliate
                val infoResult = getUserInfo(user.id)
                
                if (infoResult.isSuccess) {
                    val detailedUser = infoResult.getOrThrow()
                    
                    // Ottieni ultimo post
                    val lastPostResult = getUserLastPostTimestamp(user.id)
                    val lastPostTimestamp = lastPostResult.getOrNull()
                    
                    val finalUser = detailedUser.copy(lastPostTimestamp = lastPostTimestamp)
                    detailedUsers.add(finalUser)
                    
                    emit(ScanResult.UserProcessed(finalUser))
                }

                // Piccolo delay aggiuntivo tra richieste utente
                kotlinx.coroutines.delay(500)
            }

            emit(ScanResult.Success(detailedUsers))
        } catch (e: Exception) {
            Timber.e(e, "Errore durante la scansione")
            emit(ScanResult.Error(e.message ?: "Errore durante la scansione"))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Parsa l'errore dalla risposta JSON.
     */
    private fun parseError(errorBody: String?): InstagramErrorResponse? {
        return try {
            errorBody?.let {
                moshi.adapter(InstagramErrorResponse::class.java).fromJson(it)
            }
        } catch (e: Exception) {
            Timber.e(e, "Errore nel parsing della risposta errore")
            null
        }
    }

    /**
     * Gestisce gli errori API specifici di Instagram.
     */
    private suspend fun handleApiError(error: InstagramErrorResponse?, httpCode: Int) {
        when {
            httpCode == HTTP_TOO_MANY_REQUESTS -> {
                Timber.w("Rate limit raggiunto (429)")
                sessionManager.invalidateSession("Rate limit raggiunto")
            }
            error?.errorType == "checkpoint_challenge_required" -> {
                Timber.w("Challenge richiesto")
                sessionManager.invalidateSession("Challenge richiesto")
            }
            error?.errorType == "login_required" -> {
                Timber.w("Login richiesto - sessione scaduta")
                sessionManager.invalidateSession("Sessione scaduta")
            }
            httpCode == HTTP_UNAUTHORIZED -> {
                Timber.w("Non autorizzato (401)")
                sessionManager.invalidateSession("Non autorizzato")
            }
        }
    }

    /**
     * Mappa l'errore API a un'eccezione specifica.
     */
    private fun mapErrorToException(error: InstagramErrorResponse?, httpCode: Int): Exception {
        return when {
            httpCode == HTTP_TOO_MANY_REQUESTS -> 
                RateLimitException("Troppe richieste. Attendi prima di riprovare.")
            error?.errorType == "checkpoint_challenge_required" -> 
                ChallengeRequiredException("Instagram richiede una verifica. Accedi dal browser.")
            error?.errorType == "login_required" -> 
                LoginRequiredException("Sessione scaduta. Estrai nuovamente il sessionid.")
            error?.message != null -> 
                InstagramApiException(error.message)
            else -> 
                InstagramApiException("Errore API Instagram (HTTP $httpCode)")
        }
    }

    // Eccezioni specifiche
    class RateLimitException(message: String) : Exception(message)
    class ChallengeRequiredException(message: String) : Exception(message)
    class LoginRequiredException(message: String) : Exception(message)
    class InstagramApiException(message: String) : Exception(message)
}
