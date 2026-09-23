package com.nemanja.watchlog.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nemanja.watchlog.ui.details.MovieDetailsScreen
import com.nemanja.watchlog.ui.favorites.FavoritesScreen
import com.nemanja.watchlog.ui.search.SearchScreen
import com.nemanja.watchlog.ui.watched.WatchedScreen
import com.nemanja.watchlog.ui.watchlist.WatchlistScreen

@Composable
fun WatchLogNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = SearchRoute) {
        composable<SearchRoute> {
            SearchScreen(
                onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                onOpenWatchlist = { navController.navigate(WatchlistRoute) },
                onOpenWatched = { navController.navigate(WatchedRoute) },
                onOpenFavorites = { navController.navigate(FavoritesRoute) }
            )
        }
        composable<WatchlistRoute> {
            WatchlistScreen(
                onBack = { navController.popBackStack() },
                onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) }
            )
        }
        composable<WatchedRoute> {
            WatchedScreen(
                onBack = { navController.popBackStack() },
                onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) }
            )
        }
        composable<FavoritesRoute> {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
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
