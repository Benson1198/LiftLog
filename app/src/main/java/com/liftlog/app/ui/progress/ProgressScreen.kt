package com.liftlog.app.ui.progress

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liftlog.app.R
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar

@Composable
fun ProgressScreen() {
    Scaffold(topBar = { LiftLogTopBar(stringResource(R.string.nav_progress)) }) { padding ->
        EmptyState(
            icon = Icons.AutoMirrored.Outlined.ShowChart,
            title = stringResource(R.string.progress_empty_title),
            body = stringResource(R.string.progress_empty_body),
            modifier = Modifier.padding(padding),
        )
    }
}
