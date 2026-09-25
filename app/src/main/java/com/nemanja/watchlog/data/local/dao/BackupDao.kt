package com.nemanja.watchlog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.CollectionShowEntity
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.RankingEntity
import com.nemanja.watchlog.data.local.entity.RankingEntryEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.TvEpisodeWatchEntity
import com.nemanja.watchlog.data.local.entity.TvFavoriteEntity
import com.nemanja.watchlog.data.local.entity.TvShowEntity
import com.nemanja.watchlog.data.local.entity.TvShowNoteEntity
import com.nemanja.watchlog.data.local.entity.TvWatchlistEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity

/** Whole-table reads, bulk inserts and wipes used only by export / import / clear-data. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM movies") suspend fun movies(): List<MovieEntity>
    @Query("SELECT * FROM watch_entries") suspend fun watchEntries(): List<WatchEntryEntity>
    @Query("SELECT * FROM ratings") suspend fun ratings(): List<RatingEntity>
    @Query("SELECT * FROM reviews") suspend fun reviews(): List<ReviewEntity>
    @Query("SELECT * FROM watch_sessions") suspend fun sessions(): List<WatchSessionEntity>
    @Query("SELECT * FROM watchlist_entries") suspend fun watchlist(): List<WatchlistEntryEntity>
    @Query("SELECT * FROM favorites") suspend fun favorites(): List<FavoriteEntity>
    @Query("SELECT * FROM collections") suspend fun collections(): List<CollectionEntity>
    @Query("SELECT * FROM collection_movies") suspend fun collectionMovies(): List<CollectionMovieEntity>
    @Query("SELECT * FROM tv_shows") suspend fun shows(): List<TvShowEntity>
    @Query("SELECT * FROM tv_watchlist") suspend fun showWatchlist(): List<TvWatchlistEntity>
    @Query("SELECT * FROM tv_favorites") suspend fun showFavorites(): List<TvFavoriteEntity>
    @Query("SELECT * FROM tv_episode_watches") suspend fun episodeWatches(): List<TvEpisodeWatchEntity>
    @Query("SELECT * FROM tv_show_notes") suspend fun showNotes(): List<TvShowNoteEntity>
    @Query("SELECT * FROM collection_shows") suspend fun collectionShows(): List<CollectionShowEntity>
    @Query("SELECT * FROM rankings") suspend fun rankings(): List<RankingEntity>
    @Query("SELECT * FROM ranking_entries") suspend fun rankingEntries(): List<RankingEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMovies(items: List<MovieEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertWatchEntries(items: List<WatchEntryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertRatings(items: List<RatingEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertReviews(items: List<ReviewEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSessions(items: List<WatchSessionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertWatchlist(items: List<WatchlistEntryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertFavorites(items: List<FavoriteEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCollections(items: List<CollectionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCollectionMovies(items: List<CollectionMovieEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertShows(items: List<TvShowEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertShowWatchlist(items: List<TvWatchlistEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertShowFavorites(items: List<TvFavoriteEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertEpisodeWatches(items: List<TvEpisodeWatchEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertShowNotes(items: List<TvShowNoteEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCollectionShows(items: List<CollectionShowEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertRankings(items: List<RankingEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertRankingEntries(items: List<RankingEntryEntity>)

    // Children before parents, so the wipe never depends on cascade behavior.
    @Query("DELETE FROM ratings") suspend fun deleteRatings()
    @Query("DELETE FROM reviews") suspend fun deleteReviews()
    @Query("DELETE FROM watch_sessions") suspend fun deleteSessions()
    @Query("DELETE FROM watch_entries") suspend fun deleteWatchEntries()
    @Query("DELETE FROM watchlist_entries") suspend fun deleteWatchlist()
    @Query("DELETE FROM favorites") suspend fun deleteFavorites()
    @Query("DELETE FROM collection_movies") suspend fun deleteCollectionMovies()
    @Query("DELETE FROM collections") suspend fun deleteCollections()
    @Query("DELETE FROM movies") suspend fun deleteMovies()
    @Query("DELETE FROM collection_shows") suspend fun deleteCollectionShows()
    @Query("DELETE FROM tv_show_notes") suspend fun deleteShowNotes()
    @Query("DELETE FROM tv_episode_watches") suspend fun deleteEpisodeWatches()
    @Query("DELETE FROM tv_favorites") suspend fun deleteShowFavorites()
    @Query("DELETE FROM tv_watchlist") suspend fun deleteShowWatchlist()
    @Query("DELETE FROM tv_shows") suspend fun deleteShows()
    @Query("DELETE FROM ranking_entries") suspend fun deleteRankingEntries()
    @Query("DELETE FROM rankings") suspend fun deleteRankings()
}
