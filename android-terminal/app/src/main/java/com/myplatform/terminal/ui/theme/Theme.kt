package com.myplatform.terminal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.myplatform.terminal.model.Tone

// The palette of the web app: black and white, with neutral surfaces.
private val LightColors = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8E8EA),
    onPrimaryContainer = Color(0xFF1A1A1A),
    secondary = Color(0xFF3C3C43),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8E8EA),
    onSecondaryContainer = Color(0xFF1A1A1A),
    tertiary = Color(0xFF1D5FD1),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF0F1F3),
    onSurfaceVariant = Color(0xFF5F6368),
    surfaceTint = Color.Transparent,
    outline = Color(0xFFC9CCD1),
    outlineVariant = Color(0xFFE3E5E8),
    error = Color(0xFFB71C1C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEA),
    onErrorContainer = Color(0xFF7F1212),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE9EAED),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = Color(0xFFF5F6F8),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF2C2C2E),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFD1D1D6),
    onSecondary = Color(0xFF1C1C1E),
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFF5F5F7),
    tertiary = Color(0xFF6CB1FF),
    onTertiary = Color(0xFF00213F),
    background = Color(0xFF0F0F10),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF545458),
    outlineVariant = Color(0xFF3A3A3C),
    error = Color(0xFFFF7B72),
    onError = Color(0xFF3B0A08),
    errorContainer = Color(0xFF4A1512),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceBright = Color(0xFF3A3A3C),
    surfaceDim = Color(0xFF0F0F10),
    surfaceContainerLowest = Color(0xFF0F0F10),
    surfaceContainerLow = Color(0xFF161618),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF242426),
    surfaceContainerHighest = Color(0xFF2C2C2E),
)

/** The colors of the statuses: a content color and its container. */
@Immutable
data class StatusColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
)

private val LightStatus = StatusColors(
    success = Color(0xFF087A35), successContainer = Color(0xFFE6F4EA),
    warning = Color(0xFFB45309), warningContainer = Color(0xFFFEF3E2),
    danger = Color(0xFFB71C1C), dangerContainer = Color(0xFFFDECEA),
    info = Color(0xFF1D5FD1), infoContainer = Color(0xFFE8F0FE),
    neutral = Color(0xFF5F6368), neutralContainer = Color(0xFFF0F1F3),
)

private val DarkStatus = StatusColors(
    success = Color(0xFF3DDC84), successContainer = Color(0xFF0E2A1A),
    warning = Color(0xFFFFB547), warningContainer = Color(0xFF332410),
    danger = Color(0xFFFF7B72), dangerContainer = Color(0xFF4A1512),
    info = Color(0xFF6CB1FF), infoContainer = Color(0xFF0F2540),
    neutral = Color(0xFFAEAEB2), neutralContainer = Color(0xFF2C2C2E),
)

private val LocalStatusColors = staticCompositionLocalOf { LightStatus }

@Composable
fun TerminalTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStatusColors provides if (dark) DarkStatus else LightStatus) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}

object TerminalColors {
    /** The content color of a tone, and its container. */
    @Composable
    @ReadOnlyComposable
    fun of(tone: Tone): Pair<Color, Color> {
        val colors = LocalStatusColors.current
        return when (tone) {
            Tone.SUCCESS -> colors.success to colors.successContainer
            Tone.WARNING -> colors.warning to colors.warningContainer
            Tone.DANGER -> colors.danger to colors.dangerContainer
            Tone.INFO -> colors.info to colors.infoContainer
            Tone.NEUTRAL -> colors.neutral to colors.neutralContainer
        }
    }
}
