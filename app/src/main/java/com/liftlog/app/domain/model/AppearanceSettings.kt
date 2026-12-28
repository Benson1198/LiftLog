package com.liftlog.app.domain.model

/** Everything that decides how the app is themed. */
data class AppearanceSettings(
    val themeMode: ThemeMode,
    val dynamicColor: Boolean,
)
