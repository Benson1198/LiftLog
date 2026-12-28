package com.liftlog.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.liftlog.app.ui.body.BodyScreen
import com.liftlog.app.ui.exercises.ExerciseLibraryScreen
import com.liftlog.app.ui.history.HistoryScreen
import com.liftlog.app.ui.progress.ProgressScreen
import com.liftlog.app.ui.routines.RoutineEditorScreen
import com.liftlog.app.ui.routines.RoutineEditorViewModel
import com.liftlog.app.ui.settings.SettingsScreen
import com.liftlog.app.ui.workouts.ActiveWorkoutScreen
import com.liftlog.app.ui.workouts.ActiveWorkoutViewModel
import com.liftlog.app.ui.workouts.WorkoutsScreen

private const val TRANSITION_MILLIS = 150

/** Destinations that are not bottom-navigation tabs. */
object Routes {
    const val EXERCISES = "exercises"
    const val EXERCISE_PICKER = "exercises/pick"
    const val WORKOUT = "workout/{${ActiveWorkoutViewModel.ARG_WORKOUT_ID}}"

    fun workout(workoutId: Long) = "workout/$workoutId"

    const val ROUTINE = "routine/{${RoutineEditorViewModel.ARG_ROUTINE_ID}}"

    fun routine(routineId: Long) = "routine/$routineId"

    /** Key the exercise picker uses to hand its choice back to the workout or routine screen below it. */
    const val KEY_PICKED_EXERCISE = "pickedExerciseId"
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
            WorkoutsScreen(
                onOpenExercises = { navController.navigate(Routes.EXERCISES) },
                onOpenWorkout = { workoutId -> navController.openWorkout(workoutId) },
                onOpenRoutine = { routineId -> navController.openRoutine(routineId) },
            )
        }
        composable(TopLevelDestination.HISTORY.route) {
            HistoryScreen(onOpenWorkout = { workoutId -> navController.openWorkout(workoutId) })
        }
        composable(TopLevelDestination.PROGRESS.route) { ProgressScreen() }
        composable(TopLevelDestination.BODY.route) { BodyScreen() }
        composable(TopLevelDestination.SETTINGS.route) { SettingsScreen() }
        composable(Routes.EXERCISES) {
            ExerciseLibraryScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.WORKOUT,
            arguments = listOf(navArgument(ActiveWorkoutViewModel.ARG_WORKOUT_ID) { type = NavType.LongType }),
        ) { entry ->
            // The picker leaves its choice in this entry's saved state (not the ViewModel's own handle).
            val pickedExerciseId by entry.savedStateHandle
                .getStateFlow<Long?>(Routes.KEY_PICKED_EXERCISE, null)
                .collectAsStateWithLifecycle()
            ActiveWorkoutScreen(
                onBack = { navController.popBackStack() },
                onAddExercise = { navController.navigate(Routes.EXERCISE_PICKER) },
                pickedExerciseId = pickedExerciseId,
                onPickedExerciseHandled = { entry.savedStateHandle[Routes.KEY_PICKED_EXERCISE] = null },
            )
        }
        composable(
            route = Routes.ROUTINE,
            arguments = listOf(navArgument(RoutineEditorViewModel.ARG_ROUTINE_ID) { type = NavType.LongType }),
        ) { entry ->
            val pickedExerciseId by entry.savedStateHandle
                .getStateFlow<Long?>(Routes.KEY_PICKED_EXERCISE, null)
                .collectAsStateWithLifecycle()
            RoutineEditorScreen(
                onBack = { navController.popBackStack() },
                onAddExercise = { navController.navigate(Routes.EXERCISE_PICKER) },
                pickedExerciseId = pickedExerciseId,
                onPickedExerciseHandled = { entry.savedStateHandle[Routes.KEY_PICKED_EXERCISE] = null },
            )
        }
        composable(Routes.EXERCISE_PICKER) {
            ExerciseLibraryScreen(
                onBack = { navController.popBackStack() },
                onExercisePicked = { exerciseId ->
                    // The workout screen below this one reads the id from its saved state.
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(Routes.KEY_PICKED_EXERCISE, exerciseId)
                    navController.popBackStack()
                },
            )
        }
    }
}

/** Opens a workout; a repeated tap on the same item does not stack a second copy of the screen. */
private fun NavHostController.openWorkout(workoutId: Long) {
    navigate(Routes.workout(workoutId)) { launchSingleTop = true }
}

/** Opens the routine editor ([RoutineEditorViewModel.NEW_ROUTINE_ID] for a new routine); repeated taps do not stack it. */
private fun NavHostController.openRoutine(routineId: Long) {
    navigate(Routes.routine(routineId)) { launchSingleTop = true }
}