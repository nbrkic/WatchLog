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

/**
 * Personal ratings become half-point decimals (8.5): the rating columns change from INTEGER to REAL. SQLite cannot
 * change a column's type in place, so both tables are rebuilt with their rows copied over (8 becomes 8.0).
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `ratings_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`watchEntryId` INTEGER NOT NULL, `value` REAL NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`watchEntryId`) REFERENCES `watch_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO `ratings_new` (`id`, `watchEntryId`, `value`, `updatedAt`) " +
                "SELECT `id`, `watchEntryId`, CAST(`value` AS REAL), `updatedAt` FROM `ratings`"
        )
        db.execSQL("DROP TABLE `ratings`")
        db.execSQL("ALTER TABLE `ratings_new` RENAME TO `ratings`")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_ratings_watchEntryId` ON `ratings` (`watchEntryId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tv_show_notes_new` (`showId` INTEGER NOT NULL, `rating` REAL, `review` TEXT, " +
                "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`showId`), " +
                "FOREIGN KEY(`showId`) REFERENCES `tv_shows`(`tmdbId`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO `tv_show_notes_new` (`showId`, `rating`, `review`, `updatedAt`) " +
                "SELECT `showId`, CAST(`rating` AS REAL), `review`, `updatedAt` FROM `tv_show_notes`"
        )
        db.execSQL("DROP TABLE `tv_show_notes`")
        db.execSQL("ALTER TABLE `tv_show_notes_new` RENAME TO `tv_show_notes`")
    }
}

/**
 * A "legacy watch" is something watched a while ago with no date known: it is in the watched list but has no place
 * in time. Both kinds of watch get a flag; nothing existing changes (every current watch keeps its date).
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `watch_entries` ADD COLUMN `isLegacy` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `tv_episode_watches` ADD COLUMN `isLegacy` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * The user's own rankings ("my top 10 movies of all time") and their entries. New tables, so nothing existing is
 * touched. An entry copies the title's name, poster and year instead of pointing at the movie or show tables.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rankings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`description` TEXT, `size` INTEGER NOT NULL, `kind` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `ranking_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`rankingId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `mediaId` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
                "`posterPath` TEXT, `year` TEXT, `position` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`rankingId`) REFERENCES `rankings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ranking_entries_rankingId` ON `ranking_entries` (`rankingId`)")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_ranking_entries_rankingId_mediaType_mediaId` " +
                "ON `ranking_entries` (`rankingId`, `mediaType`, `mediaId`)"
        )
    }
}
