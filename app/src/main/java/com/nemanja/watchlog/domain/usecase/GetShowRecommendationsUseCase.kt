package com.nemanja.watchlog.domain.usecase

import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.DiscoverSort
import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.WatchlistItem
import com.nemanja.watchlog.domain.model.asMovie
import com.nemanja.watchlog.domain.recommendation.Candidate
import com.nemanja.watchlog.domain.recommendation.CandidateSource
import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.domain.recommendation.RecommendationScorer
import com.nemanja.watchlog.domain.recommendation.RecommendationsResult
import com.nemanja.watchlog.domain.recommendation.TasteProfile
import com.nemanja.watchlog.domain.recommendation.TasteProfileBuilder
import com.nemanja.watchlog.domain.repository.TvFavoriteRepository
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.domain.repository.TvWatchlistRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

private const val CACHE_TTL_MS = 30 * 60 * 1000L
private const val MAX_RESULTS = 30

/**
 * Recommendations for shows, by the same taste model and scorer as movies: the shows the user watches, rates,
 * favorites and saves are dressed as movies for [TasteProfileBuilder] (the ids of shows and movies are never
 * mixed, this profile only ever sees shows), and the candidate pool comes from TMDB's show endpoints. There are
 * no director/actor signals: a show's people are not stored.
 */
@Singleton
class GetShowRecommendationsUseCase @Inject constructor(
    private val progressRepository: TvProgressRepository,
    private val favoriteRepository: TvFavoriteRepository,
    private val watchlistRepository: TvWatchlistRepository,
    private val tvRepository: TvRepository
) {
    private class Cached(val profile: TasteProfile, val items: List<Recommendation>, val computedAt: Long)

    private class CandidatePool(val candidates: List<Candidate>, val genreNames: Map<Int, String>)

    private val mutex = Mutex()
    private var cached: Cached? = null

    suspend operator fun invoke(forceRefresh: Boolean = false): Result<RecommendationsResult> = mutex.withLock {
        val profile = TasteProfileBuilder.build(
            watched = progressRepository.observeLibrary().first().map { item ->
                WatchedEntry(
                    id = item.show.id.toLong(),
                    movie = item.show.asMovie(),
                    watchedAt = item.lastWatchedAt,
                    notes = null,
                    rating = item.note?.rating,
                    review = item.note?.review
                )
            },
            favorites = favoriteRepository.observeFavorites().first().map { FavoriteItem(it.show.asMovie(), it.addedAt) },
            watchlist = watchlistRepository.observeWatchlist().first().map { WatchlistItem(it.show.asMovie(), it.addedAt) }
        )
        if (!profile.isMeaningful) return@withLock Result.success(RecommendationsResult.NotEnoughData)

        cached?.let { hit ->
            val fresh = System.currentTimeMillis() - hit.computedAt < CACHE_TTL_MS
            if (!forceRefresh && fresh && hit.profile == profile) {
                return@withLock Result.success(RecommendationsResult.Ready(hit.items))
            }
        }

        fetchCandidates(profile).fold(
            onSuccess = { pool ->
                val items = RecommendationScorer.score(pool.candidates, profile, pool.genreNames).take(MAX_RESULTS)
                cached = Cached(profile, items, System.currentTimeMillis())
                Result.success(RecommendationsResult.Ready(items))
            },
            onFailure = { error ->
                // Offline or TMDB down: last known list beats an error, minus anything the user has since saved.
                cached?.let { stale ->
                    Result.success(RecommendationsResult.Ready(stale.items.filter { it.movie.id !in profile.excludedMovieIds }))
                } ?: Result.failure(error)
            }
        )
    }

    private suspend fun fetchCandidates(profile: TasteProfile): Result<CandidatePool> = coroutineScope {
        val topGenres = profile.topGenreIds(3)
        val topLanguage = profile.topLanguage()

        val genresCall = async { tvRepository.getGenres() }

        val discoveryQueries = buildList<Pair<DiscoverFilters, CandidateSource>> {
            if (topGenres.size >= 2) {
                add(DiscoverFilters(genreIds = topGenres.take(2).toSet(), minRating = 6) to CandidateSource.GenreDiscovery)
            }
            if (topGenres.isNotEmpty()) {
                add(DiscoverFilters(genreIds = setOf(topGenres.first()), sort = DiscoverSort.RATING) to CandidateSource.GenreDiscovery)
            }
            if (topLanguage != null && topLanguage != "en") {
                add(DiscoverFilters(originalLanguage = topLanguage, minRating = 6) to CandidateSource.LanguageDiscovery)
            }
        }

        val discoveryCalls = discoveryQueries.map { (filters, source) ->
            async { tvRepository.discoverShows(filters).map { it.items to source as CandidateSource? } }
        }
        val similarCalls = profile.seeds.map { seed ->
            async { tvRepository.getShowDetails(seed.movieId).map { it.similarShows to CandidateSource.SimilarTo(seed) as CandidateSource? } }
        }
        // Broad baseline so the pool is never empty for a user with few genre/seed signals.
        val popularCall = async { tvRepository.getPopularShows().map { it.items to null as CandidateSource? } }

        val results = (discoveryCalls + similarCalls + listOf(popularCall)).map { it.await() }
        val successes = results.mapNotNull { it.getOrNull() }
        if (successes.isEmpty()) {
            return@coroutineScope Result.failure(
                results.firstNotNullOfOrNull { it.exceptionOrNull() } ?: IllegalStateException("No recommendation candidates")
            )
        }

        val genreNames = genresCall.await().getOrDefault(emptyList()).associate { it.id to it.name }
        Result.success(CandidatePool(mergeCandidates(successes), genreNames))
    }

    private fun mergeCandidates(batches: List<Pair<List<TvShow>, CandidateSource?>>): List<Candidate> {
        val byId = LinkedHashMap<Int, Candidate>()
        batches.forEach { (shows, source) ->
            shows.filter { it.posterPath != null }.forEach { show ->
                val existing = byId[show.id]
                byId[show.id] = Candidate(
                    movie = existing?.movie ?: show.asMovie(),
                    sources = existing?.sources.orEmpty() + listOfNotNull(source)
                )
            }
        }
        return byId.values.toList()
    }
}
