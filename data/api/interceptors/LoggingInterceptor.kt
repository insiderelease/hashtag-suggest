package com.hashtagsuggest.data.api.interceptors

import com.hashtagsuggest.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import timber.log.Timber
import java.io.IOException

/**
 * Interceptor per il logging delle richieste HTTP.
 * 
 * In modalità DEBUG, logga tutti i dettagli delle richieste e risposte.
 * In modalità RELEASE, logga solo informazioni essenziali.
 * 
 * NOTA: In produzione, evitare di loggare dati sensibili come cookie di sessione.
 */
class LoggingInterceptor : Interceptor {

    private val loggingInterceptor = HttpLoggingInterceptor { message ->
        Timber.tag("OkHttp").d(message)
    }.apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.BASIC
        }
    }

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        // Usa l'interceptor standard di OkHttp per il logging
        return loggingInterceptor.intercept(chain)
    }
}
