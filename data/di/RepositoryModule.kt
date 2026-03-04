package com.hashtagsuggest.data.di

import com.hashtagsuggest.data.repository.HashtagRepositoryImpl
import com.hashtagsuggest.data.repository.InstagramRepositoryImpl
import com.hashtagsuggest.data.repository.PreferencesRepositoryImpl
import com.hashtagsuggest.data.repository.ScanRepositoryImpl
import com.hashtagsuggest.domain.repository.HashtagRepository
import com.hashtagsuggest.domain.repository.InstagramRepository
import com.hashtagsuggest.domain.repository.PreferencesRepository
import com.hashtagsuggest.domain.repository.ScanRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Modulo Hilt per l'iniezione dei repository.
 * Usa @Binds per legare le implementazioni alle interfacce.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindInstagramRepository(
        impl: InstagramRepositoryImpl
    ): InstagramRepository

    @Binds
    @Singleton
    abstract fun bindHashtagRepository(
        impl: HashtagRepositoryImpl
    ): HashtagRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(
        impl: PreferencesRepositoryImpl
    ): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindScanRepository(
        impl: ScanRepositoryImpl
    ): ScanRepository
}
