package com.nemanja.watchlog.domain.model

data class Person(val id: Int, val name: String)

enum class PersonRole { DIRECTOR, ACTOR }

/** One credit of a movie the user has kept: who, in which role, and where they were billed. */
data class MoviePerson(
    val movieId: Int,
    val person: Person,
    val role: PersonRole,
    /** 0 = first-billed / first-listed. */
    val billingOrder: Int
)

data class PersonCount(val person: Person, val movieCount: Int)

/**
 * The people who show up most across [movieIds] in the given [role], counting each movie once
 * (a rewatched movie does not make its director twice as "watched"). Ties are broken by name so the
 * order never flickers between recompositions.
 */
fun topPeople(
    movieIds: Set<Int>,
    people: Map<Int, List<MoviePerson>>,
    role: PersonRole,
    limit: Int,
    minMovies: Int = 1
): List<PersonCount> {
    val moviesByPerson = HashMap<Int, MutableSet<Int>>()
    val names = HashMap<Int, String>()
    movieIds.forEach { movieId ->
        people[movieId].orEmpty().filter { it.role == role }.forEach { credit ->
            moviesByPerson.getOrPut(credit.person.id) { HashSet() }.add(movieId)
            names[credit.person.id] = credit.person.name
        }
    }
    return moviesByPerson
        .map { (personId, movies) -> PersonCount(Person(personId, names.getValue(personId)), movies.size) }
        .filter { it.movieCount >= minMovies }
        .sortedWith(compareByDescending<PersonCount> { it.movieCount }.thenBy { it.person.name }.thenBy { it.person.id })
        .take(limit)
}
