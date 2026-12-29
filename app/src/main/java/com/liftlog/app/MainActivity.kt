package com.liftlog.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.ui.LiftLogApp
import com.liftlog.app.ui.MainViewModel
import com.liftlog.app.ui.theme.LiftLogTheme
import com.liftlog.app.ui.theme.isDark
import com.liftlog.app.ui.welcome.WelcomeScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()

            // Wait for the stored preferences so the first frame uses the right theme.
            val settings = appearance
            val onboarded = onboardingDone
            if (settings != null && onboarded != null) {
                val darkTheme = settings.themeMode.isDark()

                // Keep system bar icon colors in step with the in-app theme, which may
                // differ from the device theme when the user overrides it.
                DisposableEffect(darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                        navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    )
                    onDispose {}
                }

                LiftLogTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor, trueBlack = settings.trueBlack) {
                    if (onboarded) LiftLogApp() else WelcomeScreen()
                }
            }
        }
    }
}
