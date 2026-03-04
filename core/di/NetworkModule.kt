package com.hashtagsuggest.core.di

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.hashtagsuggest.data.api.InstagramApiService
import com.hashtagsuggest.data.api.interceptors.DelayInterceptor
import com.hashtagsuggest.data.api.interceptors.InstagramHeadersInterceptor
import com.hashtagsuggest.data.api.interceptors.LoggingInterceptor
import com.hashtagsuggest.data.local.session.SessionManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Modulo Hilt per la configurazione del networking.
 * Fornisce OkHttpClient, Retrofit, Moshi e i vari interceptor.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // URL base dell'API Instagram (mobile)
    private const val BASE_URL = "https://i.instagram.com/api/v1/"
    
    // Timeout per le richieste
    private const val CONNECT_TIMEOUT = 30L
    private const val READ_TIMEOUT = 30L
    private const val WRITE_TIMEOUT = 30L

    /**
     * Fornisce il MasterKey per EncryptedSharedPreferences
     */
    @Provides
    @Singleton
    fun provideMasterKey(@ApplicationContext context: Context): MasterKey {
        return MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    /**
     * Fornisce EncryptedSharedPreferences per salvare i dati di sessione in modo sicuro
     */
    @Provides
    @Singleton
    fun provideEncryptedSharedPreferences(
        @ApplicationContext context: Context,
        masterKey: MasterKey
    ): EncryptedSharedPreferences {
        return EncryptedSharedPreferences.create(
            context,
            "instagram_session_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        ) as EncryptedSharedPreferences
    }

    /**
     * Fornisce il SessionManager per gestire la sessione Instagram
     */
    @Provides
    @Singleton
    fun provideSessionManager(
        @ApplicationContext context: Context,
        encryptedPrefs: EncryptedSharedPreferences
    ): SessionManager {
        return SessionManager(context, encryptedPrefs)
    }

    /**
     * Fornisce l'interceptor per i delay random tra le richieste
     * (anti-ban: 900-2200ms tra richieste)
     */
    @Provides
    @Singleton
    fun provideDelayInterceptor(): DelayInterceptor {
        return DelayInterceptor(minDelayMs = 900, maxDelayMs = 2200)
    }

    /**
     * Fornisce l'interceptor per gli header Instagram
     * Simula l'app ufficiale Android
     */
    @Provides
    @Singleton
    fun provideInstagramHeadersInterceptor(sessionManager: SessionManager): InstagramHeadersInterceptor {
        return InstagramHeadersInterceptor(sessionManager)
    }

    /**
     * Fornisce l'interceptor per il logging delle richieste (solo in debug)
     */
    @Provides
    @Singleton
    fun provideLoggingInterceptor(): LoggingInterceptor {
        return LoggingInterceptor()
    }

    /**
     * Fornisce l'istanza di Moshi per la serializzazione JSON
     */
    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    /**
     * Fornisce l'OkHttpClient configurato con tutti gli interceptor
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(
        delayInterceptor: DelayInterceptor,
        headersInterceptor: InstagramHeadersInterceptor,
        loggingInterceptor: LoggingInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            // Interceptor per i delay (primo, per essere eseguito prima della richiesta)
            .addInterceptor(delayInterceptor)
            // Interceptor per gli header Instagram
            .addInterceptor(headersInterceptor)
            // Interceptor per il logging (ultimo, per vedere la richiesta completa)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    /**
     * Fornisce l'istanza Retrofit per le chiamate API
     */
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    /**
     * Fornisce il servizio API Instagram
     */
    @Provides
    @Singleton
    fun provideInstagramApiService(retrofit: Retrofit): InstagramApiService {
        return retrofit.create(InstagramApiService::class.java)
    }
}
