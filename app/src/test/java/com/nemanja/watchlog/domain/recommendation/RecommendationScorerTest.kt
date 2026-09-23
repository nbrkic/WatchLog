package com.nemanja.watchlog.domain.recommendation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationScorerTest {

    private val genreNames = mapOf(10 to "Triler", 20 to "Komedija", 30 to "Drama")

    /** User loves genre 10 (thriller), hates genre 20 (comedy), enjoyed watching four movies. */
    private val profile: TasteProfile = TasteProfileBuilder.build(
        watched = listOf(
            watched(movie(1, genres = listOf(10), tmdbRating = 8.0), rating = 10),
            watched(movie(2, genres = listOf(10), tmdbRating = 7.5), rating = 9),
            watched(movie(3, genres = listOf(20), tmdbRating = 6.0), rating = 2),
            watched(movie(4, genres = listOf(30), tmdbRating = 7.0), rating = 6)
        ),
        favorites = emptyList(),
        watchlist = emptyList()
    )

    private fun rank(vararg candidates: Candidate) = RecommendationScorer.score(candidates.toList(), profile, genreNames)

    @Test
    fun `movies the user already has are never recommended`() {
        val result = rank(candidate(movie(1, genres = listOf(10))), candidate(movie(99, genres = listOf(10))))
        assertEquals(listOf(99), result.map { it.movie.id })
    }

    @Test
    fun `a liked genre outranks a disliked genre when everything else is equal`() {
        val liked = candidate(movie(50, genres = listOf(10)))
        val disliked = candidate(movie(51, genres = listOf(20)))
        val result = rank(disliked, liked)
        assertEquals(listOf(50, 51), result.map { it.movie.id })
        assertTrue(result[0].score > result[1].score)
    }

    @Test
    fun `being similar to something the user loved boosts a candidate and explains why`() {
        val seed = profile.seeds.first()
        val plain = candidate(movie(60, genres = listOf(30)))
        val similar = candidate(movie(61, genres = listOf(30)), CandidateSource.SimilarTo(seed))
        val result = rank(plain, similar)

        assertEquals(61, result.first().movie.id)
        val reason = result.first().reasons.filterIsInstance<RecommendationReason.SimilarToRated>().single()
        assertEquals(seed.title, reason.title)
        assertEquals(seed.rating, reason.rating)
    }

    @Test
    fun `liked-genre reason lists genre names and reasons are capped at two`() {
        val strong = candidate(
            movie(70, genres = listOf(10), tmdbRating = 8.4, votes = 5000, popularity = 500.0),
            CandidateSource.SimilarTo(profile.seeds.first())
        )
        val recommendation = rank(strong).single()
        assertTrue(recommendation.reasons.size <= 2)
        assertTrue(recommendation.reasons.isNotEmpty())
        recommendation.reasons.filterIsInstance<RecommendationReason.LikedGenres>().forEach {
            assertEquals(listOf("Triler"), it.genreNames)
        }
    }

    @Test
    fun `a tmdb rating from very few votes is discounted against a well-established one`() {
        val fewVotes = candidate(movie(80, genres = listOf(30), tmdbRating = 9.8, votes = 3))
        val manyVotes = candidate(movie(81, genres = listOf(30), tmdbRating = 7.8, votes = 8000))
        val result = rank(fewVotes, manyVotes)
        assertEquals(81, result.first().movie.id)
    }

    @Test
    fun `language the user favors adds to the score`() {
        val languageProfile = TasteProfileBuilder.build(
            watched = listOf(
                watched(movie(1, genres = listOf(30), language = "sr"), rating = 10),
                watched(movie(2, genres = listOf(30), language = "sr"), rating = 9),
                watched(movie(3, genres = listOf(30), language = "en"), rating = 3)
            ),
            favorites = emptyList(),
            watchlist = emptyList()
        )
        val serbian = candidate(movie(90, genres = listOf(30), language = "sr"))
        val english = candidate(movie(91, genres = listOf(30), language = "en"))
        val result = RecommendationScorer.score(listOf(english, serbian), languageProfile, genreNames)

        assertEquals(90, result.first().movie.id)
        assertTrue(result.first().reasons.any { it is RecommendationReason.LikedLanguage && it.languageCode == "sr" })
    }

    @Test
    fun `ranking is deterministic and breaks ties by tmdb rating then id`() {
        val a = candidate(movie(101, genres = listOf(30), tmdbRating = 7.0))
        val b = candidate(movie(100, genres = listOf(30), tmdbRating = 7.0))
        val first = rank(a, b).map { it.movie.id }
        val second = rank(b, a).map { it.movie.id }
        assertEquals(first, second)
        assertEquals(listOf(100, 101), first)
    }

    @Test
    fun `empty candidate pool gives an empty result`() {
        assertTrue(rank().isEmpty())
    }

    @Test
    fun `candidates with no genres do not crash and get no genre reason`() {
        val result = rank(candidate(movie(120, genres = emptyList())))
        assertEquals(1, result.size)
        assertTrue(result.single().reasons.none { it is RecommendationReason.LikedGenres })
    }
}
