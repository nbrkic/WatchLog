package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.PersonDetails

/** TMDB's people: who an actor is and everything they acted in. Never persisted locally. */
interface PersonRepository {
    suspend fun getPersonDetails(personId: Int): Result<PersonDetails>
}
