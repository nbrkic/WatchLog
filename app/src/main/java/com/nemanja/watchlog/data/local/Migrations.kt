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
