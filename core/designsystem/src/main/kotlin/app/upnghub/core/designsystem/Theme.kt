package app.upnghub.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// A warm red-and-gold palette loosely inspired by Papua New Guinea's colours.
// The app is unofficial, so it deliberately avoids UPNG's crest and exact brand colours.
private val Red40 = Color(0xFF9B2335)
private val Red80 = Color(0xFFFFB3B6)
private val Red90 = Color(0xFFFFDADA)
private val Red10 = Color(0xFF40000D)
private val Gold40 = Color(0xFF7A5900)
private val Gold80 = Color(0xFFF2BF48)
private val Gold90 = Color(0xFFFFDF9E)
private val Gold10 = Color(0xFF261A00)
private val Teal40 = Color(0xFF006A62)
private val Teal80 = Color(0xFF6FD8CB)
private val Teal90 = Color(0xFF8FF5E7)
private val Teal10 = Color(0xFF00201D)
private val Neutral10 = Color(0xFF201A1A)
private val Neutral90 = Color(0xFFEDE0DF)
private val Neutral99 = Color(0xFFFFFBFF)
private val NeutralVariant30 = Color(0xFF524343)
private val NeutralVariant50 = Color(0xFF857372)
private val NeutralVariant80 = Color(0xFFD7C1C1)
private val NeutralVariant90 = Color(0xFFF4DDDC)

private val LightColors = lightColorScheme(
    primary = Red40,
    onPrimary = Color.White,
    primaryContainer = Red90,
    onPrimaryContainer = Red10,
    secondary = Gold40,
    onSecondary = Color.White,
    secondaryContainer = Gold90,
    onSecondaryContainer = Gold10,
    tertiary = Teal40,
    onTertiary = Color.White,
    tertiaryContainer = Teal90,
    onTertiaryContainer = Teal10,
    background = Neutral99,
    onBackground = Neutral10,
    surface = Neutral99,
    onSurface = Neutral10,
    surfaceVariant = NeutralVariant90,
    onSurfaceVariant = NeutralVariant30,
    outline = NeutralVariant50,
)

private val DarkColors = darkColorScheme(
    primary = Red80,
    onPrimary = Color(0xFF680021),
    primaryContainer = Color(0xFF7D1328),
    onPrimaryContainer = Red90,
    secondary = Gold80,
    onSecondary = Color(0xFF402D00),
    secondaryContainer = Color(0xFF5C4300),
    onSecondaryContainer = Gold90,
    tertiary = Teal80,
    onTertiary = Color(0xFF003732),
    tertiaryContainer = Color(0xFF005049),
    onTertiaryContainer = Teal90,
    background = Neutral10,
    onBackground = Neutral90,
    surface = Neutral10,
    onSurface = Neutral90,
    surfaceVariant = NeutralVariant30,
    onSurfaceVariant = NeutralVariant80,
    outline = Color(0xFFA08C8B),
)

/**
 * App theme: Material 3 with dynamic colour on Android 12+, and the fixed palette above on
 * older phones or when [dynamicColor] is off.
 */
@Composable
fun HubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

