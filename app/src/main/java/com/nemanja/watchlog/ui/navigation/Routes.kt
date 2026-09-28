package com.nemanja.watchlog.ui.navigation

import kotlinx.serialization.Serializable

// Bottom navigation tabs
@Serializable
object HomeRoute

@Serializable
object DiscoverRoute

@Serializable
object WatchlistRoute

@Serializable
object LibraryRoute

@Serializable
object ProfileRoute

// Pushed on top of a tab
/** [kind] is a MediaKind name: which side of the switch the screen opens on. */
@Serializable
data class RecommendationsRoute(val kind: String = "MOVIES")

@Serializable
object SettingsRoute

@Serializable
data class CollectionDetailRoute(val collectionId: Long)

@Serializable
data class MovieDetailsRoute(val movieId: Int)

/** A person's page: who they are and what they acted in, or (for a director) directed. [role] is a PersonRole name. */
@Serializable
data class PersonRoute(val personId: Int, val role: String = "ACTOR")

/** The user's rankings. [createNew] opens the "new ranking" sheet straight away. */
@Serializable
data class RankingsRoute(val createNew: Boolean = false)

@Serializable
data class RankingRoute(val rankingId: Long)

/** [category] is a [MovieCategory] name; typed routes can't carry an enum directly. */
@Serializable
data class CategoryRoute(val category: String)

@Serializable
object StreakRoute

/** [date] is an ISO local date (2026-09-24); typed routes can't carry a LocalDate directly. */
@Serializable
data class DayWatchesRoute(val date: String)

/** The list of monthly recaps. */
@Serializable
object RecapsRoute

/** [month] is an ISO year-month (2026-09); typed routes can't carry a YearMonth directly. */
@Serializable
data class RecapRoute(val month: String)

@Serializable
data class TvDetailsRoute(val showId: Int)

/** [category] is a [TvCategory] name; typed routes can't carry an enum directly. */
@Serializable
data class TvCategoryRoute(val category: String)
