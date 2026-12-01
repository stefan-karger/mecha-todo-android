package stefankarger.mechatodo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** The current branded palette, for roles Material has no slot for (status, progress, warning). */
val palette: MechaPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalPalette.current

/**
 * Follows the device's light or dark setting with the branded palettes. No wallpaper-derived
 * colors and no in-app theme choice (Q9, Q12).
 */
@Composable
fun MechaTodoTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = palette.toColorScheme(darkTheme), typography = Typography, content = content)
    }
}

private fun MechaPalette.toColorScheme(dark: Boolean): ColorScheme {
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = accent,
        onPrimary = onFill,
        primaryContainer = raisedSurface,
        onPrimaryContainer = text,
        secondary = status,
        onSecondary = onFill,
        secondaryContainer = raisedSurface,
        onSecondaryContainer = status,
        tertiary = progress,
        onTertiary = onFill,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = raisedSurface,
        onSurfaceVariant = mutedText,
        surfaceContainer = surface,
        surfaceContainerLow = surface,
        surfaceContainerHigh = raisedSurface,
        surfaceContainerHighest = raisedSurface,
        surfaceContainerLowest = background,
        outline = border,
        outlineVariant = border,
        error = danger,
        onError = onFill,
        errorContainer = raisedSurface,
        onErrorContainer = danger,
    )
}
