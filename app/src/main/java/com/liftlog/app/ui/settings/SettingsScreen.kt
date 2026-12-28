package com.liftlog.app.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.theme.supportsDynamicColor
import com.liftlog.app.ui.units.longLabelRes

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(
        uiState = uiState,
        onThemeModeSelected = viewModel::onThemeModeSelected,
        onDynamicColorChanged = viewModel::onDynamicColorChanged,
        onWeightUnitSelected = viewModel::onWeightUnitSelected,
    )
}

@Composable
private fun SettingsContent(
    uiState: SettingsUiState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onWeightUnitSelected: (WeightUnit) -> Unit,
) {
    Scaffold(topBar = { LiftLogTopBar(stringResource(R.string.nav_settings)) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            when (uiState) {
                SettingsUiState.Loading -> Unit
                is SettingsUiState.Content -> {
                    SectionTitle(R.string.settings_section_appearance)
                    OptionGroup(
                        titleRes = R.string.settings_theme_title,
                        options = ThemeMode.entries,
                        selected = uiState.appearance.themeMode,
                        labelRes = ThemeMode::labelRes,
                        onSelected = onThemeModeSelected,
                    )
                    if (supportsDynamicColor()) {
                        DynamicColorRow(
                            checked = uiState.appearance.dynamicColor,
                            onCheckedChange = onDynamicColorChanged,
                        )
                    }
                    SectionTitle(R.string.settings_section_units)
                    OptionGroup(
                        titleRes = R.string.settings_weight_unit_title,
                        options = WeightUnit.entries,
                        selected = uiState.weightUnit,
                        labelRes = WeightUnit::longLabelRes,
                        onSelected = onWeightUnitSelected,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(@StringRes titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
    )
}

/** A titled group of mutually exclusive options shown as radio buttons. */
@Composable
private fun <T> OptionGroup(
    @StringRes titleRes: Int,
    options: List<T>,
    selected: T,
    labelRes: (T) -> Int,
    onSelected: (T) -> Unit,
) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(horizontal = Spacing.Medium),
    )
    Column(modifier = Modifier.selectableGroup()) {
        options.forEach { option ->
            OptionRow(
                label = stringResource(labelRes(option)),
                selected = option == selected,
                onClick = { onSelected(option) },
            )
        }
    }
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.MinTouchTarget)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The row is the click target; the radio button only reflects state.
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = Spacing.Medium),
        )
    }
}

@Composable
private fun DynamicColorRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.MinTouchTarget)
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_dynamic_color_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.settings_dynamic_color_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The row is the toggle target; the switch only reflects state.
        Switch(checked = checked, onCheckedChange = null)
    }
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}
