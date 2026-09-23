package com.nemanja.watchlog.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object SearchRoute

@Serializable
data class MovieDetailsRoute(val movieId: Int)
