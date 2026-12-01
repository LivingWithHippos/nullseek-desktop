package com.github.livingwithhippos.nullseek

import java.io.File
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.github.livingwithhippos.nullseek.platform.LocalReduceMotion
import androidx.compose.runtime.DisposableEffect
import com.github.livingwithhippos.nullseek.platform.BackDispatcher


import com.github.livingwithhippos.nullseek.platform.showToast
import com.github.livingwithhippos.nullseek.platform.text

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.core.data.NetProvider
import com.github.livingwithhippos.nullseek.ui.externalservices.ExternalServicesScreen
import com.github.livingwithhippos.nullseek.ui.home.HomeScreen
import com.github.livingwithhippos.nullseek.ui.lists.ListsScreen
import com.github.livingwithhippos.nullseek.ui.navigation.NEW_DOWNLOAD_DESTINATION
import com.github.livingwithhippos.nullseek.ui.navigation.NavigationActions
import com.github.livingwithhippos.nullseek.ui.navigation.TOP_LEVEL_DESTINATIONS
import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.ui.navigation.NullNavigationWrapper
import com.github.livingwithhippos.nullseek.ui.navigation.Route
import com.github.livingwithhippos.nullseek.ui.navigation.SETTINGS_DESTINATION
import com.github.livingwithhippos.nullseek.ui.downloads.DownloadsScreen
import com.github.livingwithhippos.nullseek.ui.navigation.TOP_LEVEL_DESTINATIONS
import com.github.livingwithhippos.nullseek.ui.newdownload.NewDownloadScreen
import com.github.livingwithhippos.nullseek.ui.providers.ProvidersScreen
import com.github.livingwithhippos.nullseek.ui.search.SearchScreen
import com.github.livingwithhippos.nullseek.ui.settings.SettingsScreen
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.ui.utils.NullNavigationType
import com.github.livingwithhippos.nullseek.core.domain.DebridTorrent
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import org.koin.compose.viewmodel.koinViewModel

private fun NavigationSuiteType.toNullNavType() = when (this) {
    NavigationSuiteType.NavigationBar -> NullNavigationType.BOTTOM_NAVIGATION
    NavigationSuiteType.NavigationRail -> NullNavigationType.NAVIGATION_RAIL
    NavigationSuiteType.NavigationDrawer -> NullNavigationType.PERMANENT_NAVIGATION_DRAWER
    else -> NullNavigationType.BOTTOM_NAVIGATION
}

