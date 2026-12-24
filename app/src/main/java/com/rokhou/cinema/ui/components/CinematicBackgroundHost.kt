package com.rokhou.cinema.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.rokhou.cinema.data.BackgroundCatalog
import com.rokhou.cinema.data.BackgroundPreset
import com.rokhou.cinema.model.BackgroundSection
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaSilver
import kotlinx.coroutines.delay

/**
 * Renders the active section's dynamic cinematic background behind all screens.
 * - Crossfades smoothly every 60 seconds when [autoRotate] is true and no manual override is set.
 * - Never steals Android TV focus or intercepts touch events.
 * - Preloads only the next upcoming background via Coil disk/memory cache.
 * - Automatically pauses ambient lighting motion when [pauseMotion] is true (e.g. active playback).
 */
@Composable
fun CinematicBackgroundHost(
    section: BackgroundSection,
    manualPresetId: String?,
    autoRotate: Boolean,
    ambientMotion: Boolean,
    pauseMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val presets = remember(section) { BackgroundCatalog.presetsFor(section) }
    var autoIndex by remember(section) { mutableIntStateOf(0) }

    // 60-second non-repeating automatic rotation loop (only when autoRotate ON and no manual pick)
    LaunchedEffect(section, autoRotate, manualPresetId, pauseMotion) {
        if (!autoRotate || !manualPresetId.isNullOrBlank() || pauseMotion || presets.size <= 1) {
            return@LaunchedEffect
        }
        while (true) {
            delay(BackgroundCatalog.ROTATION_INTERVAL_MS)
            autoIndex = BackgroundCatalog.nextIndex(autoIndex, presets.size)
        }
    }

    val activePreset = remember(section, manualPresetId, autoIndex) {
        BackgroundCatalog.resolvePreset(section, manualPresetId, autoIndex)
    }

    // Preload ONLY the next required background asynchronously into Coil's cache
    LaunchedEffect(section, manualPresetId, autoIndex, autoRotate) {
        if (!autoRotate || !manualPresetId.isNullOrBlank()) return@LaunchedEffect
        val next = BackgroundCatalog.nextPresetForPreload(section, manualPresetId, autoIndex)
            ?: return@LaunchedEffect
        if (next.drawableRes != activePreset.drawableRes) {
            val req = ImageRequest.Builder(context)
                .data(next.drawableRes)
                .size(1280, 720)
                .build()
            SingletonImageLoader.get(context).enqueue(req)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(CinemaBg)) {
        Crossfade(
            targetState = activePreset,
            animationSpec = tween(durationMillis = 1_200),
            label = "cinematic_bg_crossfade",
        ) { preset ->
            BackgroundPresetLayer(preset = preset)
        }

        // Lightweight ambient silver/gold spotlight drift (paused during playback or when disabled)
        if (ambientMotion && !pauseMotion) {
            AmbientLightOverlay(
                glowColor = activePreset.glowColor,
                beamAlpha = activePreset.silverBeamAlpha,
            )
        }

        // Permanent obsidian readability vignette (preserves contrast across every screen & TV distance)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to CinemaBg.copy(alpha = (activePreset.scrimAlpha * 0.78f).coerceIn(0.38f, 0.85f)),
                        0.38f to CinemaBg.copy(alpha = (activePreset.scrimAlpha * 0.56f).coerceIn(0.26f, 0.72f)),
                        0.76f to CinemaBg.copy(alpha = (activePreset.scrimAlpha * 0.90f).coerceIn(0.55f, 0.94f)),
                        1f to CinemaBg.copy(alpha = 0.96f),
                    )
                )
        )
    }
}

@Composable
private fun BackgroundPresetLayer(preset: BackgroundPreset) {
    val colorFilter = remember(preset.saturation) {
        if (preset.saturation >= 0.99f) null
        else {
            val matrix = ColorMatrix().apply { setToSaturation(preset.saturation) }
            ColorFilter.colorMatrix(matrix)
        }
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(preset.drawableRes) else null

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = preset.drawableRes,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            colorFilter = colorFilter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Unique color grading wash for this preset
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(preset.tintColor)
        )
        // Directional cinema spotlight glow
        val glowBrush = remember(preset.glowColor, preset.glowAlignment) {
            val center = when (preset.glowAlignment) {
                Alignment.TopStart -> Offset(0.18f, 0.14f)
                Alignment.TopCenter -> Offset(0.5f, 0.08f)
                Alignment.TopEnd -> Offset(0.85f, 0.14f)
                Alignment.BottomStart -> Offset(0.18f, 0.88f)
                Alignment.BottomCenter -> Offset(0.5f, 0.92f)
                Alignment.BottomEnd -> Offset(0.85f, 0.86f)
                else -> Offset(0.8f, 0.18f)
            }
            Brush.radialGradient(
                colorStops = arrayOf(
                    0f to preset.glowColor,
                    0.55f to preset.glowColor.copy(alpha = preset.glowColor.alpha * 0.25f),
                    1f to Color.Transparent,
                ),
                center = Offset(center.x * 1200f, center.y * 800f),
                radius = 760f,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glowBrush)
        )
    }
}

@Composable
private fun AmbientLightOverlay(
    glowColor: Color,
    beamAlpha: Float,
) {
    val transition = rememberInfiniteTransition(label = "ambient_cinema_light")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambient_phase",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Soft drifting champagne-gold volumetric orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CinemaGold.copy(alpha = beamAlpha * 0.42f),
                    glowColor.copy(alpha = beamAlpha * 0.18f),
                    Color.Transparent,
                ),
                center = Offset(w * (0.22f + 0.56f * phase), h * 0.18f),
                radius = w * 0.46f,
            ),
            radius = w * 0.46f,
            center = Offset(w * (0.22f + 0.56f * phase), h * 0.18f),
        )
        // Subtle counter-drifting silver sheen
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CinemaSilver.copy(alpha = beamAlpha * 0.28f),
                    Color.Transparent,
                ),
                center = Offset(w * (0.82f - 0.52f * phase), h * 0.72f),
                radius = w * 0.40f,
            ),
            radius = w * 0.40f,
            center = Offset(w * (0.82f - 0.52f * phase), h * 0.72f),
        )
    }
}
