package app.obol.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import app.obol.domain.model.AccentPalette

@Immutable
data class ObolSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val onIncomeContainer: Color,
    val amortized: Color,
    val amortizedContainer: Color,
    val onAmortizedContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val overBudget: Color,
    val overBudgetContainer: Color
)

fun lightSemanticColors() = ObolSemanticColors(
    income = Color(0xFF2D6A4F),
    incomeContainer = Color(0xFFD8EFE2),
    onIncomeContainer = Color(0xFF103826),
    amortized = Color(0xFF8C5E1A),
    amortizedContainer = Color(0xFFF6E7CC),
    onAmortizedContainer = Color(0xFF432A04),
    warning = Color(0xFFB46914),
    warningContainer = Color(0xFFFCE9D0),
    overBudget = Color(0xFFB3261E),
    overBudgetContainer = Color(0xFFF9DEDC)
)

fun darkSemanticColors() = ObolSemanticColors(
    income = Color(0xFF74C69D),
    incomeContainer = Color(0xFF1B4332),
    onIncomeContainer = Color(0xFFD8F3DC),
    amortized = Color(0xFFE0B36A),
    amortizedContainer = Color(0xFF473110),
    onAmortizedContainer = Color(0xFFFCEBD0),
    warning = Color(0xFFF0A854),
    warningContainer = Color(0xFF4D310D),
    overBudget = Color(0xFFF2B8B5),
    overBudgetContainer = Color(0xFF601410)
)

val OliveLightColorScheme = lightColorScheme(
    primary = Color(0xFF435847),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC6DCC9),
    onPrimaryContainer = Color(0xFF0E2013),
    secondary = Color(0xFF566257),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E6D9),
    onSecondaryContainer = Color(0xFF141E16),
    tertiary = Color(0xFF7A633C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5E3C2),
    onTertiaryContainer = Color(0xFF2B1F09),
    background = Color(0xFFFAF9F4),
    onBackground = Color(0xFF1A1C19),
    surface = Color(0xFFFAF9F4),
    onSurface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFFE3E4DC),
    onSurfaceVariant = Color(0xFF444842),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F3EC),
    surfaceContainer = Color(0xFFEEEDE5),
    surfaceContainerHigh = Color(0xFFE8E7DF),
    surfaceContainerHighest = Color(0xFFE2E1D9),
    outline = Color(0xFF747871),
    outlineVariant = Color(0xFFC4C7BE),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

val OliveDarkColorScheme = darkColorScheme(
    primary = Color(0xFFAABFA9),
    onPrimary = Color(0xFF172B1C),
    primaryContainer = Color(0xFF2D4131),
    onPrimaryContainer = Color(0xFFC6DCC9),
    secondary = Color(0xFFBDCABE),
    onSecondary = Color(0xFF28332B),
    secondaryContainer = Color(0xFF3E4A40),
    onSecondaryContainer = Color(0xFFD9E6D9),
    tertiary = Color(0xFFE3C99C),
    onTertiary = Color(0xFF423112),
    tertiaryContainer = Color(0xFF5B4726),
    onTertiaryContainer = Color(0xFFF5E3C2),
    background = Color(0xFF121411),
    onBackground = Color(0xFFE3E3DC),
    surface = Color(0xFF121411),
    onSurface = Color(0xFFE3E3DC),
    surfaceVariant = Color(0xFF424741),
    onSurfaceVariant = Color(0xFFC4C7BE),
    surfaceContainerLowest = Color(0xFF0D0F0C),
    surfaceContainerLow = Color(0xFF1A1C19),
    surfaceContainer = Color(0xFF1E211D),
    surfaceContainerHigh = Color(0xFF282B27),
    surfaceContainerHighest = Color(0xFF333631),
    outline = Color(0xFF8E9289),
    outlineVariant = Color(0xFF424741),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

val SlateLightColorScheme = lightColorScheme(
    primary = Color(0xFF3A576A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC7DFEE),
    onPrimaryContainer = Color(0xFF0A1F2C),
    secondary = Color(0xFF51606B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E4F0),
    onSecondaryContainer = Color(0xFF0F1D26),
    tertiary = Color(0xFF6C5B7B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDDDFB),
    onTertiaryContainer = Color(0xFF241732),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF191C1E),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFDCE3E9),
    onSurfaceVariant = Color(0xFF41484D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F5F8),
    surfaceContainer = Color(0xFFECEFF3),
    surfaceContainerHigh = Color(0xFFE6EAEE),
    surfaceContainerHighest = Color(0xFFE0E4E8),
    outline = Color(0xFF71787E),
    outlineVariant = Color(0xFFC1C7CE)
)

val SlateDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA2C3D8),
    onPrimary = Color(0xFF0F2B3C),
    primaryContainer = Color(0xFF254153),
    onPrimaryContainer = Color(0xFFC7DFEE),
    secondary = Color(0xFFB9C8D4),
    onSecondary = Color(0xFF23323C),
    secondaryContainer = Color(0xFF394853),
    onSecondaryContainer = Color(0xFFD5E4F0),
    tertiary = Color(0xFFD1C0E2),
    onTertiary = Color(0xFF392B48),
    tertiaryContainer = Color(0xFF514261),
    onTertiaryContainer = Color(0xFFEDDDFB),
    background = Color(0xFF101316),
    onBackground = Color(0xFFE1E3E6),
    surface = Color(0xFF101316),
    onSurface = Color(0xFFE1E3E6),
    surfaceVariant = Color(0xFF41484D),
    onSurfaceVariant = Color(0xFFC1C7CE),
    surfaceContainerLowest = Color(0xFF0B0E11),
    surfaceContainerLow = Color(0xFF181B1F),
    surfaceContainer = Color(0xFF1C2024),
    surfaceContainerHigh = Color(0xFF262A2F),
    surfaceContainerHighest = Color(0xFF31353A),
    outline = Color(0xFF8B9198),
    outlineVariant = Color(0xFF41484D)
)

val TerracottaLightColorScheme = lightColorScheme(
    primary = Color(0xFF914A35),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBD1),
    onPrimaryContainer = Color(0xFF3B1206),
    secondary = Color(0xFF77584E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBD1),
    onSecondaryContainer = Color(0xFF2C160F),
    tertiary = Color(0xFF6B5E2F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5E2A7),
    onTertiaryContainer = Color(0xFF231B00),
    background = Color(0xFFFCF8F6),
    onBackground = Color(0xFF201A18),
    surface = Color(0xFFFCF8F6),
    onSurface = Color(0xFF201A18),
    surfaceVariant = Color(0xFFF2DFDA),
    onSurfaceVariant = Color(0xFF52443F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F1EE),
    surfaceContainer = Color(0xFFF1EBE8),
    surfaceContainerHigh = Color(0xFFEBE5E2),
    surfaceContainerHighest = Color(0xFFE5DFDC),
    outline = Color(0xFF84736E),
    outlineVariant = Color(0xFFD7C2BC)
)

val TerracottaDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5B5A2),
    onPrimary = Color(0xFF551F10),
    primaryContainer = Color(0xFF733422),
    onPrimaryContainer = Color(0xFFFFDBD1),
    secondary = Color(0xFFE6BEB2),
    onSecondary = Color(0xFF442A23),
    secondaryContainer = Color(0xFF5D4038),
    onSecondaryContainer = Color(0xFFFFDBD1),
    tertiary = Color(0xFFD8C68D),
    onTertiary = Color(0xFF3A3007),
    tertiaryContainer = Color(0xFF52461B),
    onTertiaryContainer = Color(0xFFF5E2A7),
    background = Color(0xFF171211),
    onBackground = Color(0xFFEDE0DC),
    surface = Color(0xFF171211),
    onSurface = Color(0xFFEDE0DC),
    surfaceVariant = Color(0xFF52443F),
    onSurfaceVariant = Color(0xFFD7C2BC),
    surfaceContainerLowest = Color(0xFF110D0C),
    surfaceContainerLow = Color(0xFF1F1A18),
    surfaceContainer = Color(0xFF241E1C),
    surfaceContainerHigh = Color(0xFF2E2826),
    surfaceContainerHighest = Color(0xFF393331),
    outline = Color(0xFFA08D87),
    outlineVariant = Color(0xFF52443F)
)

val CobaltLightColorScheme = lightColorScheme(
    primary = Color(0xFF30508B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF071B46),
    secondary = Color(0xFF545E72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E2FA),
    onSecondaryContainer = Color(0xFF111B2C),
    tertiary = Color(0xFF6F5675),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8D8FE),
    onTertiaryContainer = Color(0xFF28132E),
    background = Color(0xFFF9F9FD),
    onBackground = Color(0xFF1A1B20),
    surface = Color(0xFFF9F9FD),
    onSurface = Color(0xFF1A1B20),
    surfaceVariant = Color(0xFFE1E2EC),
    onSurfaceVariant = Color(0xFF44474F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F8),
    surfaceContainer = Color(0xFFEDEDF3),
    surfaceContainerHigh = Color(0xFFE7E8ED),
    surfaceContainerHighest = Color(0xFFE1E2E8),
    outline = Color(0xFF747780),
    outlineVariant = Color(0xFFC5C6D0)
)

