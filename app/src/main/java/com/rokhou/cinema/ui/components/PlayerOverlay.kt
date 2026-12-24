package com.rokhou.cinema.ui.components

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.rokhou.cinema.model.PlaybackRequest
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSubtext
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerOverlay(
    request: PlaybackRequest,
    t: (String) -> String,
    onProgressSave: (Float) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var useExoPlayer by remember(request.streamUrl) { mutableStateOf(!request.streamUrl.isNullOrBlank()) }
    var isBuffering by remember(request.streamUrl) { mutableStateOf(!request.streamUrl.isNullOrBlank()) }
    var streamFallbackNotice by remember { mutableStateOf(false) }
    var simulatedProgress by remember(request.id) { mutableFloatStateOf(0.12f) }

    val exoPlayer = remember(request.streamUrl, useExoPlayer) {
        if (useExoPlayer && !request.streamUrl.isNullOrBlank()) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(request.streamUrl))
                prepare()
                playWhenReady = true
            }
        } else null
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                streamFallbackNotice = true
                useExoPlayer = false
                isBuffering = false
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(isPlaying, isMuted, exoPlayer) {
        exoPlayer?.playWhenReady = isPlaying
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    // Simulated playback timer for catalog preview mode
    LaunchedEffect(isPlaying, request.isLive, request.id) {
        while (!request.isLive) {
            delay(1_000)
            if (isPlaying && !useExoPlayer) {
                simulatedProgress = (simulatedProgress + 0.008f).coerceAtMost(1f)
                if ((simulatedProgress * 100).toInt() % 5 == 0) {
                    onProgressSave(simulatedProgress)
                }
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ambient")
    val ambientAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(2_800, easing = LinearEasing), RepeatMode.Reverse),
        label = "ambient_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { controlsVisible = !controlsVisible },
    ) {
        if (useExoPlayer && exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Atmospheric cinema preview backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(hueBrush(request.hue)),
            ) {
                if (request.posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = request.posterUrl,
                        contentDescription = request.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.32f),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    CinemaGold.copy(alpha = 0.16f * ambientAlpha),
                                    CinemaBg.copy(alpha = 0.72f),
                                    CinemaBg,
                                ),
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (request.isLive) {
                        Surface(
                            color = CinemaLiveRed.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, CinemaLiveRed),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LiveEqualizer(color = CinemaLiveRed, height = 12.dp)
                                Text(
                                    text = t("player.liveBadge"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CinemaIvory,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else {
                        LiveEqualizer(color = if (isPlaying) CinemaGold else CinemaSubtext, height = 22.dp)
                    }
                    Text(
                        text = request.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = CinemaIvory,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = request.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CinemaGold,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        color = CinemaBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, CinemaBorder),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = if (streamFallbackNotice) t("player.streamError") else t("player.previewMode"),
                            style = MaterialTheme.typography.bodySmall,
                            color = CinemaSubtext,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        if (isBuffering) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(color = CinemaGold, strokeWidth = 2.5.dp)
                Text(t("player.connecting"), color = CinemaIvory, style = MaterialTheme.typography.bodyMedium)
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                CinemaBg.copy(alpha = 0.85f),
                                Color.Transparent,
                                CinemaBg.copy(alpha = 0.9f),
                            )
                        )
                    )
                    .safeDrawingPadding()
                    .padding(16.dp),
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(
                            onClick = {
                                onProgressSave(simulatedProgress)
                                onClose()
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CinemaMuted.copy(alpha = 0.8f))
                                .border(1.dp, CinemaBorder, CircleShape)
                                .testTag("player_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = t("common.close"),
                                tint = CinemaIvory,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = request.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = CinemaIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = request.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaSubtext,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QualityBadge(request.quality)
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier.testTag("player_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = "Mute",
                                tint = if (isMuted) CinemaGold else CinemaIvory,
                            )
                        }
                    }
                }

                // Bottom playback bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!request.isLive) {
                        Slider(
                            value = simulatedProgress,
                            onValueChange = { simulatedProgress = it },
                            onValueChangeFinished = { onProgressSave(simulatedProgress) },
                            colors = SliderDefaults.colors(
                                thumbColor = CinemaGold,
                                activeTrackColor = CinemaGold,
                                inactiveTrackColor = CinemaBorder,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!request.isLive) {
                            IconButton(
                                onClick = {
                                    exoPlayer?.seekTo(((exoPlayer.currentPosition) - 10_000).coerceAtLeast(0))
                                    simulatedProgress = (simulatedProgress - 0.08f).coerceAtLeast(0f)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = "-10s",
                                    tint = CinemaIvory,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(Modifier.width(20.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(CinemaGold)
                                .clickable { isPlaying = !isPlaying }
                                .testTag("player_play_pause_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = CinemaOnGold,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        if (!request.isLive) {
                            Spacer(Modifier.width(20.dp))
                            IconButton(
                                onClick = {
                                    exoPlayer?.seekTo((exoPlayer.currentPosition) + 10_000)
                                    simulatedProgress = (simulatedProgress + 0.08f).coerceAtMost(1f)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forward10,
                                    contentDescription = "+10s",
                                    tint = CinemaIvory,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
