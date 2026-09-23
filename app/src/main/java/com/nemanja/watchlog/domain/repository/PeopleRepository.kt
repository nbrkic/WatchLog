package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.CastMember
import com.nemanja.watchlog.domain.model.MoviePerson
import com.nemanja.watchlog.domain.model.Person
import kotlinx.coroutines.flow.Flow

/** Directors and top-billed actors of the movies the user has kept, keyed by movie id. */
interface PeopleRepository {
    fun observeAll(): Flow<Map<Int, List<MoviePerson>>>
    suspend fun getAll(): Map<Int, List<MoviePerson>>

    /**
     * Replaces the stored credits of a movie. Does nothing for a movie that isn't stored locally
     * (i.e. one the user hasn't kept), so browsing never fills the database.
     */
    suspend fun saveCredits(movieId: Int, directors: List<Person>, cast: List<CastMember>)

    /** Kept movies that have no credits stored yet (existing data from before this was tracked, imports, ...). */
    suspend fun movieIdsMissingCredits(): List<Int>
}
