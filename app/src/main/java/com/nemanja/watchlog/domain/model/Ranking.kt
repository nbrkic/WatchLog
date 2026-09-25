package com.nemanja.watchlog.domain.model

/** What a ranking entry is: movies and shows have separate TMDB ids, so the id alone does not say which. */
enum class RankedType { MOVIE, SHOW }

/** What a ranking may hold: anything, only movies, or only shows ("my top 10 movies of all time"). */
enum class RankingKind {
    MIXED, MOVIES, SHOWS;

    fun accepts(type: RankedType): Boolean = when (this) {
        MIXED -> true
        MOVIES -> type == RankedType.MOVIE
        SHOWS -> type == RankedType.SHOW
    }
}

const val MIN_RANKING_SIZE = 1
const val MAX_RANKING_SIZE = 250
const val DEFAULT_RANKING_SIZE = 10
val RANKING_SIZE_PRESETS = listOf(5, 10, 20, 50, 100)
const val MAX_RANKING_NAME_LENGTH = 80
const val MAX_RANKING_DESCRIPTION_LENGTH = 500

/**
 * A title as a ranking keeps it: everything needed to draw the row (title, poster, year), copied in, so a
 * ranking never depends on what else the app has cached and survives a restore of an older backup.
 */
data class RankableItem(
    val type: RankedType,
    val id: Int,
    val title: String,
    val posterPath: String?,
    /** Release or first-air year, when known. */
    val year: String?
)

private fun String?.yearOrNull(): String? = this?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }

fun Movie.toRankable() = RankableItem(RankedType.MOVIE, id, title, posterPath, releaseDate.yearOrNull())

fun TvShow.toRankable() = RankableItem(RankedType.SHOW, id, name, posterPath, firstAirDate.yearOrNull())

/** One place in a ranking. [position] is 0-based: 0 is the number one. */
data class RankingEntry(val id: Long, val item: RankableItem, val position: Int)

/** A ranking as the list of rankings shows it. */
data class Ranking(
    val id: Long,
    val name: String,
    val description: String?,
    /** How many places it has: a "top 10" has 10, whether or not all are filled. */
    val size: Int,
    val kind: RankingKind,
    val createdAt: Long,
    val entryCount: Int,
    /** The poster of the number one, for the list. */
    val coverPath: String?
) {
    val isFull: Boolean get() = entryCount >= size
}

data class RankingDetail(val ranking: Ranking, val entries: List<RankingEntry>)

/** Why a title cannot be added to a ranking right now. */
enum class AddBlock { FULL, DUPLICATE, WRONG_KIND }

fun addBlocker(kind: RankingKind, size: Int, entries: List<RankingEntry>, item: RankableItem): AddBlock? = when {
    !kind.accepts(item.type) -> AddBlock.WRONG_KIND
    entries.any { it.item.type == item.type && it.item.id == item.id } -> AddBlock.DUPLICATE
    entries.size >= size -> AddBlock.FULL
    else -> null
}

/**
 * The kinds a ranking may be switched to: every kind that still accepts everything already in it. An empty
 * ranking can become anything; one holding movies and shows can only stay mixed.
 */
fun allowedKinds(entries: List<RankingEntry>): List<RankingKind> =
    RankingKind.entries.filter { kind -> entries.all { kind.accepts(it.item.type) } }

/** A requested size, kept between the smallest ranking and the largest, and never below what is already in it. */
fun coerceRankingSize(requested: Int, entryCount: Int): Int =
    requested.coerceIn(maxOf(MIN_RANKING_SIZE, entryCount), MAX_RANKING_SIZE)

/** The list with the element at [from] moved to [to] (indexes as in the result); a move outside the list changes nothing. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from !in indices || to !in indices || from == to) return this
    val result = toMutableList()
    result.add(to, result.removeAt(from))
    return result
}

/**
 * The order to store after the user dragged things around: [ordered] first (ignoring ids that are not there),
 * then anything the user's list did not mention, in its old order, so an entry can never get lost.
 */
fun reconcileOrder(existing: List<Long>, ordered: List<Long>): List<Long> {
    val known = existing.toSet()
    val head = ordered.filter { it in known }.distinct()
    return head + existing.filter { it !in head }
}

/** Which catalog a search for this ranking looks in: the only one it accepts, or the one the user picked when it takes both. */
fun RankingKind.searchType(preferred: RankedType): RankedType = when (this) {
    RankingKind.MOVIES -> RankedType.MOVIE
    RankingKind.SHOWS -> RankedType.SHOW
    RankingKind.MIXED -> preferred
}

/**
 * What to offer when the user has not typed anything yet: their favorites first, then what they rated highest
 * ([rated] pairs a title with its personal rating). Only titles the ranking [kind] takes and that are not in it yet.
 */
fun rankingSuggestions(
    kind: RankingKind,
    entries: List<RankingEntry>,
    favorites: List<RankableItem>,
    rated: List<Pair<RankableItem, Double>>,
    limit: Int = 30
): List<RankableItem> {
    val taken = entries.mapTo(HashSet()) { it.item.type to it.item.id }
    val bestRated = rated.sortedByDescending { it.second }.map { it.first }
    return (favorites + bestRated)
        .filter { kind.accepts(it.type) }
        .distinctBy { it.type to it.id }
        .filter { (it.type to it.id) !in taken }
        .take(limit)
}
