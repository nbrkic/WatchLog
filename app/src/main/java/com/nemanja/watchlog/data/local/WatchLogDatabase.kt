package com.nemanja.watchlog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nemanja.watchlog.data.local.dao.BackupDao
import com.nemanja.watchlog.data.local.dao.CollectionDao
import com.nemanja.watchlog.data.local.dao.FavoriteDao
import com.nemanja.watchlog.data.local.dao.MovieDao
import com.nemanja.watchlog.data.local.dao.RatingDao
import com.nemanja.watchlog.data.local.dao.ReviewDao
import com.nemanja.watchlog.data.local.dao.UserPreferenceDao
import com.nemanja.watchlog.data.local.dao.WatchEntryDao
import com.nemanja.watchlog.data.local.dao.WatchSessionDao
import com.nemanja.watchlog.data.local.dao.WatchlistDao
import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.UserPreferenceEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity

@Database(
    entities = [
        MovieEntity::class,
        WatchEntryEntity::class,
        RatingEntity::class,
        ReviewEntity::class,
        WatchSessionEntity::class,
        WatchlistEntryEntity::class,
        FavoriteEntity::class,
        CollectionEntity::class,
        CollectionMovieEntity::class,
        UserPreferenceEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class WatchLogDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
    abstract fun watchEntryDao(): WatchEntryDao
    abstract fun ratingDao(): RatingDao
    abstract fun reviewDao(): ReviewDao
    abstract fun watchSessionDao(): WatchSessionDao
    abstract fun watchlistDao(): WatchlistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun collectionDao(): CollectionDao
    abstract fun userPreferenceDao(): UserPreferenceDao
    abstract fun backupDao(): BackupDao
}
