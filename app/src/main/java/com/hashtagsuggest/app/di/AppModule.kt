package com.hashtagsuggest.app.di

import android.content.Context
import com.hashtagsuggest.core.utils.AppLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Modulo Hilt a livello di applicazione.
 * Fornisce dipendenze globali come il logger e il context.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Fornisce il logger dell'applicazione per il debug
     */
    @Provides
    @Singleton
    fun provideAppLogger(@ApplicationContext context: Context): AppLogger {
        return AppLogger(context)
    }
}
