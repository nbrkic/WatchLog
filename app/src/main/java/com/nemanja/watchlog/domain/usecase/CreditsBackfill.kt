package com.nemanja.watchlog.domain.usecase

import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.PeopleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/** A few requests per run keeps the first launch after an update light; the rest follows on the next run. */
private const val MAX_MOVIES_PER_RUN = 40

/**
 * Fills in directors / actors for kept movies that don't have them yet — everything the user saved
 * before credits were tracked, or restored from a backup. Runs quietly in the background, stops at the
 * first network failure (it simply tries again next time) and never runs twice at once.
 */
@Singleton
class CreditsBackfill @Inject constructor(
    private val peopleRepository: PeopleRepository,
    private val movieRepository: MovieRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = AtomicBoolean(false)

    fun start() {
        if (!running.compareAndSet(false, true)) return
        scope.launch {
            try {
                for (movieId in peopleRepository.movieIdsMissingCredits().take(MAX_MOVIES_PER_RUN)) {
                    val details = movieRepository.getMovieDetails(movieId).getOrElse { return@launch }
                    peopleRepository.saveCredits(movieId, details.directors, details.cast)
                }
            } finally {
                running.set(false)
            }
        }
    }
}
