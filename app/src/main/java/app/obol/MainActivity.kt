package app.obol

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserPreferences
import app.obol.ui.navigation.ObolApp
import app.obol.ui.theme.ObolTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as ObolApplication).container

        setContent {
            val preferences by appContainer.preferencesRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = null)

            val resolvedPrefs = preferences ?: UserPreferences()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (resolvedPrefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            ObolTheme(
                themeMode = resolvedPrefs.themeMode,
                accentPalette = resolvedPrefs.accentPalette,
                amoledBlack = resolvedPrefs.amoledBlack
            ) {
                if (preferences != null) {
                    ObolApp(
                        container = appContainer,
                        preferences = resolvedPrefs
                    )
                }
            }
        }
    }
}
