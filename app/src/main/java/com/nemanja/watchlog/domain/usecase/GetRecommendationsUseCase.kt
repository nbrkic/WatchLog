package com.nemanja.watchlog.domain.usecase

import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.DiscoverSort
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.recommendation.Candidate
import com.nemanja.watchlog.domain.recommendation.CandidateSource
import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.domain.recommendation.RecommendationScorer
import com.nemanja.watchlog.domain.recommendation.RecommendationsResult
import com.nemanja.watchlog.domain.recommendation.TasteProfile
import com.nemanja.watchlog.domain.recommendation.TasteProfileBuilder
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.PeopleRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.domain.repository.WatchlistRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

private const val CACHE_TTL_MS = 30 * 60 * 1000L
private const val MAX_RESULTS = 30
private const val TOP_PEOPLE_QUERIES = 2

/**
 * Taste profile and scoring are purely local; only the candidate pool needs the network. The last
 * result is kept in memory and reused while the user's data is unchanged (and as an offline
 * fallback), so Home and the full Recommendations screen don't each pay for the same network calls.
 */
@Singleton
class GetRecommendationsUseCase @Inject constructor(
    private val watchedRepository: WatchedRepository,
    private val favoriteRepository: FavoriteRepository,
    private val watchlistRepository: WatchlistRepository,
    private val peopleRepository: PeopleRepository,
    private val movieRepository: MovieRepository
) {
    private class Cached(val profile: TasteProfile, val items: List<Recommendation>, val computedAt: Long)

    private class CandidatePool(val candidates: List<Candidate>, val genreNames: Map<Int, String>)

    private val mutex = Mutex()
    private var cached: Cached? = null

    suspend operator fun invoke(forceRefresh: Boolean = false): Result<RecommendationsResult> = mutex.withLock {
        val profile = TasteProfileBuilder.build(
            watched = watchedRepository.observeHistory().first(),
            favorites = favoriteRepository.observeFavorites().first(),
            watchlist = watchlistRepository.observeWatchlist().first(),
            people = peopleRepository.getAll()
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
                    val stillNew = stale.items.filter { it.movie.id !in profile.excludedMovieIds }
                    Result.success(RecommendationsResult.Ready(stillNew))
                } ?: Result.failure(error)
            }
        )
    }

    private suspend fun fetchCandidates(profile: TasteProfile): Result<CandidatePool> = coroutineScope {
        val topGenres = profile.topGenreIds(3)
        val topLanguage = profile.topLanguage()

        val genresCall = async { movieRepository.getGenres() }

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
            async { movieRepository.discoverMovies(filters).map { it.items to source as CandidateSource? } }
        }
        val similarCalls = profile.seeds.map { seed ->
            async { movieRepository.getMovieDetails(seed.movieId).map { it.similarMovies to CandidateSource.SimilarTo(seed) as CandidateSource? } }
        }
        // Best-rated films of the people the user keeps coming back to (kept small: at most 2 + 2 requests).
        val personCalls = profile.topDirectors(TOP_PEOPLE_QUERIES).map { person ->
            async {
                movieRepository.discoverByPerson(person.id, PersonRole.DIRECTOR)
                    .map { it.items to CandidateSource.DirectorDiscovery(person) as CandidateSource? }
            }
        } + profile.topActors(TOP_PEOPLE_QUERIES).map { person ->
            async {
                movieRepository.discoverByPerson(person.id, PersonRole.ACTOR)
                    .map { it.items to CandidateSource.ActorDiscovery(person) as CandidateSource? }
            }
        }
        // Broad baseline so the pool is never empty for a user with few genre/seed signals.
        val popularCall = async { movieRepository.getPopularMovies().map { it.items to null as CandidateSource? } }

        val results = (discoveryCalls + similarCalls + personCalls + listOf(popularCall)).map { it.await() }
        val successes = results.mapNotNull { it.getOrNull() }
        if (successes.isEmpty()) {
            return@coroutineScope Result.failure(
                results.firstNotNullOfOrNull { it.exceptionOrNull() } ?: IllegalStateException("No recommendation candidates")
            )
        }

        val genreNames = genresCall.await().getOrDefault(emptyList()).associate { it.id to it.name }
        Result.success(CandidatePool(mergeCandidates(successes), genreNames))
    }

    private fun mergeCandidates(batches: List<Pair<List<Movie>, CandidateSource?>>): List<Candidate> {
        val byId = LinkedHashMap<Int, Candidate>()
        batches.forEach { (movies, source) ->
            movies.filter { it.posterPath != null }.forEach { movie ->
                val existing = byId[movie.id]
                byId[movie.id] = Candidate(
                    movie = existing?.movie ?: movie,
                    sources = existing?.sources.orEmpty() + listOfNotNull(source)
                )
            }
        }
        return byId.values.toList()
    }
}
