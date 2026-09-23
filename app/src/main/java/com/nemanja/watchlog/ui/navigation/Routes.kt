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
@Serializable
object WatchedRoute

@Serializable
object FavoritesRoute

@Serializable
object CollectionsRoute

@Serializable
object RecommendationsRoute

@Serializable
object SettingsRoute

@Serializable
data class CollectionDetailRoute(val collectionId: Long)

@Serializable
data class MovieDetailsRoute(val movieId: Int)

/** [category] is a [MovieCategory] name; typed routes can't carry an enum directly. */
@Serializable
data class CategoryRoute(val category: String)
