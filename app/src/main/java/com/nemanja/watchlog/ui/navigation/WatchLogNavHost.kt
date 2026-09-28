package com.nemanja.watchlog.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nemanja.watchlog.ui.person.PersonScreen
import com.nemanja.watchlog.ui.ranking.RankingScreen
import com.nemanja.watchlog.ui.ranking.RankingsScreen
import java.time.YearMonth
import androidx.navigation.toRoute
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.category.MovieCategoryScreen
import com.nemanja.watchlog.ui.common.DiscoverKindRequests
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.category.TvCategoryScreen
import com.nemanja.watchlog.ui.collections.CollectionDetailScreen
import com.nemanja.watchlog.ui.daywatches.DayWatchesScreen
import com.nemanja.watchlog.ui.details.MovieDetailsScreen
import com.nemanja.watchlog.ui.discover.DiscoverScreen
import com.nemanja.watchlog.ui.home.HomeScreen
import com.nemanja.watchlog.ui.library.LibraryScreen
import com.nemanja.watchlog.ui.profile.ProfileScreen
import com.nemanja.watchlog.ui.recap.RecapScreen
import com.nemanja.watchlog.ui.recap.RecapsScreen
import com.nemanja.watchlog.ui.recommendations.RecommendationsScreen
import com.nemanja.watchlog.ui.settings.SettingsScreen
import com.nemanja.watchlog.ui.streak.StreakScreen
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl
import com.nemanja.watchlog.ui.tvdetails.TvDetailsScreen
import com.nemanja.watchlog.ui.watchlist.WatchlistScreen

private data class BottomTab(
    val route: Any,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab(HomeRoute, R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    BottomTab(DiscoverRoute, R.string.nav_discover, Icons.Outlined.Search, Icons.Filled.Search),
    BottomTab(WatchlistRoute, R.string.watchlist_title, Icons.Outlined.BookmarkBorder, Icons.Filled.Bookmark),
    BottomTab(LibraryRoute, R.string.library_title, Icons.Outlined.VideoLibrary, Icons.Filled.VideoLibrary),
    BottomTab(ProfileRoute, R.string.profile_title, Icons.Outlined.PersonOutline, Icons.Filled.Person)
)

private const val TAB_FADE_MS = 180
private const val SLIDE_MS = 280

private fun NavDestination?.isTab(): Boolean =
    this?.hierarchy?.any { destination -> bottomTabs.any { destination.hasRoute(it.route::class) } } == true

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.isTab() && targetState.destination.isTab()

/** The screen underneath fades back in while the one on top slides away to the right. */
private fun popEnter(): EnterTransition = fadeIn(tween(SLIDE_MS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition =
    slideOutOfContainer(SlideDirection.End, tween(SLIDE_MS), targetOffset = { it / 6 }) + fadeOut(tween(200))

@Composable
fun WatchLogNavHost(
    /** A recap notification was tapped: open that month's recap once, then call [onRecapOpened]. */
    pendingRecapMonth: YearMonth? = null,
    onRecapOpened: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val connectivity: ConnectivityViewModel = hiltViewModel()
    val isOnline by connectivity.isOnline.collectAsState()

    // The same navigation the bottom bar does, for buttons elsewhere that lead to a tab.
    val openTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // A tapped recap notification opens that month's recap, once.
    LaunchedEffect(pendingRecapMonth) {
        pendingRecapMonth?.let { month ->
            navController.navigate(RecapRoute(month.toString()))
            onRecapOpened()
        }
    }

    // The "Explore" buttons of the empty lists: Discover, already on the side the list was about.
    val exploreDiscover: (MediaKind) -> Unit = { kind ->
        DiscoverKindRequests.pending.value = kind
        openTab(DiscoverRoute)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentDestination.isTab()) {
                WlBottomBar(
                    isOnline = isOnline,
                    isSelected = { tab -> currentDestination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true },
                    onSelect = { tab -> openTab(tab.route) }
                )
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
            popEnterTransition = { popEnter() },
            popExitTransition = { popExit() },
            // The system back button and gesture go through the "predictive back" transitions, whose default is
            // to shrink and fade the screen you are leaving. Going back must look the same however it is done.
            predictivePopEnterTransition = { _ -> popEnter() },
            predictivePopExitTransition = { _ -> popExit() }
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) },
                    onOpenRecommendations = { navController.navigate(RecommendationsRoute()) },
                    onOpenShowRecommendations = { navController.navigate(RecommendationsRoute(MediaKind.SHOWS.name)) },
                    onOpenCategory = { category -> navController.navigate(CategoryRoute(category.name)) },
                    onOpenShowCategory = { category -> navController.navigate(TvCategoryRoute(category.name)) },
                    onOpenStreak = { navController.navigate(StreakRoute) }
                )
            }
            composable<DiscoverRoute> {
                DiscoverScreen(
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) },
                    onOpenCategory = { category -> navController.navigate(CategoryRoute(category.name)) },
                    onOpenShowCategory = { category -> navController.navigate(TvCategoryRoute(category.name)) }
                )
            }
            composable<WatchlistRoute> {
                WatchlistScreen(
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) },
                    onExplore = { exploreDiscover(MediaKind.MOVIES) },
                    onExploreShows = { exploreDiscover(MediaKind.SHOWS) }
                )
            }
            composable<LibraryRoute> {
                LibraryScreen(
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) },
                    onCollectionClick = { collectionId -> navController.navigate(CollectionDetailRoute(collectionId)) },
                    onExplore = { exploreDiscover(MediaKind.MOVIES) },
                    onExploreShows = { exploreDiscover(MediaKind.SHOWS) }
                )
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenRecaps = { navController.navigate(RecapsRoute) },
                    onOpenRankings = { navController.navigate(RankingsRoute()) },
                    onCreateRanking = { navController.navigate(RankingsRoute(createNew = true)) }
                )
            }
            pushed<CategoryRoute> {
                MovieCategoryScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) }
                )
            }
            pushed<TvCategoryRoute> {
                TvCategoryScreen(
                    onBack = { navController.popBackStack() },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) }
                )
            }
            pushed<TvDetailsRoute> {
                TvDetailsScreen(
                    onBack = { navController.popBackStack() },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) },
                    onPersonClick = { personId -> navController.navigate(PersonRoute(personId)) }
                )
            }
            pushed<RecommendationsRoute> { entry ->
                RecommendationsScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) },
                    initialKind = MediaKind.valueOf(entry.toRoute<RecommendationsRoute>().kind)
                )
            }
            pushed<StreakRoute> {
                StreakScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDay = { date -> navController.navigate(DayWatchesRoute(date.toString())) }
                )
            }
            pushed<RecapsRoute> {
                RecapsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRecap = { month -> navController.navigate(RecapRoute(month.toString())) }
                )
            }
            pushed<RecapRoute> {
                RecapScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) }
                )
            }
            pushed<DayWatchesRoute> {
                DayWatchesScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) }
                )
            }
            pushed<RankingsRoute> { entry ->
                RankingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenRanking = { rankingId -> navController.navigate(RankingRoute(rankingId)) },
                    startWithForm = entry.toRoute<RankingsRoute>().createNew
                )
            }
            pushed<RankingRoute> {
                RankingScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) }
                )
            }
            pushed<SettingsRoute> {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
            pushed<CollectionDetailRoute> {
                CollectionDetailScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) }
                )
            }
            pushed<MovieDetailsRoute> {
                MovieDetailsScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onPersonClick = { personId, role -> navController.navigate(PersonRoute(personId, role.name)) }
                )
            }
            pushed<PersonRoute> {
                PersonScreen(
                    onBack = { navController.popBackStack() },
                    onMovieClick = { movieId -> navController.navigate(MovieDetailsRoute(movieId)) },
                    onShowClick = { showId -> navController.navigate(TvDetailsRoute(showId)) }
                )
            }
        }
    }
}

