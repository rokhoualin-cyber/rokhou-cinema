package com.rokhou.cinema.ui.components

import android.view.KeyEvent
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
import androidx.compose.foundation.focusable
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.model.PlaybackRequest
import com.rokhou.cinema.ui.TvPlayerKeyAction
import com.rokhou.cinema.ui.TvRemoteController
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGlassStrong
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSubtext
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerOverlay(
    request: PlaybackRequest,
    settings: AppSettings,
    t: (String) -> String,
    onProgressSave: (Float) -> Unit,
    onZapChannel: (Int) -> Unit,
    onClose: () -> Unit,
    onUpdateAudioSubtitle: (audio: String, sub: String) -> Unit = { _, _ -> },
) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val rootFocus = remember { FocusRequester() }
    val playPauseFocus = remember { FocusRequester() }

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var activeAudioLang by remember(settings.audioLanguage) { mutableStateOf(settings.audioLanguage) }
    var activeSubLang by remember(settings.subtitleLanguage) { mutableStateOf(settings.subtitleLanguage) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var triedFallback by remember(request.id, retryNonce) { mutableStateOf(false) }
    val activeStreamUrl = remember(request.streamUrl, request.fallbackStreamUrl, triedFallback) {
        if (triedFallback && !request.fallbackStreamUrl.isNullOrBlank()) request.fallbackStreamUrl
        else request.streamUrl
    }
    var useExoPlayer by remember(request.id, activeStreamUrl, retryNonce) {
        mutableStateOf(!activeStreamUrl.isNullOrBlank())
    }
    var isBuffering by remember(request.id, activeStreamUrl, retryNonce) {
        mutableStateOf(!activeStreamUrl.isNullOrBlank())
    }
    var streamFallbackNotice by remember(request.id, retryNonce) { mutableStateOf(false) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var simulatedProgress by remember(request.id) { mutableFloatStateOf(0.10f) }
    var realPositionMs by remember(request.id) { mutableLongStateOf(0L) }
    var realDurationMs by remember(request.id) { mutableLongStateOf(0L) }

    BackHandler {
        onProgressSave(simulatedProgress)
        onClose()
    }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT,
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
        AspectRatioFrameLayout.RESIZE_MODE_FILL,
    )

    val exoPlayer = remember(request.id, activeStreamUrl, request.httpHeaders, useExoPlayer, retryNonce) {
        if (useExoPlayer && !activeStreamUrl.isNullOrBlank()) {
            val userAgent = request.httpHeaders["User-Agent"]
                ?: "ROKHOU-CINEMA/1.2.3 (Android TV; IPTV)"
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(userAgent)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(15_000)
                .apply {
                    if (request.httpHeaders.isNotEmpty()) {
                        setDefaultRequestProperties(request.httpHeaders)
                    }
                }
            val extractors = DefaultExtractorsFactory()
                .setConstantBitrateSeekingEnabled(true)
            val lowerUrl = activeStreamUrl.lowercase().substringBefore('?')
            val isTsStream = lowerUrl.endsWith(".ts")
            val isHlsStream = lowerUrl.endsWith(".m3u8")
            val mediaItemBuilder = MediaItem.Builder().setUri(activeStreamUrl)
            when {
                isTsStream -> mediaItemBuilder.setMimeType(MimeTypes.VIDEO_MP2T)
                isHlsStream -> mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            val mediaItem = mediaItemBuilder.build()
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory, extractors))
                .build()
                .apply {
                    val trackParams = trackSelectionParameters.buildUpon()
                        .setPreferredAudioLanguage(settings.audioLanguage)
                        .apply {
                            if (settings.subtitleLanguage == "off") {
                                setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            } else {
                                setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                setPreferredTextLanguage(settings.subtitleLanguage)
                            }
                            when (settings.quality.uppercase()) {
                                "SD" -> setMaxVideoSize(854, 480)
                                "HD" -> setMaxVideoSize(1280, 720)
                                "FHD" -> setMaxVideoSize(1920, 1080)
                                "4K" -> setMaxVideoSize(3840, 2160)
                                else -> clearVideoSizeConstraints()
                            }
                        }
                        .build()
                    trackSelectionParameters = trackParams
                    if (isTsStream) {
                        val tsSource = ProgressiveMediaSource.Factory(httpFactory, extractors)
                            .createMediaSource(mediaItem)
                        setMediaSource(tsSource)
                    } else {
                        setMediaItem(mediaItem)
                    }
                    prepare()
                    playWhenReady = true
                }
        } else null
    }

    // Properly pause/resume on app lifecycle changes (prevents background leak)
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer?.playWhenReady = false
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (isPlaying) exoPlayer?.playWhenReady = true
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                val fallback = request.fallbackStreamUrl
                if (!triedFallback && !fallback.isNullOrBlank() && fallback != activeStreamUrl) {
                    triedFallback = true
                    isBuffering = true
                } else {
                    streamFallbackNotice = true
                    useExoPlayer = false
                    isBuffering = false
                }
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

    LaunchedEffect(request.id, controlsVisible, showTracksDialog) {
        if (showTracksDialog) return@LaunchedEffect
        delay(60L)
        if (controlsVisible) {
            runCatching { playPauseFocus.requestFocus() }
        } else {
            runCatching { rootFocus.requestFocus() }
        }
    }

    // Sync real ExoPlayer timeline OR simulate timeline in preview mode
    LaunchedEffect(isPlaying, request.isLive, request.id, exoPlayer, useExoPlayer) {
        var tick = 0
        while (true) {
            delay(1_000)
            tick++
            if (useExoPlayer && exoPlayer != null) {
                val dur = exoPlayer.duration.takeIf { it > 0 } ?: 0L
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                realDurationMs = dur
                realPositionMs = pos
                if (!request.isLive && dur > 0L) {
                    val frac = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    simulatedProgress = frac
                    if (tick % 8 == 0) onProgressSave(frac)
                }
            } else if (!request.isLive && isPlaying) {
                simulatedProgress = (simulatedProgress + 0.006f).coerceAtMost(1f)
                if (tick % 8 == 0) onProgressSave(simulatedProgress)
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

    val canZap = request.isLive && request.channelList.size > 1

    fun seekVodBy(deltaMs: Long) {
        val player = exoPlayer
        if (player != null && realDurationMs > 0L) {
            val target = (player.currentPosition + deltaMs).coerceIn(0L, realDurationMs)
            player.seekTo(target)
            realPositionMs = target
            simulatedProgress = (target.toFloat() / realDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            val deltaFrac = if (deltaMs >= 0) 0.06f else -0.06f
            simulatedProgress = (simulatedProgress + deltaFrac).coerceIn(0f, 1f)
        }
        controlsVisible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (showTracksDialog || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (TvRemoteController.shouldIgnoreKeyRepeat(
                        event.nativeKeyEvent.keyCode,
                        event.nativeKeyEvent.repeatCount,
                    )
                ) {
                    return@onPreviewKeyEvent true
                }
                val action = TvRemoteController.resolvePlayerKeyAction(
                    keyCode = event.nativeKeyEvent.keyCode,
                    isLive = request.isLive,
                    canZap = canZap,
                    controlsVisible = controlsVisible,
                    remoteSensitivity = settings.remoteSensitivity,
                )
                when (action) {
                    TvPlayerKeyAction.PassThrough -> false
                    TvPlayerKeyAction.ConsumeNoOp -> true
                    TvPlayerKeyAction.ToggleControls -> {
                        controlsVisible = !controlsVisible
                        true
                    }
                    TvPlayerKeyAction.ShowControls -> {
                        controlsVisible = true
                        true
                    }
                    TvPlayerKeyAction.TogglePlayPause -> {
                        isPlaying = !isPlaying
                        controlsVisible = true
                        true
                    }
                    TvPlayerKeyAction.Play -> {
                        isPlaying = true
                        controlsVisible = true
                        true
                    }
                    TvPlayerKeyAction.Pause -> {
                        isPlaying = false
                        controlsVisible = true
                        true
                    }
                    TvPlayerKeyAction.StopAndClose, TvPlayerKeyAction.Close -> {
                        onProgressSave(simulatedProgress)
                        onClose()
                        true
                    }
                    TvPlayerKeyAction.ToggleMute -> {
                        isMuted = !isMuted
                        controlsVisible = true
                        true
                    }
                    TvPlayerKeyAction.ToggleTracks -> {
                        showTracksDialog = !showTracksDialog
                        controlsVisible = true
                        true
                    }
                    is TvPlayerKeyAction.ZapChannel -> {
                        onZapChannel(action.offset)
                        true
                    }
                    is TvPlayerKeyAction.SeekByMs -> {
                        seekVodBy(action.deltaMs)
                        true
                    }
                }
            }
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
                        isFocusable = false
                        isFocusableInTouchMode = false
                        player = exoPlayer
                        resizeMode = resizeModes[resizeModeIndex]
                    }
                },
                update = { view ->
                    view.player = exoPlayer
                    view.resizeMode = resizeModes[resizeModeIndex]
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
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
                    if (streamFallbackNotice && !request.streamUrl.isNullOrBlank()) {
                        Button(
                            onClick = { retryNonce++ },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("player_retry_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("player.retry"))
                        }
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
                                CinemaBg.copy(alpha = 0.92f),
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
                        if (request.isLive && request.posterUrl.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(hueBrush(request.hue))
                                    .border(1.dp, CinemaGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                AsyncImage(
                                    model = request.posterUrl,
                                    contentDescription = request.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                        }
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
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        QualityBadge(request.quality)
                        IconButton(
                            onClick = { showTracksDialog = true },
                            modifier = Modifier
                                .cinemaFocusHighlight(CircleShape)
                                .testTag("player_tracks_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Subtitles,
                                contentDescription = t("player.tracks"),
                                tint = CinemaIvory,
                            )
                        }
                        IconButton(
                            onClick = { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size },
                            modifier = Modifier
                                .cinemaFocusHighlight(CircleShape)
                                .testTag("player_aspect_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AspectRatio,
                                contentDescription = t("player.resize"),
                                tint = CinemaIvory,
                            )
                        }
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier
                                .cinemaFocusHighlight(CircleShape)
                                .testTag("player_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Mute",
                                tint = if (isMuted) CinemaGoldLight else CinemaIvory,
                            )
                        }
                        IconButton(
                            onClick = { controlsVisible = false },
                            modifier = Modifier
                                .cinemaFocusHighlight(CircleShape)
                                .testTag("player_fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = t("player.fullscreen"),
                                tint = CinemaSilver,
                            )
                        }
                    }
                }

                // Bottom glass playback console
                Surface(
                    color = CinemaGlassStrong,
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!request.isLive) {
                            Slider(
                                value = simulatedProgress,
                                onValueChange = { frac ->
                                    simulatedProgress = frac
                                    if (realDurationMs > 0L) {
                                        exoPlayer?.seekTo((frac * realDurationMs).toLong())
                                    }
                                },
                                onValueChangeFinished = { onProgressSave(simulatedProgress) },
                                colors = SliderDefaults.colors(
                                    thumbColor = CinemaGoldLight,
                                    activeTrackColor = CinemaGold,
                                    inactiveTrackColor = CinemaBorder,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (realDurationMs > 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(formatTime(realPositionMs), style = MaterialTheme.typography.labelSmall, color = CinemaSilver)
                                    Text(formatTime(realDurationMs), style = MaterialTheme.typography.labelSmall, color = CinemaSilver)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (canZap) {
                                IconButton(
                                    onClick = { onZapChannel(-1) },
                                    modifier = Modifier
                                        .cinemaFocusHighlight(CircleShape)
                                        .testTag("player_prev_channel_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = t("player.prevChannel"),
                                        tint = CinemaIvory,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Spacer(Modifier.width(18.dp))
                            } else if (!request.isLive) {
                                IconButton(
                                    onClick = {
                                        seekVodBy(-TvRemoteController.seekStepMs(settings.remoteSensitivity))
                                    },
                                    modifier = Modifier.cinemaFocusHighlight(CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay10,
                                        contentDescription = "-10s",
                                        tint = CinemaIvory,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Spacer(Modifier.width(22.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .focusRequester(playPauseFocus)
                                    .clip(CircleShape)
                                    .cinemaFocusHighlight(CircleShape)
                                    .background(Brush.linearGradient(listOf(CinemaGoldLight, CinemaGold)))
                                    .clickable { isPlaying = !isPlaying }
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = CinemaOnGold,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                            if (canZap) {
                                Spacer(Modifier.width(18.dp))
                                IconButton(
                                    onClick = { onZapChannel(1) },
                                    modifier = Modifier
                                        .cinemaFocusHighlight(CircleShape)
                                        .testTag("player_next_channel_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = t("player.nextChannel"),
                                        tint = CinemaIvory,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            } else if (!request.isLive) {
                                Spacer(Modifier.width(22.dp))
                                IconButton(
                                    onClick = {
                                        seekVodBy(TvRemoteController.seekStepMs(settings.remoteSensitivity))
                                    },
                                    modifier = Modifier.cinemaFocusHighlight(CircleShape),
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

        if (showTracksDialog) {
            AlertDialog(
                onDismissRequest = { showTracksDialog = false },
                containerColor = CinemaSecondary,
                title = { Text(t("player.tracks"), color = CinemaIvory) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(t("settings.audio"), color = CinemaSilver, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ar" to "AR", "fr" to "FR", "en" to "EN").forEach { (code, label) ->
                                FilterChip(
                                    selected = activeAudioLang == code,
                                    onClick = {
                                        activeAudioLang = code
                                        exoPlayer?.let { p ->
                                            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                                                .setPreferredAudioLanguage(code)
                                                .build()
                                        }
                                        onUpdateAudioSubtitle(code, activeSubLang)
                                    },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CinemaGold,
                                        selectedLabelColor = CinemaOnGold,
                                        containerColor = CinemaMuted,
                                        labelColor = CinemaIvory,
                                    ),
                                )
                            }
                        }
                        Text(t("settings.subtitles"), color = CinemaSilver, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("off" to "OFF", "ar" to "AR", "fr" to "FR", "en" to "EN").forEach { (code, label) ->
                                FilterChip(
                                    selected = activeSubLang == code,
                                    onClick = {
                                        activeSubLang = code
                                        exoPlayer?.let { p ->
                                            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                                                .apply {
                                                    if (code == "off") {
                                                        setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                    } else {
                                                        setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                        setPreferredTextLanguage(code)
                                                    }
                                                }
                                                .build()
                                        }
                                        onUpdateAudioSubtitle(activeAudioLang, code)
                                    },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CinemaGold,
                                        selectedLabelColor = CinemaOnGold,
                                        containerColor = CinemaMuted,
                                        labelColor = CinemaIvory,
                                    ),
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showTracksDialog = false }) {
                        Text(t("common.close"), color = CinemaGoldLight)
                    }
                },
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
