package app.obol.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.ThemeMode

val LocalObolColors = staticCompositionLocalOf { lightSemanticColors() }

val ObolShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ObolTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AccentPalette = AccentPalette.DYNAMIC,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val baseColorScheme = when (accentPalette) {
        AccentPalette.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (useDarkTheme) OliveDarkColorScheme else OliveLightColorScheme
            }
        }
        AccentPalette.OLIVE -> if (useDarkTheme) OliveDarkColorScheme else OliveLightColorScheme
        AccentPalette.SLATE -> if (useDarkTheme) SlateDarkColorScheme else SlateLightColorScheme
        AccentPalette.TERRACOTTA -> if (useDarkTheme) TerracottaDarkColorScheme else TerracottaLightColorScheme
        AccentPalette.COBALT -> if (useDarkTheme) CobaltDarkColorScheme else CobaltLightColorScheme
        AccentPalette.MONOCHROME -> if (useDarkTheme) MonochromeDarkColorScheme else MonochromeLightColorScheme
    }

    val finalColorScheme = if (useDarkTheme && amoledBlack) {
        baseColorScheme.toAmoledPureBlack()
    } else {
        baseColorScheme
    }

    val semanticColors = if (useDarkTheme) darkSemanticColors() else lightSemanticColors()

    CompositionLocalProvider(LocalObolColors provides semanticColors) {
        MaterialTheme(
            colorScheme = finalColorScheme,
            typography = ObolTypography,
            shapes = ObolShapes,
            content = content
        )
    }
}
