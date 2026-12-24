package com.rokhou.cinema.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val RokhouDarkColorScheme = darkColorScheme(
    primary = CinemaGold,
    onPrimary = CinemaOnGold,
    primaryContainer = CinemaSecondary,
    onPrimaryContainer = CinemaGold,
    secondary = CinemaSecondary,
    onSecondary = CinemaIvory,
    secondaryContainer = CinemaMuted,
    onSecondaryContainer = CinemaIvory,
    tertiary = CinemaCrimson,
    onTertiary = CinemaIvory,
    background = CinemaBg,
    onBackground = CinemaIvory,
    surface = CinemaSecondary,
    onSurface = CinemaIvory,
    surfaceVariant = CinemaMuted,
    onSurfaceVariant = CinemaSubtext,
    outline = CinemaBorder,
    outlineVariant = CinemaBorder.copy(alpha = 0.6f),
    error = CinemaCrimson,
    onError = CinemaIvory,
)

private val RokhouShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun RokhouCinemaTheme(
    isRtl: Boolean = true,
    content: @Composable () -> Unit,
) {
    val direction = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = RokhouDarkColorScheme,
            typography = RokhouTypography,
            shapes = RokhouShapes,
            content = content,
        )
    }
}
