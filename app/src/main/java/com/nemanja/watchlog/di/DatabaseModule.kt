package com.nemanja.watchlog.di

import android.content.Context
import androidx.room.Room
import com.nemanja.watchlog.data.local.MIGRATION_2_3
import com.nemanja.watchlog.data.local.MIGRATION_3_4
import com.nemanja.watchlog.data.local.MIGRATION_4_5
import com.nemanja.watchlog.data.local.MIGRATION_5_6
import com.nemanja.watchlog.data.local.MIGRATION_6_7
import com.nemanja.watchlog.data.local.MIGRATION_7_8
import com.nemanja.watchlog.data.local.MIGRATION_8_9
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.BackupDao
import com.nemanja.watchlog.data.local.dao.CollectionDao
import com.nemanja.watchlog.data.local.dao.FavoriteDao
import com.nemanja.watchlog.data.local.dao.MovieDao
import com.nemanja.watchlog.data.local.dao.PeopleDao
import com.nemanja.watchlog.data.local.dao.RankingDao
import com.nemanja.watchlog.data.local.dao.RatingDao
import com.nemanja.watchlog.data.local.dao.ReviewDao
import com.nemanja.watchlog.data.local.dao.TvFavoriteDao
import com.nemanja.watchlog.data.local.dao.TvProgressDao
import com.nemanja.watchlog.data.local.dao.TvShowDao
import com.nemanja.watchlog.data.local.dao.TvShowNoteDao
import com.nemanja.watchlog.data.local.dao.TvWatchlistDao
import com.nemanja.watchlog.data.local.dao.UserPreferenceDao
import com.nemanja.watchlog.data.local.dao.WatchEntryDao
import com.nemanja.watchlog.data.local.dao.WatchSessionDao
import com.nemanja.watchlog.data.local.dao.WatchlistDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WatchLogDatabase =
        Room.databaseBuilder(context, WatchLogDatabase::class.java, "watchlog.db")
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideMovieDao(db: WatchLogDatabase): MovieDao = db.movieDao()

    @Provides
    fun providePeopleDao(db: WatchLogDatabase): PeopleDao = db.peopleDao()

    @Provides
    fun provideWatchEntryDao(db: WatchLogDatabase): WatchEntryDao = db.watchEntryDao()

    @Provides
    fun provideRatingDao(db: WatchLogDatabase): RatingDao = db.ratingDao()

    @Provides
    fun provideReviewDao(db: WatchLogDatabase): ReviewDao = db.reviewDao()

    @Provides
    fun provideWatchSessionDao(db: WatchLogDatabase): WatchSessionDao = db.watchSessionDao()

    @Provides
    fun provideWatchlistDao(db: WatchLogDatabase): WatchlistDao = db.watchlistDao()

    @Provides
    fun provideFavoriteDao(db: WatchLogDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun provideCollectionDao(db: WatchLogDatabase): CollectionDao = db.collectionDao()

    @Provides
    fun provideUserPreferenceDao(db: WatchLogDatabase): UserPreferenceDao = db.userPreferenceDao()

    @Provides
    fun provideBackupDao(db: WatchLogDatabase): BackupDao = db.backupDao()

    @Provides
    fun provideRankingDao(db: WatchLogDatabase): RankingDao = db.rankingDao()

    @Provides
    fun provideTvShowDao(db: WatchLogDatabase): TvShowDao = db.tvShowDao()

    @Provides
    fun provideTvWatchlistDao(db: WatchLogDatabase): TvWatchlistDao = db.tvWatchlistDao()

    @Provides
    fun provideTvFavoriteDao(db: WatchLogDatabase): TvFavoriteDao = db.tvFavoriteDao()

    @Provides
    fun provideTvProgressDao(db: WatchLogDatabase): TvProgressDao = db.tvProgressDao()

    @Provides
    fun provideTvShowNoteDao(db: WatchLogDatabase): TvShowNoteDao = db.tvShowNoteDao()
}
