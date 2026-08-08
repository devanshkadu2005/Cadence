package com.devansh.cadence.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.devansh.cadence.ui.budget.BudgetScreen
import com.devansh.cadence.ui.gym.GymScreen
import com.devansh.cadence.ui.history.HistoryScreen
import com.devansh.cadence.ui.home.HomeScreen
import com.devansh.cadence.ui.meals.MealsScreen
import com.devansh.cadence.ui.settings.FoodsEditorScreen
import com.devansh.cadence.ui.settings.MealsEditorScreen
import com.devansh.cadence.ui.settings.SettingsScreen
import com.devansh.cadence.ui.settings.SplitsEditorScreen
import com.devansh.cadence.ui.settings.SupplementsEditorScreen
import com.devansh.cadence.ui.theme.Glass
import com.devansh.cadence.ui.theme.Ink
import com.devansh.cadence.ui.theme.InkMuted
import com.devansh.cadence.ui.theme.NightMuted
import com.devansh.cadence.ui.theme.NightText
import com.devansh.cadence.ui.theme.LocalHazeState
import com.devansh.cadence.ui.theme.Section
import com.devansh.cadence.ui.theme.SectionTheme
import com.devansh.cadence.ui.theme.schemeFor
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Bottom nav destinations. Settings is deliberately absent — it's reached from
 * the profile avatar on Home, which keeps the bar to the five things used daily.
 */
enum class CadenceTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val section: Section,
) {
    Home("home", "Home", Icons.Filled.Home, Section.Home),
    Meals("meals", "Meals", Icons.Filled.Restaurant, Section.Meals),
    Gym("gym", "Gym", Icons.Filled.FitnessCenter, Section.Gym),
    Budget("budget", "Budget", Icons.Filled.AccountBalanceWallet, Section.Budget),
    History("history", "History", Icons.Filled.History, Section.History),
}

private const val SETTINGS_ROUTE = "settings"

private object EditorRoutes {
    const val FOODS = "settings/foods"
    const val MEALS = "settings/meals"
    const val SUPPLEMENTS = "settings/supplements"
    const val SPLITS = "settings/splits"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadenceApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Screens pushed on top of a tab: they get a back arrow instead of the nav bar.
    val stackedTitle = when (currentRoute) {
        EditorRoutes.FOODS -> "Foods & nutrition"
        EditorRoutes.MEALS -> "Meals"
        EditorRoutes.SUPPLEMENTS -> "Supplements"
        EditorRoutes.SPLITS -> "Workout splits"
        SETTINGS_ROUTE -> "Profile & settings"
        else -> null
    }

    val activeSection = CadenceTab.entries
        .firstOrNull { it.route == currentRoute }
        ?.section
        ?: Section.Settings

    val dark = isSystemInDarkTheme()

    SectionTheme(section = activeSection, darkTheme = dark) {
        Scaffold(
            // Gym runs a dark scheme regardless of system setting, so it needs an
            // opaque dark backdrop rather than the light aurora showing through.
            containerColor = if (activeSection == Section.Gym) {
                MaterialTheme.colorScheme.background
            } else {
                Color.Transparent
            },
            topBar = {
                if (stackedTitle != null) {
                    TopAppBar(
                        title = { Text(stackedTitle) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                        ),
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (stackedTitle == null) {
                    CadenceNavBar(navController, currentRoute, dark)
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = CadenceTab.Home.route,
                modifier = Modifier.padding(padding),
                enterTransition = {
                    fadeIn(animationSpec = tween(220)) +
                        slideInHorizontally(initialOffsetX = { it / 14 })
                },
                exitTransition = { fadeOut(animationSpec = tween(150)) },
            ) {
                composable(CadenceTab.Home.route) {
                    HomeScreen(
                        onOpenMeals = { navController.switchTab(CadenceTab.Meals) },
                        onOpenGym = { navController.switchTab(CadenceTab.Gym) },
                        onOpenBudget = { navController.switchTab(CadenceTab.Budget) },
                        // Pushed, not a tab switch, so it gets a back arrow.
                        onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                    )
                }
                composable(CadenceTab.Meals.route) { MealsScreen() }
                composable(CadenceTab.Gym.route) { GymScreen() }
                composable(CadenceTab.Budget.route) { BudgetScreen() }
                composable(CadenceTab.History.route) { HistoryScreen() }
                composable(SETTINGS_ROUTE) {
                    SettingsScreen(
                        onEditFoods = { navController.navigate(EditorRoutes.FOODS) },
                        onEditMeals = { navController.navigate(EditorRoutes.MEALS) },
                        onEditSupplements = { navController.navigate(EditorRoutes.SUPPLEMENTS) },
                        onEditSplits = { navController.navigate(EditorRoutes.SPLITS) },
                    )
                }
                composable(EditorRoutes.FOODS) { FoodsEditorScreen() }
                composable(EditorRoutes.MEALS) { MealsEditorScreen() }
                composable(EditorRoutes.SUPPLEMENTS) { SupplementsEditorScreen() }
                composable(EditorRoutes.SPLITS) { SplitsEditorScreen() }
            }
        }
    }
}

/**
 * The nav bar stays dark charcoal on every screen. Sections swap their content
 * palette freely — including Gym going fully dark — and a constant chrome strip
 * keeps those transitions from feeling like different apps.
 */
@Composable
private fun CadenceNavBar(
    navController: NavHostController,
    currentRoute: String?,
    dark: Boolean,
) {
    val hazeState = LocalHazeState.current

    NavigationBar(
        // Fully transparent so the blur underneath is what you actually see.
        containerColor = Color.Transparent,
        contentColor = if (dark) NightText else Ink,
        tonalElevation = 0.dp,
        modifier = if (hazeState != null) {
            Modifier.hazeEffect(state = hazeState) {
                // Required by Haze, same as GlassCard.
                backgroundColor = Glass.base(dark)
                blurRadius = 32.dp
                noiseFactor = 0.03f
                tints = listOf(
                    HazeTint(
                        if (dark) Color.White.copy(alpha = 0.06f)
                        else Color.White.copy(alpha = 0.34f),
                    ),
                )
            }
        } else {
            Modifier.background(
                if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.7f),
            )
        },
    ) {
        CadenceTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            val accent = schemeFor(tab.section, dark).primary
            NavigationBarItem(
                selected = selected,
                onClick = { navController.switchTab(tab) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    // Each tab lights up in its own section colour.
                    selectedIconColor = accent,
                    selectedTextColor = accent,
                    indicatorColor = accent.copy(alpha = 0.18f),
                    unselectedIconColor = if (dark) NightMuted else InkMuted,
                    unselectedTextColor = if (dark) NightMuted else InkMuted,
                ),
            )
        }
    }
}

private fun NavHostController.switchTab(tab: CadenceTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
