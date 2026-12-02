package ca.etsmtl.reservationets.ui.navigation

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.ui.alerts.AlertsScreen
import ca.etsmtl.reservationets.ui.building.BuildingScreen
import ca.etsmtl.reservationets.ui.common.LocalCampusClock
import ca.etsmtl.reservationets.ui.floor.FloorScreen
import ca.etsmtl.reservationets.ui.home.HomeScreen
import ca.etsmtl.reservationets.ui.itinerary.ItineraryScreen
import ca.etsmtl.reservationets.ui.reservation.ConfirmationScreen
import ca.etsmtl.reservationets.ui.reservation.ReservationsScreen
import ca.etsmtl.reservationets.ui.reservation.ReserveScreen
import ca.etsmtl.reservationets.ui.room.RoomScreen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlin.reflect.KClass

/**
 * Responsibility: one bottom-navigation tab and the destinations that belong to it.
 * @property route Root destination of the tab.
 * @property labelId Tab label.
 * @property icon Tab icon.
 * @property members Destinations that highlight this tab.
 */
private enum class Tab(val route: Any, val labelId: Int, val icon: ImageVector, val members: List<KClass<*>>) {
    HOME(
            HomeRoute,
            R.string.nav_home,
            Icons.Filled.Home,
            listOf(HomeRoute::class, BuildingRoute::class, FloorRoute::class, RoomRoute::class, ItineraryRoute::class,
                    ReserveRoute::class)),
    RESERVATIONS(
            ReservationsRoute,
            R.string.nav_reservations,
            Icons.Filled.DateRange,
            listOf(ReservationsRoute::class, ConfirmationRoute::class)),
    ALERTS(AlertsRoute, R.string.nav_alerts, Icons.Filled.Notifications, listOf(AlertsRoute::class)),
}

/**
 * Hosts the whole app: bottom navigation (Accueil, Réservations, Alertes) around the navigation graph.
 * @param container The repositories.
 */
@Composable
fun ReservationEtsApp(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val snapshot by container.campusRepository.snapshot.collectAsStateWithLifecycle()
    val currentTab = Tab.entries.firstOrNull { tab -> isInTab(backStackEntry?.destination, tab) } ?: Tab.HOME

    val ruleColor = ReservationEtsTheme.extended.rule
    CompositionLocalProvider(LocalCampusClock provides container.campusRepository.clock) {
        Scaffold(
                // each screen's top app bar handles the status bar itself
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            modifier = Modifier.drawBehind {
                                drawLine(ruleColor, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
                            }) {
                        for (tab in Tab.entries) {
                            val label = stringResource(tab.labelId)
                            val alertCount = snapshot.activeAlerts.size
                            val badgeDescription = stringResource(R.string.alerts_action_description, alertCount)
                            NavigationBarItem(
                                    selected = tab == currentTab,
                                    colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            indicatorColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = ReservationEtsTheme.extended.inkSoft,
                                            unselectedTextColor = ReservationEtsTheme.extended.inkSoft),
                                    onClick = { selectTab(navController, tab, tab == currentTab) },
                                    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                                    icon = {
                                        if (tab == Tab.ALERTS && alertCount > 0) {
                                            BadgedBox(badge = {
                                                Badge(Modifier.semantics { contentDescription = badgeDescription }) {
                                                    Text(alertCount.toString())
                                                }
                                            }) {
                                                Icon(tab.icon, contentDescription = null)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = null)
                                        }
                                    })
                        }
                    }
                }) { padding ->
            // in landscape the system bars and the camera cutout can be on the sides
            AppNavHost(
                    container,
                    navController,
                    Modifier
                        .padding(padding)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)))
        }
    }
}

@Composable
private fun AppNavHost(container: AppContainer, navController: NavHostController, modifier: Modifier) {
    val openRoom: (String) -> Unit = { roomId -> navController.navigate(RoomRoute(roomId)) }
    val openBuilding: (String) -> Unit = { buildingId -> navController.navigate(BuildingRoute(buildingId)) }
    val openFloor: (String, Int) -> Unit = { buildingId, floor -> navController.navigate(FloorRoute(buildingId, floor)) }
    val back: () -> Unit = { navController.navigateUp() }

    NavHost(navController = navController, startDestination = HomeRoute, modifier = modifier) {
        composable<HomeRoute> {
            HomeScreen(
                    container = container,
                    onOpenBuilding = openBuilding,
                    onOpenRoom = openRoom,
                    onOpenAlerts = { selectTab(navController, Tab.ALERTS, false) })
        }
        composable<BuildingRoute> { entry ->
            BuildingScreen(container, entry.toRoute<BuildingRoute>().buildingId, back, openFloor)
        }
        composable<FloorRoute> { entry ->
            val route = entry.toRoute<FloorRoute>()
            FloorScreen(container, route.buildingId, route.floor, back, openRoom)
        }
        composable<RoomRoute> { entry ->
            val roomId = entry.toRoute<RoomRoute>().roomId
            RoomScreen(
                    container = container,
                    roomId = roomId,
                    onBack = back,
                    onItinerary = { navController.navigate(ItineraryRoute(roomId)) },
                    onReserve = { navController.navigate(ReserveRoute(roomId)) })
        }
        composable<ItineraryRoute> { entry ->
            ItineraryScreen(container, entry.toRoute<ItineraryRoute>().roomId, back)
        }
        composable<ReserveRoute> { entry ->
            val roomId = entry.toRoute<ReserveRoute>().roomId
            ReserveScreen(
                    container = container,
                    roomId = roomId,
                    onBack = back,
                    onItinerary = { navController.navigate(ItineraryRoute(roomId)) },
                    onConfirmed = { code ->
                        // the form is done: Back from the confirmation returns to the room, not to the form
                        navController.navigate(ConfirmationRoute(code)) {
                            popUpTo<ReserveRoute> { inclusive = true }
                        }
                    })
        }
        composable<ConfirmationRoute> { entry ->
            ConfirmationScreen(
                    container = container,
                    code = entry.toRoute<ConfirmationRoute>().code,
                    onBack = back,
                    onItinerary = { roomId -> navController.navigate(ItineraryRoute(roomId)) },
                    onReservations = { selectTab(navController, Tab.RESERVATIONS, false) },
                    onHome = { selectTab(navController, Tab.HOME, true) })
        }
        composable<ReservationsRoute> {
            ReservationsScreen(container, openRoom)
        }
        composable<AlertsRoute> {
            AlertsScreen(
                    container = container,
                    onOpenPlace = { buildingId, floor ->
                        if (floor == null) openBuilding(buildingId) else openFloor(buildingId, floor)
                    })
        }
    }
}

private fun isInTab(destination: NavDestination?, tab: Tab): Boolean {
    if (destination == null)
        return false
    return destination.hierarchy.any { node -> tab.members.any { node.hasRoute(it) } }
}

private fun selectTab(navController: NavHostController, tab: Tab, isReselected: Boolean) {
    if (isReselected) {
        // tapping the current tab again goes back to its first screen
        if (!navController.popBackStack(tab.route, inclusive = false)) {
            navController.navigate(tab.route) { launchSingleTop = true }
        }
        return
    }
    navController.navigate(tab.route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