val CobaltDarkColorScheme = darkColorScheme(
    primary = Color(0xFFB0C6FF),
    onPrimary = Color(0xFF0A285B),
    primaryContainer = Color(0xFF1F3C72),
    onPrimaryContainer = Color(0xFFD9E2FF),
    secondary = Color(0xFFBCC6DD),
    onSecondary = Color(0xFF263042),
    secondaryContainer = Color(0xFF3C475A),
    onSecondaryContainer = Color(0xFFD8E2FA),
    tertiary = Color(0xFFDCBCE1),
    onTertiary = Color(0xFF3E2845),
    tertiaryContainer = Color(0xFF563E5C),
    onTertiaryContainer = Color(0xFFF8D8FE),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E8),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E8),
    surfaceVariant = Color(0xFF44474F),
    onSurfaceVariant = Color(0xFFC5C6D0),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF1A1C21),
    surfaceContainer = Color(0xFF1E2026),
    surfaceContainerHigh = Color(0xFF282A30),
    surfaceContainerHighest = Color(0xFF33353B),
    outline = Color(0xFF8E909A),
    outlineVariant = Color(0xFF44474F)
)

val MonochromeLightColorScheme = lightColorScheme(
    primary = Color(0xFF1C1D1B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3E4E0),
    onPrimaryContainer = Color(0xFF111210),
    secondary = Color(0xFF535552),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7E8E4),
    onSecondaryContainer = Color(0xFF181917),
    tertiary = Color(0xFF6B6B65),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9E8E1),
    onTertiaryContainer = Color(0xFF1F1F1C),
    background = Color(0xFFFCFCFA),
    onBackground = Color(0xFF171816),
    surface = Color(0xFFFCFCFA),
    onSurface = Color(0xFF171816),
    surfaceVariant = Color(0xFFE6E7E3),
    onSurfaceVariant = Color(0xFF464744),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F6F3),
    surfaceContainer = Color(0xFFF0F0EC),
    surfaceContainerHigh = Color(0xFFEBEBE6),
    surfaceContainerHighest = Color(0xFFE4E4E0),
    outline = Color(0xFF767773),
    outlineVariant = Color(0xFFC8C9C3)
)

val MonochromeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE5E6E1),
    onPrimary = Color(0xFF171816),
    primaryContainer = Color(0xFF333532),
    onPrimaryContainer = Color(0xFFEFEFE9),
    secondary = Color(0xFFC5C6C1),
    onSecondary = Color(0xFF232422),
    secondaryContainer = Color(0xFF3B3C39),
    onSecondaryContainer = Color(0xFFE2E3DE),
    tertiary = Color(0xFFB5B4AC),
    onTertiary = Color(0xFF262622),
    tertiaryContainer = Color(0xFF3E3D37),
    onTertiaryContainer = Color(0xFFE9E8E1),
    background = Color(0xFF111110),
    onBackground = Color(0xFFE5E5E1),
    surface = Color(0xFF111110),
    onSurface = Color(0xFFE5E5E1),
    surfaceVariant = Color(0xFF454642),
    onSurfaceVariant = Color(0xFFC6C7C1),
    surfaceContainerLowest = Color(0xFF0A0A09),
    surfaceContainerLow = Color(0xFF191918),
    surfaceContainer = Color(0xFF1E1E1D),
    surfaceContainerHigh = Color(0xFF282826),
    surfaceContainerHighest = Color(0xFF333330),
    outline = Color(0xFF8F908B),
    outlineVariant = Color(0xFF454642)
)

fun ColorScheme.toAmoledPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020)
)

fun paletteSwatchColor(palette: AccentPalette): Color = when (palette) {
    AccentPalette.DYNAMIC -> Color(0xFF5D6B5F)
    AccentPalette.OLIVE -> Color(0xFF435847)
    AccentPalette.SLATE -> Color(0xFF3A576A)
    AccentPalette.TERRACOTTA -> Color(0xFF914A35)
    AccentPalette.COBALT -> Color(0xFF30508B)
    AccentPalette.MONOCHROME -> Color(0xFF1C1D1B)
}
