package app.obol.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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

    val targetColorScheme = if (useDarkTheme && amoledBlack) {
        baseColorScheme.toAmoledPureBlack()
    } else {
        baseColorScheme
    }
    val targetSemanticColors = if (useDarkTheme) darkSemanticColors() else lightSemanticColors()

    val animatedColorScheme = targetColorScheme.animateAsState()
    val animatedSemanticColors = targetSemanticColors.animateAsState()

    CompositionLocalProvider(LocalObolColors provides animatedSemanticColors) {
        MaterialTheme(
            colorScheme = animatedColorScheme,
            typography = ObolTypography,
            shapes = ObolShapes,
            content = content
        )
    }
}

private val ThemeAnimationSpec = tween<Color>(
    durationMillis = 380,
    easing = FastOutSlowInEasing
)

@Composable
private fun animateThemeColor(target: Color): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = ThemeAnimationSpec,
        label = "ThemeColor"
    )
    return color
}

@Composable
private fun ColorScheme.animateAsState(): ColorScheme = copy(
    primary = animateThemeColor(primary),
    onPrimary = animateThemeColor(onPrimary),
    primaryContainer = animateThemeColor(primaryContainer),
    onPrimaryContainer = animateThemeColor(onPrimaryContainer),
    inversePrimary = animateThemeColor(inversePrimary),
    secondary = animateThemeColor(secondary),
    onSecondary = animateThemeColor(onSecondary),
    secondaryContainer = animateThemeColor(secondaryContainer),
    onSecondaryContainer = animateThemeColor(onSecondaryContainer),
    tertiary = animateThemeColor(tertiary),
    onTertiary = animateThemeColor(onTertiary),
    tertiaryContainer = animateThemeColor(tertiaryContainer),
    onTertiaryContainer = animateThemeColor(onTertiaryContainer),
    background = animateThemeColor(background),
    onBackground = animateThemeColor(onBackground),
    surface = animateThemeColor(surface),
    onSurface = animateThemeColor(onSurface),
    surfaceVariant = animateThemeColor(surfaceVariant),
    onSurfaceVariant = animateThemeColor(onSurfaceVariant),
    surfaceTint = animateThemeColor(surfaceTint),
    inverseSurface = animateThemeColor(inverseSurface),
    inverseOnSurface = animateThemeColor(inverseOnSurface),
    error = animateThemeColor(error),
    onError = animateThemeColor(onError),
    errorContainer = animateThemeColor(errorContainer),
    onErrorContainer = animateThemeColor(onErrorContainer),
    outline = animateThemeColor(outline),
    outlineVariant = animateThemeColor(outlineVariant),
    scrim = animateThemeColor(scrim),
    surfaceBright = animateThemeColor(surfaceBright),
    surfaceDim = animateThemeColor(surfaceDim),
    surfaceContainer = animateThemeColor(surfaceContainer),
    surfaceContainerHigh = animateThemeColor(surfaceContainerHigh),
    surfaceContainerHighest = animateThemeColor(surfaceContainerHighest),
    surfaceContainerLow = animateThemeColor(surfaceContainerLow),
    surfaceContainerLowest = animateThemeColor(surfaceContainerLowest)
)

@Composable
private fun ObolSemanticColors.animateAsState(): ObolSemanticColors = ObolSemanticColors(
    income = animateThemeColor(income),
    incomeContainer = animateThemeColor(incomeContainer),
    onIncomeContainer = animateThemeColor(onIncomeContainer),
    amortized = animateThemeColor(amortized),
    amortizedContainer = animateThemeColor(amortizedContainer),
    onAmortizedContainer = animateThemeColor(onAmortizedContainer),
    warning = animateThemeColor(warning),
    warningContainer = animateThemeColor(warningContainer),
    overBudget = animateThemeColor(overBudget),
    overBudgetContainer = animateThemeColor(overBudgetContainer)
)
