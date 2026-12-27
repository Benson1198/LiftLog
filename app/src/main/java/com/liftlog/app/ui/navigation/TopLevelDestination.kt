package com.liftlog.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.liftlog.app.R

/** The five bottom-navigation tabs. [route] doubles as the NavHost destination. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    WORKOUTS("workouts", R.string.nav_workouts, Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    HISTORY("history", R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    PROGRESS(
        "progress",
        R.string.nav_progress,
        Icons.AutoMirrored.Filled.ShowChart,
        Icons.AutoMirrored.Outlined.ShowChart,
    ),
    BODY("body", R.string.nav_body, Icons.Filled.MonitorWeight, Icons.Outlined.MonitorWeight),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}
