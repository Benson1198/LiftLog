package com.liftlog.app.ui.body

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liftlog.app.R
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar

@Composable
fun BodyScreen() {
    Scaffold(topBar = { LiftLogTopBar(stringResource(R.string.nav_body)) }) { padding ->
        EmptyState(
            icon = Icons.Outlined.MonitorWeight,
            title = stringResource(R.string.body_empty_title),
            body = stringResource(R.string.body_empty_body),
            modifier = Modifier.padding(padding),
        )
    }
}
