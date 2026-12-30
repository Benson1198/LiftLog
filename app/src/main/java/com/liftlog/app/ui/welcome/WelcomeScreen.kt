package com.liftlog.app.ui.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import com.liftlog.app.ui.components.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.settings.OptionGroup
import com.liftlog.app.ui.settings.labelRes
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.units.longLabelRes

/** Shown once, on first launch: pick the unit and theme, then start. Both stay changeable in Settings. */
@Composable
fun WelcomeScreen(viewModel: WelcomeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = Spacing.Large),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(LOGO_SIZE)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                // Decorative: the title below names the app.
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    modifier = Modifier.size(LOGO_ICON_SIZE),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.Large, start = Spacing.Medium, end = Spacing.Medium),
            )
            Text(
                text = stringResource(R.string.welcome_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.Small, start = Spacing.Large, end = Spacing.Large),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.Large),
                verticalArrangement = Arrangement.spacedBy(Spacing.Small),
            ) {
                OptionGroup(
                    titleRes = R.string.settings_weight_unit_title,
                    options = WeightUnit.entries,
                    selected = state.unit,
                    labelRes = WeightUnit::longLabelRes,
                    onSelected = viewModel::onUnitSelected,
                )
                OptionGroup(
                    titleRes = R.string.settings_theme_title,
                    options = ThemeMode.entries,
                    selected = state.themeMode,
                    labelRes = ThemeMode::labelRes,
                    onSelected = viewModel::onThemeSelected,
                )
            }
            Text(
                text = stringResource(R.string.welcome_change_later),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.Medium, start = Spacing.Medium, end = Spacing.Medium),
            )
            Button(
                onClick = viewModel::onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.Large, start = Spacing.Medium, end = Spacing.Medium)
                    .height(Spacing.MinTouchTarget + Spacing.Small),
            ) {
                Text(text = stringResource(R.string.welcome_get_started))
            }
        }
    }
}

private val LOGO_SIZE = 96.dp
private val LOGO_ICON_SIZE = 52.dp
