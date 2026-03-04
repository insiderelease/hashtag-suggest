package com.hashtagsuggest.data.api.interceptors

import com.hashtagsuggest.data.local.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import java.io.IOException
import java.util.UUID

/**
 * Interceptor che aggiunge gli header necessari per mimare l'app Instagram ufficiale Android.
 * 
 * Questi header sono fondamentali per evitare il ban:
 * - User-Agent: identifica come app Instagram Android ufficiale
 * - X-IG-App-ID: ID applicazione Instagram
 * - X-IG-WWW-Claim: claim per autenticazione
 * - Cookie: sessione utente
 * 
 * NOTA: Gli header sono aggiornati a versioni recenti (2024-2026) ma potrebbero
 * richiedere aggiornamenti periodici in base ai cambiamenti di Instagram.
 */
class InstagramHeadersInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    companion object {
        // Header costanti (aggiornate per 2024-2026)
        private const val X_IG_APP_ID = "936619743392459"
        private const val X_IG_WWW_CLAIM = "0"
        
        // User-Agent che simula Instagram Android su Samsung Galaxy S21 Ultra
        // Formato: Instagram [version] Android [sdk]/[release]; [dpi]; [resolution]; [manufacturer]; [model]; [device]; [cpu]; [language]; [version_code]
        private const val USER_AGENT = "Instagram 345.0.0.0.0 Android (30/11; 480dpi; 1080x2340; samsung; SM-G998B; star2qltecs; exynos992; it_IT; 678912345)"
        
        // Altri header comuni
        private const val ACCEPT = "*/*"
        private const val ACCEPT_LANGUAGE = "it-IT,it;q=0.9,en-US;q=0.8,en;q=0.7"
        private const val X_REQUESTED_WITH = "XMLHttpRequest"
        private const val REFERER = "https://www.instagram.com/"
        private const val AUTHORITY = "i.instagram.com"
    }

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        
        // Ottieni la sessione corrente
        val session = sessionManager.getCurrentSession()
        
        // Costruisci la richiesta con gli header aggiornati
        val builder = originalRequest.newBuilder()
            
            // Header essenziali per mimare l'app ufficiale
            .header("User-Agent", USER_AGENT)
            .header("X-IG-App-ID", X_IG_APP_ID)
            .header("X-IG-WWW-Claim", X_IG_WWW_CLAIM)
            
            // Header standard
            .header("Accept", ACCEPT)
            .header("Accept-Language", ACCEPT_LANGUAGE)
            .header("X-Requested-With", X_REQUESTED_WITH)
            .header("Referer", REFERER)
            .header("Authority", AUTHORITY)
            
            // Header per prevenire caching
            .header("Cache-Control", "no-cache")
            .header("Pragma", "no-cache")
        
        // Aggiungi X-CSRFToken se disponibile
        if (session?.csrftoken?.isNotBlank() == true) {
            builder.header("X-CSRFToken", session.csrftoken)
        }
        
        // Aggiungi i cookie di sessione
        if (session != null) {
            val cookieString = buildCookieString(session)
            if (cookieString.isNotBlank()) {
                builder.header("Cookie", cookieString)
                Timber.d("Cookie aggiunti alla richiesta")
            }
        }
        
        // Genera un UUID per la richiesta (se necessario)
        builder.header("X-Pigeon-Session-Id", generateUUID())
        builder.header("X-Pigeon-Rawclienttime", System.currentTimeMillis().toString())
        
        val newRequest = builder.build()
        
        Timber.d("Richiesta a: ${newRequest.url}")
        Timber.d("Headers: ${newRequest.headers}")
        
        return chain.proceed(newRequest)
    }
    
    /**
     * Costruisce la stringa cookie completa
     */
    private fun buildCookieString(session: com.hashtagsuggest.data.model.session.InstagramSession): String {
        val cookies = mutableListOf<String>()
        
        // Cookie essenziali
        cookies.add("sessionid=${session.sessionId}")
        
        if (session.dsUserId.isNotBlank()) {
            cookies.add("ds_user_id=${session.dsUserId}")
        }
        
        if (session.csrftoken.isNotBlank()) {
            cookies.add("csrftoken=${session.csrftoken}")
        }
        
        if (session.mid.isNotBlank()) {
            cookies.add("mid=${session.mid}")
        }
        
        session.rur?.let {
            cookies.add("rur=$it")
        }
        
        return cookies.joinToString("; ")
    }
    
    /**
     * Genera un UUID univoco per la richiesta
     */
    private fun generateUUID(): String {
        return UUID.randomUUID().toString()
    }
}
