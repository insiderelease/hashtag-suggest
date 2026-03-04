package com.hashtagsuggest.data.api.interceptors

import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import java.io.IOException
import kotlin.random.Random

/**
 * Interceptor che aggiunge un delay random tra le richieste HTTP.
 * 
 * Questo è un meccanismo anti-ban fondamentale: simula il comportamento umano
 * aggiungendo pause tra le richieste, rendendo più difficile il rilevamento automatizzato.
 * 
 * @property minDelayMs Delay minimo in millisecondi (default: 900ms)
 * @property maxDelayMs Delay massimo in millisecondi (default: 2200ms)
 */
class DelayInterceptor(
    private val minDelayMs: Long = 900,
    private val maxDelayMs: Long = 2200
) : Interceptor {

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        // Genera un delay random tra min e max
        val delay = Random.nextLong(minDelayMs, maxDelayMs + 1)
        
        Timber.d("DelayInterceptor: attesa di ${delay}ms prima della richiesta")
        
        // Attendi il tempo generato
        Thread.sleep(delay)
        
        // Procedi con la richiesta
        return chain.proceed(chain.request())
    }
}
