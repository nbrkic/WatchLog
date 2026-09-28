package com.nemanja.watchlog.data.repository

import com.nemanja.watchlog.data.remote.TmdbApiService
import com.nemanja.watchlog.data.remote.apiCall
import com.nemanja.watchlog.data.remote.toDomain
import com.nemanja.watchlog.domain.model.PersonDetails
import com.nemanja.watchlog.domain.repository.PersonRepository
import javax.inject.Inject

class PersonRepositoryImpl @Inject constructor(
    private val api: TmdbApiService
) : PersonRepository {

    override suspend fun getPersonDetails(personId: Int): Result<PersonDetails> =
        apiCall { api.getPerson(personId).toDomain() }
}
