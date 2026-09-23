package com.nemanja.watchlog.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.category.MovieCategoryScreen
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

private const val TAB_FADE_MS = 180
private const val SLIDE_MS = 280

private fun NavDestination?.isTab(): Boolean =
    this?.hierarchy?.any { destination -> bottomTabs.any { destination.hasRoute(it.route::class) } } == true

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.isTab() && targetState.destination.isTab()

@Composable
fun WatchLogNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val connectivity: ConnectivityViewModel = hiltViewModel()
    val isOnline by connectivity.isOnline.collectAsState()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val onTab = bottomTabs.any { tab ->
                currentDestination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
            }
            if (onTab) {
                Column {
                    if (!isOnline) OfflineBanner()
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
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(padding),
            // Switching tabs just cross-fades; opening or leaving a screen also slides a little, so it is
            // clear which direction you are moving in.
            enterTransition = {
                if (isTabSwitch()) fadeIn(tween(TAB_FADE_MS))
                else slideIntoContainer(SlideDirection.Start, tween(SLIDE_MS), initialOffset = { it / 6 }) + fadeIn(tween(SLIDE_MS))
            },
            exitTransition = { fadeOut(tween(if (isTabSwitch()) TAB_FADE_MS else 200)) },
            popEnterTransition = { fadeIn(tween(SLIDE_MS)) },
            popExitTransition = {
                slideOutOfContainer(SlideDirection.End, tween(SLIDE_MS), targetOffset = { it / 6 }) + fadeOut(tween(200))
            }
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onOpenRecommendations = { navController.navigate(RecommendationsRoute) },
                    onOpenCategory = { category -> navController.navigate(CategoryRoute(category.name)) }
                )
            }
            composable<DiscoverRoute> {
                DiscoverScreen(
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onOpenCategory = { category -> navController.navigate(CategoryRoute(category.name)) }
                )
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
                ProfileScreen(onOpenSettings = { navController.navigate(SettingsRoute) })
            }
            composable<CategoryRoute> {
                MovieCategoryScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) }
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

/** Shown above the bottom bar while there is no connection; personal data keeps working, only TMDB does not. */
@Composable
private fun OfflineBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.offline_banner),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
