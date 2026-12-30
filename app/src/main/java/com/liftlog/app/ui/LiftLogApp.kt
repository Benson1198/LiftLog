package com.liftlog.app.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.liftlog.app.ui.navigation.LiftLogNavHost
import com.liftlog.app.ui.navigation.TopLevelDestination

/** The bar's label size (Material's label-medium) and the smallest it may shrink to. */
private val NavLabelMaxSize = 12.sp
private val NavLabelMinSize = 8.sp

@Composable
fun LiftLogApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // Hide the bar on detail screens (e.g. the exercise library) but not before the first destination loads.
    val showBottomBar = currentDestination == null ||
        TopLevelDestination.entries.any { top ->
            currentDestination.hierarchy.any { it.route == top.route }
        }

    Scaffold(
        bottomBar = {
            if (showBottomBar) NavigationBar {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentDestination?.hierarchy
                        ?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                // The item's text label is the accessible name.
                                contentDescription = null,
                            )
                        },
                        label = {
                            // One line, shrinking only when needed: with a large system font a long
                            // label would otherwise break mid-word ("Workout" / "s") or be clipped.
                            Text(
                                text = stringResource(destination.labelRes),
                                maxLines = 1,
                                softWrap = false,
                                autoSize = TextAutoSize.StepBased(
                                    minFontSize = NavLabelMinSize,
                                    maxFontSize = NavLabelMaxSize,
                                ),
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        LiftLogNavHost(
            navController = navController,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}
