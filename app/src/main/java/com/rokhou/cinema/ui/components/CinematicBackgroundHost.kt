package com.rokhou.cinema.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaSilver
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class BokehParticle(
    val xSeed: Float,
    val ySeed: Float,
    val speed: Float,
    val radiusFrac: Float,
    val alpha: Float,
    val isGold: Boolean,
    val phaseOffset: Float,
)

private val AmbientBokeh = List(18) { i ->
    val f = i.toFloat()
    BokehParticle(
        xSeed = ((i * 37 + 13) % 100) / 100f,
        ySeed = ((i * 53 + 29) % 100) / 100f,
        speed = 0.65f + (i % 5) * 0.22f,
        radiusFrac = 0.006f + (i % 4) * 0.0045f,
        alpha = 0.14f + (i % 5) * 0.04f,
        isGold = i % 3 != 0,
        phaseOffset = f * 0.57f,
    )
}

/**
 * Full-screen living cinematic background host behind every screen:
 * - Large edge-to-edge imagery with smooth Ken Burns camera zoom & pan motion.
 * - Floating golden bokeh light particles & sweeping anamorphic spotlight beams.
 * - Lighter readability vignette so the animated backdrop stays prominent across the whole screen.
 * - Crossfades smoothly every 60 seconds when [autoRotate] is enabled and no manual pick is set.
 * - Preloads only the next upcoming background via Coil disk/memory cache.
 * - Automatically pauses motion when [pauseMotion] is true (e.g. active video playback).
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

    val motionActive = ambientMotion && !pauseMotion

    Box(modifier = modifier.fillMaxSize().background(CinemaBg)) {
        Crossfade(
            targetState = activePreset,
            animationSpec = tween(durationMillis = 1_400),
            label = "cinematic_bg_crossfade",
        ) { preset ->
            BackgroundPresetLayer(
                preset = preset,
                animateCamera = motionActive,
            )
        }

        if (motionActive) {
            AmbientLightAndBokehOverlay(
                glowColor = activePreset.glowColor,
                beamAlpha = activePreset.silverBeamAlpha,
            )
        }

        // Balanced edge vignette — keeps the big animated background vivid while protecting legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to CinemaBg.copy(alpha = (activePreset.scrimAlpha * 0.42f).coerceIn(0.18f, 0.48f)),
                        0.32f to CinemaBg.copy(alpha = (activePreset.scrimAlpha * 0.24f).coerceIn(0.12f, 0.34f)),
                        0.72f to CinemaBg.copy(alpha = (activePreset.scrimAlpha * 0.56f).coerceIn(0.32f, 0.64f)),
                        1f to CinemaBg.copy(alpha = 0.80f),
                    )
                )
        )
    }
}

@Composable
private fun BackgroundPresetLayer(
    preset: BackgroundPreset,
    animateCamera: Boolean,
) {
    val colorFilter = remember(preset.saturation) {
        if (preset.saturation >= 0.99f) null
        else {
            val matrix = ColorMatrix().apply { setToSaturation(preset.saturation) }
            ColorFilter.colorMatrix(matrix)
        }
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(preset.drawableRes) else null

    val transition = rememberInfiniteTransition(label = "ken_burns_camera")
    val cameraPhase = if (animateCamera) {
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22_000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kb_phase",
        )
        animated
    } else {
        0.5f
    }

    val scale = 1.06f + cameraPhase * 0.11f
    val panXFraction = (cameraPhase - 0.5f) * 0.045f
    val panYFraction = (sin(cameraPhase * PI).toFloat() - 0.5f) * 0.025f

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = preset.drawableRes,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            colorFilter = colorFilter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = size.width * panXFraction
                    translationY = size.height * panYFraction
                },
        )
        // Subtle color grade wash
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(preset.tintColor.copy(alpha = preset.tintColor.alpha * 0.72f))
        )
        // Directional cinema spotlight glow scaled dynamically with DrawScope size
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = when (preset.glowAlignment) {
                Alignment.TopStart -> Offset(w * 0.18f, h * 0.16f)
                Alignment.TopCenter -> Offset(w * 0.50f, h * 0.10f)
                Alignment.TopEnd -> Offset(w * 0.84f, h * 0.16f)
                Alignment.BottomStart -> Offset(w * 0.18f, h * 0.86f)
                Alignment.BottomCenter -> Offset(w * 0.50f, h * 0.90f)
                Alignment.BottomEnd -> Offset(w * 0.84f, h * 0.84f)
                else -> Offset(w * 0.80f, h * 0.20f)
            }
            val radius = maxOf(w, h) * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0f to preset.glowColor.copy(alpha = preset.glowColor.alpha * 1.15f),
                        0.5f to preset.glowColor.copy(alpha = preset.glowColor.alpha * 0.30f),
                        1f to Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

@Composable
private fun AmbientLightAndBokehOverlay(
    glowColor: Color,
    beamAlpha: Float,
) {
    val transition = rememberInfiniteTransition(label = "ambient_cinema_light")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambient_drift",
    )
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bokeh_clock",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)

        // Sweeping warm champagne-gold volumetric light orb
        val orb1 = Offset(w * (0.14f + 0.72f * drift), h * (0.14f + 0.10f * sin(clock)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CinemaGoldLight.copy(alpha = (beamAlpha * 1.1f).coerceAtMost(0.30f)),
                    glowColor.copy(alpha = (beamAlpha * 0.48f).coerceAtMost(0.18f)),
                    Color.Transparent,
                ),
                center = orb1,
                radius = minDim * 0.65f,
            ),
            radius = minDim * 0.65f,
            center = orb1,
        )

        // Counter-drifting silver cinema sheen
        val orb2 = Offset(w * (0.86f - 0.70f * drift), h * (0.72f - 0.08f * cos(clock)))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CinemaSilver.copy(alpha = (beamAlpha * 0.75f).coerceAtMost(0.22f)),
                    Color.Transparent,
                ),
                center = orb2,
                radius = minDim * 0.56f,
            ),
            radius = minDim * 0.56f,
            center = orb2,
        )

        // Subtle floating golden dust & bokeh orbs across the viewport
        AmbientBokeh.forEach { p ->
            val angle = clock * p.speed + p.phaseOffset
            val px = w * ((p.xSeed + 0.035f * sin(angle)).coerceIn(0f, 1f))
            val py = h * ((p.ySeed - 0.06f * (0.5f + 0.5f * cos(angle))).coerceIn(0f, 1f))
            val r = minDim * p.radiusFrac * (0.85f + 0.30f * sin(angle * 1.5f))
            val pulseAlpha = p.alpha * (0.55f + 0.45f * sin(angle + p.phaseOffset))
            val tint = if (p.isGold) CinemaGold else CinemaSilver
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tint.copy(alpha = pulseAlpha),
                        tint.copy(alpha = pulseAlpha * 0.2f),
                        Color.Transparent,
                    ),
                    center = Offset(px, py),
                    radius = r * 2.2f,
                ),
                radius = r * 2.2f,
                center = Offset(px, py),
            )
        }
    }
}
