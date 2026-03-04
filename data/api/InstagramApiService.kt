package com.hashtagsuggest.data.api

import com.hashtagsuggest.data.model.api.HashtagRecentResponse
import com.hashtagsuggest.data.model.api.UserInfoResponse
import com.hashtagsuggest.data.model.api.WebProfileInfoResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Interfaccia Retrofit per le chiamate API Instagram.
 * 
 * NOTA: Queste sono API private/non documentate di Instagram.
 * Possono cambiare in qualsiasi momento. L'app deve gestire gracefully i cambiamenti.
 * 
 * Base URL: https://i.instagram.com/api/v1/
 */
interface InstagramApiService {

    /**
     * Verifica la validità della sessione ottenendo le info del profilo utente.
     * Usato durante l'onboarding per verificare che il sessionid sia valido.
     * 
     * GET /api/v1/users/web_profile_info/?username={username}
     * 
     * @param username Username dell'account (opzionale, può essere qualsiasi)
     * @return Response con le info del profilo o errore se sessione invalida
     */
    @GET("users/web_profile_info/")
    suspend fun getWebProfileInfo(
        @Query("username") username: String
    ): Response<WebProfileInfoResponse>

    /**
     * Ottiene i post recenti di un hashtag.
     * 
     * GET /api/v1/tags/{hashtag}/recent/
     * 
     * @param hashtag Nome dell'hashtag (senza #)
     * @return Response con i post recenti
     */
    @GET("tags/{hashtag}/recent/")
    suspend fun getHashtagRecent(
        @Path("hashtag") hashtag: String
    ): Response<HashtagRecentResponse>

    /**
     * Ottiene le informazioni di un utente dato il suo ID.
     * Versione leggera rispetto a web_profile_info.
     * 
     * GET /api/v1/users/{user_id}/info/
     * 
     * @param userId ID numerico dell'utente
     * @return Response con le info dell'utente
     */
    @GET("users/{user_id}/info/")
    suspend fun getUserInfo(
        @Path("user_id") userId: String
    ): Response<UserInfoResponse>

    /**
     * Ottiene i media recenti di un utente.
     * Utile per determinare l'ultimo post.
     * 
     * GET /api/v1/feed/user/{user_id}/
     * 
     * @param userId ID numerico dell'utente
     * @return Response con i media dell'utente
     */
    @GET("feed/user/{user_id}/")
    suspend fun getUserFeed(
        @Path("user_id") userId: String
    ): Response<com.hashtagsuggest.data.model.api.UserFeedResponse>

    /**
     * Endpoint alternativo per hashtag (discover/explore).
     * Fallback se tags/{hashtag}/recent/ non funziona.
     * 
     * GET /api/v1/discover/web/explore/?query=%23{hashtag}
     * 
     * @param query Query di ricerca (con %23 per #)
     * @param uuid UUID univoco per la richiesta
     * @return Response con i risultati explore
     */
    @GET("discover/web/explore/")
    suspend fun exploreHashtag(
        @Query("query") query: String,
        @Query("_uuid") uuid: String
    ): Response<com.hashtagsuggest.data.model.api.ExploreResponse>
}
