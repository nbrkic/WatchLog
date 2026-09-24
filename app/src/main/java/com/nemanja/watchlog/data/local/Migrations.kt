package com.nemanja.watchlog.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the movie's original language, used as a taste signal by the recommendation engine. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE movies ADD COLUMN originalLanguage TEXT")
    }
}

/**
 * Adds the derived cache of directors / top-billed actors per kept movie. Nothing is copied over:
 * the table starts empty and is refilled from TMDB in the background.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `movie_people` (`movieId` INTEGER NOT NULL, `personId` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, `role` TEXT NOT NULL, `billingOrder` INTEGER NOT NULL, " +
                "PRIMARY KEY(`movieId`, `personId`, `role`), " +
                "FOREIGN KEY(`movieId`) REFERENCES `movies`(`tmdbId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
    }
}

/**
 * Adds shows: their cache, watchlist, favorites, watched episodes and the user's rating/review per show. Nothing
 * is copied over - shows are a separate world from movies (TMDB numbers them separately), so every table starts
 * empty and no movie data is touched.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tv_shows` (`tmdbId` INTEGER NOT NULL, `name` TEXT NOT NULL, `posterPath` TEXT, " +
                "`backdropPath` TEXT, `firstAirDate` TEXT, `voteAverage` REAL NOT NULL, `genreIds` TEXT NOT NULL, " +
                "`cachedAt` INTEGER NOT NULL, `originalLanguage` TEXT, `episodeRuntime` INTEGER, `seasonCounts` TEXT, " +
                "`lastAiredSeason` INTEGER, `lastAiredEpisode` INTEGER, PRIMARY KEY(`tmdbId`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tv_watchlist` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`showId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`showId`) REFERENCES `tv_shows`(`tmdbId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tv_watchlist_showId` ON `tv_watchlist` (`showId`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tv_favorites` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`showId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`showId`) REFERENCES `tv_shows`(`tmdbId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tv_favorites_showId` ON `tv_favorites` (`showId`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tv_episode_watches` (`showId` INTEGER NOT NULL, `seasonNumber` INTEGER NOT NULL, " +
                "`episodeNumber` INTEGER NOT NULL, `watchedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`showId`, `seasonNumber`, `episodeNumber`), " +
                "FOREIGN KEY(`showId`) REFERENCES `tv_shows`(`tmdbId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tv_show_notes` (`showId` INTEGER NOT NULL, `rating` INTEGER, `review` TEXT, " +
                "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`showId`), " +
                "FOREIGN KEY(`showId`) REFERENCES `tv_shows`(`tmdbId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
    }
}

/** Lets a collection hold shows as well as movies; the new table starts empty. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `collection_shows` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`collectionId` INTEGER NOT NULL, `showId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`collectionId`) REFERENCES `collections`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`showId`) REFERENCES `tv_shows`(`tmdbId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_collection_shows_collectionId_showId` ON `collection_shows` (`collectionId`, `showId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_shows_showId` ON `collection_shows` (`showId`)")
    }
}
