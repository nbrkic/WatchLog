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
data class MovieDetailsRoute(val movieId: Int)
