package com.nemanja.watchlog.domain.recommendation

import com.nemanja.watchlog.domain.model.MoviePerson
import com.nemanja.watchlog.domain.model.Person
import com.nemanja.watchlog.domain.model.PersonRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonAffinityTest {

    private val nolan = Person(100, "Nolan")
    private val scott = Person(200, "Scott")
    private val bale = Person(300, "Bale")
    private val hardy = Person(400, "Hardy")

    private fun director(movieId: Int, person: Person) = MoviePerson(movieId, person, PersonRole.DIRECTOR, 0)
    private fun actor(movieId: Int, person: Person, order: Int = 0) = MoviePerson(movieId, person, PersonRole.ACTOR, order)
    private fun byMovie(vararg credits: MoviePerson) = credits.groupBy { it.movieId }

    private fun profile(
        watched: List<com.nemanja.watchlog.domain.model.WatchedEntry>,
        people: Map<Int, List<MoviePerson>>
    ) = TasteProfileBuilder.build(watched, favorites = emptyList(), watchlist = emptyList(), people = people)

    // --- building the profile ---

    @Test
    fun `a director's affinity adds up over the movies of theirs the user rated`() {
        val profile = profile(
            watched = listOf(
                watched(movie(1, genres = listOf(10)), rating = 10), // +1.0
                watched(movie(2, genres = listOf(10)), rating = 8)   // +0.555...
            ),
            people = byMovie(director(1, nolan), director(2, nolan))
        )
        assertEquals(1.0 + (8 - 5.5) / 4.5, profile.directorScores.getValue(nolan.id), 1e-9)
        assertEquals("Nolan", profile.personNames[nolan.id])
    }

    @Test
    fun `without cached credits the profile has no people and behaves as before`() {
        val profile = profile(watched = listOf(watched(movie(1), rating = 9)), people = emptyMap())
        assertTrue(profile.directorScores.isEmpty())
        assertTrue(profile.actorScores.isEmpty())
        assertTrue(profile.topDirectors(5).isEmpty())
    }

    @Test
    fun `a director of movies the user disliked is not a favorite`() {
        val profile = profile(
            watched = listOf(watched(movie(1), rating = 2), watched(movie(2), rating = 9)),
            people = byMovie(director(1, scott), director(2, nolan))
        )
        assertTrue(profile.directorScores.getValue(scott.id) < 0)
        assertEquals(listOf(nolan), profile.topDirectors(5))
    }

    @Test
    fun `one loved movie is enough for a director but not for its actors`() {
        val profile = profile(
            watched = listOf(watched(movie(1), rating = 10)),
            people = byMovie(director(1, nolan), actor(1, bale), actor(1, hardy, order = 1))
        )
        assertEquals(listOf(nolan), profile.topDirectors(5))
        assertTrue(profile.topActors(5).isEmpty())
    }

    @Test
    fun `an actor who recurs across liked movies qualifies`() {
        val profile = profile(
            watched = listOf(watched(movie(1), rating = 10), watched(movie(2), rating = 9), watched(movie(3), rating = 9)),
            people = byMovie(actor(1, bale), actor(2, bale), actor(3, hardy))
        )
        assertEquals(listOf(bale), profile.topActors(5))
    }

    @Test
    fun `strongest first and capped by the limit`() {
        val profile = profile(
            watched = listOf(watched(movie(1), rating = 10), watched(movie(2), rating = 8), watched(movie(3), rating = 9)),
            people = byMovie(director(1, nolan), director(2, scott), director(3, Person(300, "Villeneuve")))
        )
        assertEquals(listOf(nolan, Person(300, "Villeneuve")), profile.topDirectors(2))
    }

    // --- scoring ---

    private val scoringProfile = profile(
        watched = listOf(
            watched(movie(1, genres = listOf(10)), rating = 10),
            watched(movie(2, genres = listOf(10)), rating = 9),
            watched(movie(3, genres = listOf(10)), rating = 9)
        ),
        people = byMovie(director(1, nolan), actor(1, bale), actor(2, bale), actor(3, bale))
    )

    private fun rank(vararg candidates: Candidate) =
        RecommendationScorer.score(candidates.toList(), scoringProfile, mapOf(10 to "Triler"))

    @Test
    fun `a candidate found through a liked director outranks an otherwise identical one`() {
        val viaDirector = candidate(movie(50, genres = listOf(10)), CandidateSource.DirectorDiscovery(nolan))
        val plain = candidate(movie(51, genres = listOf(10)))
        val result = rank(plain, viaDirector)

        assertEquals(listOf(50, 51), result.map { it.movie.id })
        assertTrue(result[0].reasons.contains(RecommendationReason.FromFilmmaker("Nolan")))
        assertTrue(result[1].reasons.none { it is RecommendationReason.FromFilmmaker })
    }

    @Test
    fun `a candidate found through a liked actor outranks an otherwise identical one and says so`() {
        val viaActor = candidate(movie(50, genres = listOf(10)), CandidateSource.ActorDiscovery(bale))
        val plain = candidate(movie(51, genres = listOf(10)))
        val result = rank(plain, viaActor)

        assertEquals(listOf(50, 51), result.map { it.movie.id })
        assertTrue(result[0].reasons.contains(RecommendationReason.StarsActor("Bale")))
    }

    @Test
    fun `a person the user has no history with adds nothing`() {
        val stranger = Person(999, "Nobody")
        val viaStranger = candidate(movie(50, genres = listOf(10)), CandidateSource.DirectorDiscovery(stranger))
        val plain = candidate(movie(51, genres = listOf(10)))
        val result = rank(viaStranger, plain)

        assertEquals(result[0].score, result[1].score, 1e-12)
        assertFalse(result.any { r -> r.reasons.any { it is RecommendationReason.FromFilmmaker } })
    }

    @Test
    fun `a disliked filmmaker never boosts a candidate`() {
        val profile = profile(
            watched = listOf(watched(movie(1, genres = listOf(10)), rating = 1), watched(movie(2, genres = listOf(10)), rating = 8)),
            people = byMovie(director(1, scott))
        )
        val viaScott = candidate(movie(50, genres = listOf(10)), CandidateSource.DirectorDiscovery(scott))
        val plain = candidate(movie(51, genres = listOf(10)))
        val result = RecommendationScorer.score(listOf(viaScott, plain), profile, emptyMap())

        assertEquals(result[0].score, result[1].score, 1e-12)
    }
}
