package com.nemanja.watchlog.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.collections.CollectionDetailScreen
import com.nemanja.watchlog.ui.collections.CollectionsScreen
import com.nemanja.watchlog.ui.details.MovieDetailsScreen
import com.nemanja.watchlog.ui.discover.DiscoverScreen
import com.nemanja.watchlog.ui.favorites.FavoritesScreen
import com.nemanja.watchlog.ui.home.HomeScreen
import com.nemanja.watchlog.ui.library.LibraryScreen
import com.nemanja.watchlog.ui.profile.ProfileScreen
import com.nemanja.watchlog.ui.recommendations.RecommendationsScreen
import com.nemanja.watchlog.ui.settings.SettingsScreen
import com.nemanja.watchlog.ui.statistics.StatisticsScreen
import com.nemanja.watchlog.ui.watched.WatchedScreen
import com.nemanja.watchlog.ui.watchlist.WatchlistScreen

private data class BottomTab(val route: Any, @StringRes val labelRes: Int, val icon: ImageVector)

private val bottomTabs = listOf(
    BottomTab(HomeRoute, R.string.nav_home, Icons.Filled.Home),
    BottomTab(DiscoverRoute, R.string.nav_discover, Icons.Filled.Search),
    BottomTab(WatchlistRoute, R.string.watchlist_title, Icons.Filled.Bookmark),
    BottomTab(LibraryRoute, R.string.library_title, Icons.Filled.VideoLibrary),
    BottomTab(ProfileRoute, R.string.profile_title, Icons.Filled.Person)
)

@Composable
fun WatchLogNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val onTab = bottomTabs.any { tab ->
                currentDestination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
            }
            if (onTab) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(padding)
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onOpenRecommendations = { navController.navigate(RecommendationsRoute) }
                )
            }
            composable<DiscoverRoute> {
                DiscoverScreen(onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) })
            }
            composable<WatchlistRoute> {
                WatchlistScreen(onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) })
            }
            composable<LibraryRoute> {
                LibraryScreen(
                    onOpenWatched = { navController.navigate(WatchedRoute) },
                    onOpenFavorites = { navController.navigate(FavoritesRoute) },
                    onOpenCollections = { navController.navigate(CollectionsRoute) }
                )
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    onOpenStatistics = { navController.navigate(StatisticsRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) }
                )
            }
            composable<RecommendationsRoute> {
                RecommendationsScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) }
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
            composable<StatisticsRoute> {
                StatisticsScreen(onBack = { navController.popBackStack() })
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
            composable<CollectionsRoute> {
                CollectionsScreen(
                    onBack = { navController.popBackStack() },
                    onCollectionClick = { collectionId -> navController.navigate(CollectionDetailRoute(collectionId)) }
                )
            }
            composable<CollectionDetailRoute> {
                CollectionDetailScreen(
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
}