@Composable
fun NullSeekApp(
    windowSize: WindowSizeClass,
    rootUiState: NullRootUiState,
    checkValidToken: (provider: NetProvider, token: String) -> Unit,
    loadTorrentDetails: (torrent: DebridTorrent) -> Unit,
    loadWebDetails: (webDownload: DebridDownload) -> Unit,
    loadUsenetDetails: (usenetDownload: DebridDownload) -> Unit,
    closeDetails: () -> Unit,
    reloadProviders: () -> Unit = {},
    openOrigin: (origin: DownloadOrigin, onOpened: () -> Unit) -> Unit = { _, _ -> },
    consumeListTab: () -> Unit = {},
    viewmodel: NullViewModel = koinViewModel<NullViewModel>(),
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewmodel.events.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(
                    message = event.message,
                    actionLabel = event.actionLabel,
                    withDismissAction = event.withDismissAction,
                    duration = event.duration
                )
            }
        }
    }

    val contentType = when (windowSize.widthSizeClass) {
        WindowWidthSizeClass.Compact -> NullContentType.SINGLE_PANE

        WindowWidthSizeClass.Medium -> NullContentType.SINGLE_PANE

        WindowWidthSizeClass.Expanded -> NullContentType.DUAL_PANE

        else -> NullContentType.SINGLE_PANE
    }

    val navController = rememberNavController()
    val navigationActions = remember(navController) {
        NavigationActions(navController)
    }
    // Escape / mouse back pops the navigation stack when no screen handles it
    DisposableEffect(navController) {
        BackDispatcher.fallback = { navController.previousBackStackEntry != null && navController.popBackStack() }
        onDispose { BackDispatcher.fallback = null }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // when no provider is left, go back to the setup screen
    LaunchedEffect(rootUiState.setup) {
        if (rootUiState.setup && currentDestination?.hasRoute<Route.ManageProviders>() == true) {
            navController.navigate(Route.Home) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Surface {
        NullNavigationWrapper(
            currentDestination = currentDestination,
            isUserLoaded = rootUiState.user != null,
            navigateToTopLevelDestination = { destination ->
                if (destination.route == Route.Lists && rootUiState.user == null) {
                    return@NullNavigationWrapper
                }
                navigationActions.navigateTo(destination)
            },
        ) {
            NullNavHost(
                navController = navController,
                contentType = contentType,
                uiState = rootUiState,
                navigationType = navSuiteType.toNullNavType(),
                checkValidToken = checkValidToken,
                loadTorrentDetails = loadTorrentDetails,
                loadWebDetails = loadWebDetails,
                loadUsenetDetails = loadUsenetDetails,
                showSettings = {
                    navigationActions.navigateTo(SETTINGS_DESTINATION)
                },
                showNewDownload = {
                    navigationActions.navigateTo(NEW_DOWNLOAD_DESTINATION)
                },
                closeDetails = closeDetails,
                reloadProviders = reloadProviders,
                openOrigin = { origin ->
                    openOrigin(origin) { navigationActions.navigateTo(TOP_LEVEL_DESTINATIONS.first { it.route == Route.Lists }) }
                },
                consumeListTab = consumeListTab,
            )
        }
    }
}

@Composable
private fun NullNavHost(
    navController: NavHostController,
    contentType: NullContentType,
    uiState: NullRootUiState,
    navigationType: NullNavigationType,
    checkValidToken: (provider: NetProvider, token: String) -> Unit,
    loadTorrentDetails: (torrent: DebridTorrent) -> Unit,
    loadWebDetails: (webDownload: DebridDownload) -> Unit,
    loadUsenetDetails: (usenetDownload: DebridDownload) -> Unit,
    showSettings: () -> Unit,
    showNewDownload: () -> Unit,
    closeDetails: () -> Unit,
    reloadProviders: () -> Unit,
    openOrigin: (DownloadOrigin) -> Unit,
    consumeListTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = Route.Home,
        enterTransition = { if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(700)) },
        exitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(700)) },
    ) {
        composable<Route.Home> {
            HomeScreen(
                contentType = contentType,
                navigationType = navigationType,
                uiState = uiState,
                checkValidToken = checkValidToken,
                showSettings = showSettings,
                onNewDownload = showNewDownload,
                onBackupRestored = reloadProviders,
                onRetry = reloadProviders,
            )
        }
        composable<Route.Lists> {
            ListsScreen(
                contentType = contentType,
                navigationType = navigationType,
                uiState = uiState,
                loadTorrentDetails = loadTorrentDetails,
                loadWebDetails = loadWebDetails,
                loadUsenetDetails = loadUsenetDetails,
                closeDetails = closeDetails,
                onNewDownload = showNewDownload,
                showSettings = showSettings,
                consumeListTab = consumeListTab,
            )
        }
        composable<Route.Search> {
            SearchScreen(
                contentType = contentType,
                navigationType = navigationType,
                uiState = uiState,
                onNewDownload = showNewDownload,
                onDownload = { link -> navController.navigate(Route.NewDownload(links = link)) },
                showSettings = showSettings,
                onNavigateToExternalServices = {
                    navController.navigate(Route.ExternalServices)
                },
            )
        }
        composable<Route.Downloads> {
            DownloadsScreen(onOpenOrigin = openOrigin)
        }
        composable<Route.Settings> {
            SettingsScreen(
                contentType = contentType,
                navigationType = navigationType,
                onNavigateToProviders = {
                    navController.navigate(Route.ManageProviders)
                },
                onNavigateToExternalServices = {
                    navController.navigate(Route.ExternalServices)
                },
                onProvidersChanged = reloadProviders,
            )
        }
        composable<Route.ExternalServices> {
            ExternalServicesScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable<Route.ManageProviders> {
            ProvidersScreen(
                onNavigateBack = { navController.popBackStack() },
                onProvidersChanged = reloadProviders,
            )
        }
        composable<Route.NewDownload> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.NewDownload>()
            NewDownloadScreen(
                initialLinks = route.links.orEmpty(),
                initialFiles = route.files.map(::File),
                contentType = contentType,
                onNavigateBack = { navController.popBackStack() },
                onQueued = { count ->
                    // a toast, since it must stay visible after leaving the screen
                    showToast(Res.string.queued_success, count)
                    navController.popBackStack()
                },
            )
        }
    }
}