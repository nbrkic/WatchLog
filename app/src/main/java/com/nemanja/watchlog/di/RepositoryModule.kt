package com.nemanja.watchlog.di

import com.nemanja.watchlog.data.repository.BackupRepositoryImpl
import com.nemanja.watchlog.data.repository.CollectionRepositoryImpl
import com.nemanja.watchlog.data.repository.FavoriteRepositoryImpl
import com.nemanja.watchlog.data.repository.MovieRepositoryImpl
import com.nemanja.watchlog.data.repository.PeopleRepositoryImpl
import com.nemanja.watchlog.data.repository.SettingsRepositoryImpl
import com.nemanja.watchlog.data.repository.WatchedRepositoryImpl
import com.nemanja.watchlog.data.repository.WatchlistRepositoryImpl
import com.nemanja.watchlog.domain.repository.BackupRepository
import com.nemanja.watchlog.domain.repository.CollectionRepository
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.PeopleRepository
import com.nemanja.watchlog.domain.repository.SettingsRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMovieRepository(impl: MovieRepositoryImpl): MovieRepository

    @Binds
    @Singleton
    abstract fun bindWatchlistRepository(impl: WatchlistRepositoryImpl): WatchlistRepository

    @Binds
    @Singleton
    abstract fun bindWatchedRepository(impl: WatchedRepositoryImpl): WatchedRepository

    @Binds
    @Singleton
    abstract fun bindFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository

    @Binds
    @Singleton
    abstract fun bindCollectionRepository(impl: CollectionRepositoryImpl): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindPeopleRepository(impl: PeopleRepositoryImpl): PeopleRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
