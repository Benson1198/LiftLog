package com.liftlog.app.ui.workouts

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liftlog.app.R
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar

@Composable
fun WorkoutsScreen(onOpenExercises: () -> Unit) {
    Scaffold(
        topBar = {
            LiftLogTopBar(
                title = stringResource(R.string.nav_workouts),
                actions = {
                    IconButton(onClick = onOpenExercises) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ListAlt,
                            contentDescription = stringResource(R.string.exercises_open),
                        )
                    }
                },
            )
        },
    ) { padding ->
        EmptyState(
            icon = Icons.Outlined.FitnessCenter,
            title = stringResource(R.string.workouts_empty_title),
            body = stringResource(R.string.workouts_empty_body),
            modifier = Modifier.padding(padding),
        )
    }
}
