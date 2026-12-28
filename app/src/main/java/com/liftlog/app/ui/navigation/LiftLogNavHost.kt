package com.liftlog.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.liftlog.app.ui.body.BodyScreen
import com.liftlog.app.ui.exercises.ExerciseLibraryScreen
import com.liftlog.app.ui.history.HistoryScreen
import com.liftlog.app.ui.progress.ProgressScreen
import com.liftlog.app.ui.settings.SettingsScreen
import com.liftlog.app.ui.workouts.WorkoutsScreen

private const val TRANSITION_MILLIS = 150

/** Destinations that are not bottom-navigation tabs. */
object Routes {
    const val EXERCISES = "exercises"
}

@Composable
fun LiftLogNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.WORKOUTS.route,
        modifier = modifier,
        enterTransition = { fadeIn(tween(TRANSITION_MILLIS)) },
        exitTransition = { fadeOut(tween(TRANSITION_MILLIS)) },
        popEnterTransition = { fadeIn(tween(TRANSITION_MILLIS)) },
        popExitTransition = { fadeOut(tween(TRANSITION_MILLIS)) },
    ) {
        composable(TopLevelDestination.WORKOUTS.route) {
            WorkoutsScreen(onOpenExercises = { navController.navigate(Routes.EXERCISES) })
        }
        composable(TopLevelDestination.HISTORY.route) { HistoryScreen() }
        composable(TopLevelDestination.PROGRESS.route) { ProgressScreen() }
        composable(TopLevelDestination.BODY.route) { BodyScreen() }
        composable(TopLevelDestination.SETTINGS.route) { SettingsScreen() }
        composable(Routes.EXERCISES) {
            ExerciseLibraryScreen(onBack = { navController.popBackStack() })
        }
    }
}