/**
 * A screen opened on top of a tab. It has no bottom bar, so nothing else keeps it clear of the system navigation
 * bar (the three buttons or the gesture line): it pads itself, and its own content stays above it.
 */
private inline fun <reified T : Any> NavGraphBuilder.pushed(
    noinline content: @Composable (NavBackStackEntry) -> Unit
) {
    composable<T> { entry ->
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) { content(entry) }
    }
}

/**
 * A floating navigation bar: it hovers above the bottom edge on a slightly lighter surface with a thin border.
 * The offline notice sits in the same floating group, just above it.
 */
@Composable
private fun WlBottomBar(
    isOnline: Boolean,
    isSelected: (BottomTab) -> Boolean,
    onSelect: (BottomTab) -> Unit
) {
    val c = MaterialTheme.wl
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)
    ) {
        AnimatedVisibility(
            visible = !isOnline,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
        ) {
            Column {
                OfflineNotice()
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = c.surface2,
            border = BorderStroke(1.dp, c.border),
            shadowElevation = 10.dp
        ) {
            Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                bottomTabs.forEach { tab ->
                    val selected = isSelected(tab)
                    val tint by animateColorAsState(if (selected) c.primary else c.textMuted, tween(180), label = "navTint")
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(WlShapes.card)
                            .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                            .padding(top = 6.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/** Shown while there is no connection; personal data keeps working, only TMDB does not. */
@Composable
private fun OfflineNotice() {
    val c = MaterialTheme.wl
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(WlShapes.card)
            .background(c.offlineContainer)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = c.error, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.offline_banner),
                style = MaterialTheme.typography.bodySmall,
                color = c.offlineText
            )
        }
    }
}
