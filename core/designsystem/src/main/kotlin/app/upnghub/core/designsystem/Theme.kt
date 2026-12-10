package app.upnghub.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * UPNG brand colours (proposal section 5.2). The reference colours are gold #F9A44D,
 * blue #60A6D9 and brown #70450C. Gold and blue are too light for text on white (2.0:1 and
 * 2.6:1), so text and primary actions use navy and brown, and gold and blue are accents with
 * dark text on top. Derived values are proposals until UPNG confirms its brand guidelines.
 */
object UpngColors {
    val Navy = Color(0xFF0E3A5C)
    val Blue = Color(0xFF60A6D9)
    val Blue700 = Color(0xFF1F5F8F)
    val Blue50 = Color(0xFFEAF4FB)
    val Gold = Color(0xFFF9A44D)
    val Gold50 = Color(0xFFFEF1E1)
    val Brown = Color(0xFF70450C)
    val Ink = Color(0xFF1C1B1A)
    val InkMuted = Color(0xFF5B5650)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceWarm = Color(0xFFFBF8F3)
    val Outline = Color(0xFFD9D2C8)
    val Danger = Color(0xFFB3261E)
    val Warning = Color(0xFF8A5300)
    val WarningContainer = Color(0xFFFFF0D6)

    // Dark theme
    val DarkSurface = Color(0xFF121416)
    val DarkSurfaceWarm = Color(0xFF1A1C1E)
    val DarkText = Color(0xFFECE7E1)
    val DarkTextMuted = Color(0xFFB5AEA6)
    val DarkLink = Color(0xFF8CC2E8)
    val DarkBrown = Color(0xFFE3B57A)
    val DarkGold50 = Color(0xFF3A2A14)
}

/** Brand roles Material's colour scheme has no slot for. */
@Immutable
data class BrandColors(
    /** Background of the "In short" card and "Important" callouts. */
    val highlightContainer: Color,
    val onHighlightContainer: Color,
    /** Titles of "In short" cards and guide section headings: the formal brown accent. */
    val formalAccent: Color,
    /** The gold bar on "Right now" cards and the checklist progress. */
    val gold: Color,
    /** Out-of-date banners and warnings. */
    val warningContainer: Color,
    val onWarningContainer: Color,
    /** Metadata such as dates and sources. */
    val muted: Color,
)

private val LightBrand = BrandColors(
    highlightContainer = UpngColors.Gold50,
    onHighlightContainer = UpngColors.Ink,
    formalAccent = UpngColors.Brown,
    gold = UpngColors.Gold,
    warningContainer = UpngColors.WarningContainer,
    onWarningContainer = Color(0xFF3D2600),
    muted = UpngColors.InkMuted,
)

private val DarkBrand = BrandColors(
    highlightContainer = UpngColors.DarkGold50,
    onHighlightContainer = UpngColors.DarkText,
    formalAccent = UpngColors.DarkBrown,
    gold = UpngColors.Gold,
    warningContainer = Color(0xFF3D2A00),
    onWarningContainer = Color(0xFFFFDDB0),
    muted = UpngColors.DarkTextMuted,
)

val LocalBrandColors = staticCompositionLocalOf { LightBrand }

private val LightColors: ColorScheme = lightColorScheme(
    primary = UpngColors.Navy,
    onPrimary = Color.White,
    primaryContainer = UpngColors.Blue50,
    onPrimaryContainer = UpngColors.Navy,
    secondary = UpngColors.Blue700,
    onSecondary = Color.White,
    secondaryContainer = UpngColors.Blue50,
    onSecondaryContainer = UpngColors.Navy,
    tertiary = UpngColors.Brown,
    onTertiary = Color.White,
    tertiaryContainer = UpngColors.Gold50,
    onTertiaryContainer = UpngColors.Ink,
    background = UpngColors.Surface,
    onBackground = UpngColors.Ink,
    surface = UpngColors.Surface,
    onSurface = UpngColors.Ink,
    surfaceVariant = UpngColors.SurfaceWarm,
    onSurfaceVariant = UpngColors.InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = UpngColors.SurfaceWarm,
    surfaceContainer = UpngColors.SurfaceWarm,
    surfaceContainerHigh = Color(0xFFF4EFE7),
    surfaceContainerHighest = Color(0xFFEDE7DD),
    outline = Color(0xFF8A847C),
    outlineVariant = UpngColors.Outline,
    error = UpngColors.Danger,
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = UpngColors.Blue,
    onPrimary = Color(0xFF00213A),
    primaryContainer = Color(0xFF16324A),
    onPrimaryContainer = Color(0xFFD3E8F7),
    secondary = UpngColors.DarkLink,
    onSecondary = Color(0xFF00213A),
    secondaryContainer = Color(0xFF16324A),
    onSecondaryContainer = Color(0xFFD3E8F7),
    tertiary = UpngColors.DarkBrown,
    onTertiary = Color(0xFF2E1A00),
    tertiaryContainer = UpngColors.DarkGold50,
    onTertiaryContainer = UpngColors.DarkText,
    background = UpngColors.DarkSurface,
    onBackground = UpngColors.DarkText,
    surface = UpngColors.DarkSurface,
    onSurface = UpngColors.DarkText,
    surfaceVariant = UpngColors.DarkSurfaceWarm,
    onSurfaceVariant = UpngColors.DarkTextMuted,
    surfaceContainerLowest = Color(0xFF0D0F11),
    surfaceContainerLow = UpngColors.DarkSurfaceWarm,
    surfaceContainer = UpngColors.DarkSurfaceWarm,
    surfaceContainerHigh = Color(0xFF24272A),
    surfaceContainerHighest = Color(0xFF2E3134),
    outline = Color(0xFF8F8982),
    outlineVariant = Color(0xFF3A3D40),
    error = Color(0xFFF2B8B5),
)

/**
 * Body text uses the system sans-serif (no download, crisp on low-resolution screens). Display
 * and title styles use a serif for institutional formality (proposal section 5.3). The system
 * serif is used for now; an approved brand typeface can replace [HeadingFamily] later.
 */
private val HeadingFamily = FontFamily.Serif

private val BaseTypography = Typography()

private val UpngTypography = Typography(
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = HeadingFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = HeadingFamily),
    headlineMedium = TextStyle(fontFamily = HeadingFamily, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = HeadingFamily, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = HeadingFamily, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleSmall = BaseTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = BaseTypography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = BaseTypography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = BaseTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = BaseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

private val UpngShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/**
 * The official UPNG theme. Dynamic colour (Material You) is deliberately off: the university's
 * palette must look the same on every phone.
 */
@Composable
fun HubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val brand = if (darkTheme) DarkBrand else LightBrand
    androidx.compose.runtime.CompositionLocalProvider(LocalBrandColors provides brand) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = UpngTypography,
            shapes = UpngShapes,
            content = content,
        )
    }
}

/** Shortcut for brand colours: `HubThemeTokens.brand.gold`. */
object HubThemeTokens {
    val brand: BrandColors
        @Composable get() = LocalBrandColors.current
}
