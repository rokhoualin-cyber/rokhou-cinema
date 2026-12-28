package com.rokhou.cinema.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val RokhouDarkColorScheme = darkColorScheme(
    primary = CinemaGold,
    onPrimary = CinemaOnGold,
    primaryContainer = CinemaSecondary,
    onPrimaryContainer = CinemaGoldLight,
    secondary = CinemaSilver,
    onSecondary = CinemaOnGold,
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
    outlineVariant = CinemaSpecular,
    error = CinemaCrimson,
    onError = CinemaIvory,
)

private val RokhouShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(9.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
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
