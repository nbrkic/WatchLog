package com.nemanja.watchlog.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nemanja.watchlog.ui.details.MovieDetailsScreen
import com.nemanja.watchlog.ui.search.SearchScreen

@Composable
fun WatchLogNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = SearchRoute) {
        composable<SearchRoute> {
            SearchScreen(
                onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) }
            )
        }
        composable<MovieDetailsRoute> {
            MovieDetailsScreen(
                onBack = { navController.popBackStack() },
                onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) }
            )
        }
    }
}
