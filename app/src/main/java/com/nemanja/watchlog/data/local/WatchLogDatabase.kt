package com.nemanja.watchlog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.CollectionShowEntity
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.MoviePersonEntity
import com.nemanja.watchlog.data.local.entity.RankingEntity
import com.nemanja.watchlog.data.local.entity.RankingEntryEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.TvEpisodeWatchEntity
import com.nemanja.watchlog.data.local.entity.TvFavoriteEntity
import com.nemanja.watchlog.data.local.entity.TvShowEntity
import com.nemanja.watchlog.data.local.entity.TvShowNoteEntity
import com.nemanja.watchlog.data.local.entity.TvWatchlistEntity
import com.nemanja.watchlog.data.local.entity.UserPreferenceEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity

@Database(
    entities = [
        MovieEntity::class,
        MoviePersonEntity::class,
        WatchEntryEntity::class,
        RatingEntity::class,
        ReviewEntity::class,
        WatchSessionEntity::class,
        WatchlistEntryEntity::class,
        FavoriteEntity::class,
        CollectionEntity::class,
        CollectionMovieEntity::class,
        UserPreferenceEntity::class,
        TvShowEntity::class,
        TvWatchlistEntity::class,
        TvFavoriteEntity::class,
        TvEpisodeWatchEntity::class,
        TvShowNoteEntity::class,
        CollectionShowEntity::class,
        RankingEntity::class,
        RankingEntryEntity::class
    ],
    version = 9,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class WatchLogDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
    abstract fun peopleDao(): PeopleDao
    abstract fun watchEntryDao(): WatchEntryDao
    abstract fun ratingDao(): RatingDao
    abstract fun reviewDao(): ReviewDao
    abstract fun watchSessionDao(): WatchSessionDao
    abstract fun watchlistDao(): WatchlistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun collectionDao(): CollectionDao
    abstract fun userPreferenceDao(): UserPreferenceDao
    abstract fun backupDao(): BackupDao
    abstract fun tvShowDao(): TvShowDao
    abstract fun tvWatchlistDao(): TvWatchlistDao
    abstract fun tvFavoriteDao(): TvFavoriteDao
    abstract fun tvProgressDao(): TvProgressDao
    abstract fun tvShowNoteDao(): TvShowNoteDao
    abstract fun rankingDao(): RankingDao
}
