package com.liftlog.app.domain.model

/** Everything that decides how the app is themed. */
data class AppearanceSettings(
    val themeMode: ThemeMode,
    val dynamicColor: Boolean,
    /** Pure black backgrounds in the dark theme (saves power on OLED screens). */
    val trueBlack: Boolean = false,
)
