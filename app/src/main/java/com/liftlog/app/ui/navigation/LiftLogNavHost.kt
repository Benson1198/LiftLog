package com.liftlog.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.ui.body.BodyScreen
import com.liftlog.app.ui.exercises.ExerciseDetailScreen
import com.liftlog.app.ui.exercises.ExerciseDetailViewModel
import com.liftlog.app.ui.exercises.ExerciseGroupsScreen
import com.liftlog.app.ui.exercises.ExerciseLibraryScreen
import com.liftlog.app.ui.exercises.ExerciseLibraryViewModel
import com.liftlog.app.ui.history.HistoryScreen
import com.liftlog.app.ui.progress.ProgressScreen
import com.liftlog.app.ui.routines.RoutineEditorScreen
import com.liftlog.app.ui.routines.RoutineEditorViewModel
import com.liftlog.app.ui.settings.SettingsScreen
import com.liftlog.app.ui.workouts.ActiveWorkoutScreen
import com.liftlog.app.ui.workouts.ActiveWorkoutViewModel
import com.liftlog.app.ui.workouts.WorkoutsScreen

/** Destinations that are not bottom-navigation tabs. */
object Routes {
    /** The muscle-group list of the exercise library. */
    const val EXERCISES = "exercises"

    /** The muscle-group list when choosing an exercise for a workout or routine. */
    const val EXERCISE_PICKER = "exercises/pick"

    /** The exercises of one muscle group (library). */
    const val EXERCISE_GROUP = "exercises/group/{${ExerciseLibraryViewModel.ARG_GROUP_KEY}}"

    /** The exercises of one muscle group (picker). */
    const val EXERCISE_PICKER_GROUP = "exercises/pick/group/{${ExerciseLibraryViewModel.ARG_GROUP_KEY}}"

    fun exerciseGroup(group: MuscleGroup) = "exercises/group/${Uri.encode(group.key)}"

    fun exercisePickerGroup(group: MuscleGroup) = "exercises/pick/group/${Uri.encode(group.key)}"

    const val WORKOUT = "workout/{${ActiveWorkoutViewModel.ARG_WORKOUT_ID}}"

    fun workout(workoutId: Long) = "workout/$workoutId"

    const val ROUTINE = "routine/{${RoutineEditorViewModel.ARG_ROUTINE_ID}}"

    fun routine(routineId: Long) = "routine/$routineId"

    /** Key the exercise picker uses to hand its choice back to the workout or routine screen below it. */
    const val KEY_PICKED_EXERCISE = "pickedExerciseId"

    /** One exercise's page: bests, trend chart and history. */
    const val EXERCISE_DETAIL = "exercise/{${ExerciseDetailViewModel.ARG_EXERCISE_ID}}"

    fun exerciseDetail(exerciseId: Long) = "exercise/$exerciseId"
}

// Screen transitions: a short fade with a small slide in the direction of travel. The screen being
// left stays put underneath (no fade-out), so there is never a see-through flash in between.
private const val ENTER_MILLIS = 280
private const val EXIT_MILLIS = 220
private const val TAB_MILLIS = 200
private const val SLIDE_DIVISOR = 12 // slide a twelfth of the screen width
private val TabRoutes = TopLevelDestination.entries.map { it.route }.toSet()

/** Switching between two bottom-bar tabs: a plain cross-fade, no sliding, because the tabs are peers. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.route in TabRoutes && targetState.destination.route in TabRoutes

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(): EnterTransition =
    if (isTabSwitch()) {
        fadeIn(tween(TAB_MILLIS, easing = FastOutSlowInEasing))
    } else {
        fadeIn(tween(ENTER_MILLIS, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(ENTER_MILLIS, easing = FastOutSlowInEasing)) { width -> width / SLIDE_DIVISOR }
    }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition =
    fadeOut(tween(EXIT_MILLIS, easing = FastOutSlowInEasing)) +
        slideOutHorizontally(tween(EXIT_MILLIS, easing = FastOutSlowInEasing)) { width -> width / SLIDE_DIVISOR }

@Composable
fun LiftLogNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.WORKOUTS.route,
        modifier = modifier,
        enterTransition = { enter() },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { popExit() },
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
            ExerciseGroupsScreen(
                onBack = { navController.popBackStack() },
                onGroupClick = { group -> navController.openOnce(Routes.exerciseGroup(group)) },
                onExerciseClick = { exercise -> navController.openOnce(Routes.exerciseDetail(exercise.id)) },
                isPicker = false,
            )
        }
        composable(
            route = Routes.EXERCISE_GROUP,
            arguments = listOf(navArgument(ExerciseLibraryViewModel.ARG_GROUP_KEY) { type = NavType.StringType }),
        ) {
            ExerciseLibraryScreen(
                onBack = { navController.popBackStack() },
                onExerciseOpen = { exerciseId -> navController.openOnce(Routes.exerciseDetail(exerciseId)) },
            )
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
                onAddExercise = { navController.openOnce(Routes.EXERCISE_PICKER) },
                onOpenExercise = { exerciseId -> navController.openOnce(Routes.exerciseDetail(exerciseId)) },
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
                onAddExercise = { navController.openOnce(Routes.EXERCISE_PICKER) },
                pickedExerciseId = pickedExerciseId,
                onPickedExerciseHandled = { entry.savedStateHandle[Routes.KEY_PICKED_EXERCISE] = null },
            )
        }
        composable(
            route = Routes.EXERCISE_DETAIL,
            arguments = listOf(navArgument(ExerciseDetailViewModel.ARG_EXERCISE_ID) { type = NavType.LongType }),
        ) {
            ExerciseDetailScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.EXERCISE_PICKER) {
            ExerciseGroupsScreen(
                onBack = { navController.popBackStack() },
                onGroupClick = { group -> navController.openOnce(Routes.exercisePickerGroup(group)) },
                onExerciseClick = { exercise -> navController.returnPickedExercise(exercise.id) },
                isPicker = true,
            )
        }
        composable(
            route = Routes.EXERCISE_PICKER_GROUP,
            arguments = listOf(navArgument(ExerciseLibraryViewModel.ARG_GROUP_KEY) { type = NavType.StringType }),
        ) {
            ExerciseLibraryScreen(
                onBack = { navController.popBackStack() },
                onExercisePicked = { exerciseId -> navController.returnPickedExercise(exerciseId) },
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

/** Opens [route]; a double tap does not stack it twice. */
private fun NavHostController.openOnce(route: String) {
    navigate(route) { launchSingleTop = true }
}

/**
 * Leaves the exercise picker (both of its screens) and hands [exerciseId] to the workout or routine
 * screen below it through that entry's saved state.
 */
private fun NavHostController.returnPickedExercise(exerciseId: Long) {
    popBackStack(Routes.EXERCISE_PICKER, inclusive = true)
    currentBackStackEntry?.savedStateHandle?.set(Routes.KEY_PICKED_EXERCISE, exerciseId)
}
