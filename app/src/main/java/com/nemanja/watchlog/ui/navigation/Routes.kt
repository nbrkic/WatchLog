package com.nemanja.watchlog.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object SearchRoute

@Serializable
object WatchlistRoute

@Serializable
object WatchedRoute

@Serializable
object FavoritesRoute

@Serializable
object CollectionsRoute

@Serializable
data class CollectionDetailRoute(val collectionId: Long)

@Serializable
data class MovieDetailsRoute(val movieId: Int)
