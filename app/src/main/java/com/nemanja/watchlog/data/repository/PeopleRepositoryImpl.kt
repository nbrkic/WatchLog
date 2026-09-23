package com.nemanja.watchlog.data.repository

import androidx.room.withTransaction
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.PeopleDao
import com.nemanja.watchlog.data.local.entity.MoviePersonEntity
import com.nemanja.watchlog.domain.model.CastMember
import com.nemanja.watchlog.domain.model.MoviePerson
import com.nemanja.watchlog.domain.model.Person
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.repository.PeopleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Cast lists run to dozens of names; only the leads say anything about taste. */
private const val MAX_ACTORS_PER_MOVIE = 5

class PeopleRepositoryImpl @Inject constructor(
    private val database: WatchLogDatabase,
    private val peopleDao: PeopleDao
) : PeopleRepository {

    override fun observeAll(): Flow<Map<Int, List<MoviePerson>>> =
        peopleDao.observeAll().map { rows -> rows.toCreditsByMovie() }

    override suspend fun getAll(): Map<Int, List<MoviePerson>> = peopleDao.getAll().toCreditsByMovie()

    override suspend fun saveCredits(movieId: Int, directors: List<Person>, cast: List<CastMember>) {
        database.withTransaction {
            if (peopleDao.movieRowCount(movieId) == 0) return@withTransaction

            val rows = directors.distinctBy { it.id }.mapIndexed { index, person ->
                MoviePersonEntity(movieId, person.id, person.name, PersonRole.DIRECTOR.name, index)
            } + cast.distinctBy { it.id }.take(MAX_ACTORS_PER_MOVIE).mapIndexed { index, member ->
                MoviePersonEntity(movieId, member.id, member.name, PersonRole.ACTOR.name, index)
            }
            peopleDao.deleteForMovie(movieId)
            peopleDao.insertAll(rows)
        }
    }

    override suspend fun movieIdsMissingCredits(): List<Int> = peopleDao.movieIdsWithoutPeople()
}

private fun List<MoviePersonEntity>.toCreditsByMovie(): Map<Int, List<MoviePerson>> =
    mapNotNull { row ->
        val role = PersonRole.entries.firstOrNull { it.name == row.role } ?: return@mapNotNull null
        MoviePerson(row.movieId, Person(row.personId, row.name), role, row.billingOrder)
    }.groupBy { it.movieId }
