package com.github.livingwithhippos.nullseek.ui.navigation

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.github.livingwithhippos.nullseek.resources.*

data class TopLevelDestination(
    val route: Route,
    val selectedIcon: DrawableResource,
    val unselectedIcon: DrawableResource,
    val iconTextId: StringResource,
)

class NavigationActions(
    private val navController: NavHostController,
) {
    fun navigateTo(destination: TopLevelDestination) {
        if (destination.route is Route.NewDownload) {
            openNewDownload()
            return
        }
        // leaving New Download through a tab: drop it, or it would be saved with the previous tab's state
        if (navController.currentDestination?.hasRoute<Route.NewDownload>() == true) {
            navController.popBackStack()
        }
        navController.navigate(destination.route) {
            // Pop up to the start destination of the graph to
            // avoid building up a large stack of destinations
            // on the back stack as users select items
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            // Avoid multiple copies of the same destination when
            // reselecting the same item
            launchSingleTop = true
            // Restore state when reselecting a previously selected item
            restoreState = true
        }
    }

    /** Opens New Download over the current screen, so closing it returns there. */
    fun openNewDownload() {
        navController.navigate(Route.NewDownload()) { launchSingleTop = true }
    }
}

val TOP_LEVEL_DESTINATIONS =
    listOf(
        TopLevelDestination(
            route = Route.Home,
            selectedIcon = Res.drawable.ic_contact_page,
            unselectedIcon = Res.drawable.ic_contact_page,
            iconTextId = Res.string.home,
        ),
        TopLevelDestination(
            route = Route.Lists,
            selectedIcon = Res.drawable.ic_list_bullet,
            unselectedIcon = Res.drawable.ic_list_bullet,
            iconTextId = Res.string.lists,
        ),
        TopLevelDestination(
            route = Route.Search,
            selectedIcon = Res.drawable.ic_manage_search,
            unselectedIcon = Res.drawable.ic_manage_search,
            iconTextId = Res.string.search,
        ),
        TopLevelDestination(
            route = Route.Downloads,
            selectedIcon = Res.drawable.ic_download,
            unselectedIcon = Res.drawable.ic_download,
            iconTextId = Res.string.downloads,
        ),
    )

/**
 * The [TOP_LEVEL_DESTINATIONS] will be all shown in the menu bar, we want the settings page to be separated
 */
val SETTINGS_DESTINATION =
    TopLevelDestination(
        route = Route.Settings,
        selectedIcon = Res.drawable.ic_settings,
        unselectedIcon = Res.drawable.ic_settings,
        iconTextId = Res.string.settings,
    )

val NEW_DOWNLOAD_DESTINATION =
    TopLevelDestination(
        route = Route.NewDownload(),
        selectedIcon = Res.drawable.ic_add,
        unselectedIcon = Res.drawable.ic_add,
        iconTextId = Res.string.new_download,
    )

/**
 * If the lifecycle is not resumed it means this NavBackStackEntry already processed a nav event.
 *
 * This is used to de-duplicate navigation events.
 */
private fun NavBackStackEntry.lifecycleIsResumed() = this.lifecycle.currentState == Lifecycle.State.RESUMED
