package ir.gilan.giltap.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LightScheme = lightColorScheme(
    primary = GreenLight,
    onPrimary = Color.White,
    primaryContainer = GreenTintLight,
    onPrimaryContainer = GreenLight,
    secondary = GoldLight,
    onSecondary = Color.White,
    secondaryContainer = GoldTintLight,
    onSecondaryContainer = Color(0xFF6B4A12),
    background = BgLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = BgAltLight,
    onSurfaceVariant = MutedLight,
    outline = LineLight,
    outlineVariant = LineLight,
    error = DangerLight,
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = GreenDark,
    onPrimary = Color(0xFF08130E),
    primaryContainer = GreenTintDark,
    onPrimaryContainer = GreenDark,
    secondary = GoldDark,
    onSecondary = Color(0xFF1A1408),
    secondaryContainer = GoldTintDark,
    onSecondaryContainer = GoldDark,
    background = BgDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = BgAltDark,
    onSurfaceVariant = MutedDark,
    outline = LineDark,
    outlineVariant = LineDark,
    error = DangerDark,
    onError = Color(0xFF1A0B08),
)

val LocalGilTapColors = staticCompositionLocalOf { LightGilTapColors }

@Composable
fun GilTapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) DarkScheme else LightScheme
    val extras = if (darkTheme) DarkGilTapColors else LightGilTapColors

    CompositionLocalProvider(
        LocalGilTapColors provides extras,
        // The dictionary is a Persian-first product: keep RTL even on an English device.
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = GilTapTypography,
            shapes = GilTapShapes,
            content = content,
        )
    }
}

object GilTapTheme {
    val colors: GilTapColors
        @Composable get() = LocalGilTapColors.current
}
