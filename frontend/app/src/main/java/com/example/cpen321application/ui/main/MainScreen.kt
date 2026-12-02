package com.example.cpen321application.ui.main

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cpen321application.R

/** The routes inside Main. */
object MainRoutes {
    const val MAP = "map"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "profile/edit" // Edit vehicle or Edit transit, whichever Profile opened
}

/** One of the nav bar's tabs. */
enum class Tab(val route: String, val label: String, @DrawableRes val iconRes: Int) {
    MAP(MainRoutes.MAP, "Map", R.drawable.ic_nav_map),
    HISTORY(MainRoutes.HISTORY, "History", R.drawable.ic_nav_history),
    PROFILE(MainRoutes.PROFILE, "Profile", R.drawable.ic_nav_profile),
}

private const val TAB_FADE_MS = 160

/**
 * How far above the tab bar the main snackbar shows. A screen with buttons along the bottom (Trip Preview) sets it to
 * its bottom panel's height, so "Saved to History" doesn't cover **Start**, and puts it back to 0 when it closes.
 */
val LocalSnackbarLift = compositionLocalOf<MutableState<Dp>?> { null }

/**
 * The signed-in app: the Map, History, and Profile tabs with the nav bar below them.
 *
 * Map is the start, so Back there exits the app, and Back on another tab returns to
 * Map. Each tab keeps its place when the user switches away and back. The bar is
 * hidden on the edit screens.
 */
@Composable
fun MainScreen(
    map: @Composable () -> Unit,
    history: @Composable (openMap: () -> Unit) -> Unit,
    profile: @Composable (onEdit: () -> Unit) -> Unit,
    editProfile: @Composable (onDone: () -> Unit) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val snackbarLift = remember { mutableStateOf(0.dp) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = snackbarLift.value)) },
        bottomBar = {
            val tab = Tab.entries.firstOrNull { it.route == currentRoute }
            if (tab != null) TabBar(tab) { navController.openTab(it) }
        },
    ) { padding ->
        CompositionLocalProvider(LocalSnackbarLift provides snackbarLift) {
            NavHost(
                navController,
                startDestination = MainRoutes.MAP,
                enterTransition = { fadeIn(tween(TAB_FADE_MS)) },
                exitTransition = { fadeOut(tween(TAB_FADE_MS)) },
                modifier = Modifier.padding(padding).consumeWindowInsets(padding), // so screens don't pad the bars twice
            ) {
                composable(MainRoutes.MAP) { map() }
                composable(MainRoutes.HISTORY) { history { navController.openTab(Tab.MAP) } }
                composable(MainRoutes.PROFILE) { profile { navController.navigate(MainRoutes.EDIT_PROFILE) } }
                composable(MainRoutes.EDIT_PROFILE) { editProfile { navController.popBackStack() } }
            }
        }
    }
}

// Flat surface bar with a crisp hairline top edge and subtle Pacific Cedar active pill
@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Column {
        HorizontalDivider(thickness = Dp.Hairline, color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { if (!isSelected) onSelect(tab) },
                    icon = {
                        Icon(
                            painter = painterResource(tab.iconRes),
                            contentDescription = null, // the label below names it
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    label = {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    },
                    colors = itemColors,
                )
            }
        }
    }
}

// keeps only Map below the new tab, so Back returns to Map, and saves and restores each tab's place
private fun NavHostController.openTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(MainRoutes.MAP) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
