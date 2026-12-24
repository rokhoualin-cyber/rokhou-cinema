package com.rokhou.cinema.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.WatchProgress
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.FilmPosterCard
import com.rokhou.cinema.ui.components.LiveEqualizer
import com.rokhou.cinema.ui.components.QualityBadge
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.components.SeriesPosterCard
import com.rokhou.cinema.ui.components.hueBrush
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: RokhouUiState,
    onPlayFilm: (Film) -> Unit,
    onOpenFilm: (Film) -> Unit,
    onOpenSeries: (SeriesItem) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onNavigate: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val heroFilms = remember { CatalogData.films.filter { it.localBackdropRes != null } }
    var heroIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.settings.backgroundRotation) {
        if (!state.settings.backgroundRotation) return@LaunchedEffect
        while (true) {
            delay(8_000)
            heroIndex = (heroIndex + 1) % heroFilms.size
        }
    }

    val featured = heroFilms[heroIndex]
    val livePreviewChannels = remember {
        CatalogData.channels.filter { !it.bouquetIds.contains("adult") }.take(10)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Cinematic Hero Banner
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .background(CinemaBg),
            ) {
                Crossfade(
                    targetState = featured,
                    animationSpec = tween(700),
                    label = "hero_crossfade",
                ) { current ->
                    val resId = current.localBackdropRes
                    val previewPainter = if (LocalInspectionMode.current && resId != null) {
                        painterResource(resId)
                    } else null
                    AsyncImage(
                        model = resId ?: current.backdrop,
                        contentDescription = current.title.get(state.lang),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // Vignette & bottom scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to CinemaBg.copy(alpha = 0.45f),
                                0.35f to Color.Transparent,
                                0.72f to CinemaBg.copy(alpha = 0.78f),
                                1f to CinemaBg,
                            )
                        )
                )
                // Hero Copy
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = CinemaBg.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = state.t("home.featured"),
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            color = CinemaBg.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(Icons.Filled.Star, null, tint = CinemaGold, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "%.1f".format(featured.rating),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CinemaIvory,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = "${featured.year} • ${featured.duration} ${state.t("common.min")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CinemaIvory.copy(alpha = 0.85f),
                        )
                    }
                    Text(
                        text = featured.title.get(state.lang),
                        style = MaterialTheme.typography.displayMedium,
                        color = CinemaIvory,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = featured.synopsis.get(state.lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinemaIvory.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onPlayFilm(featured) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("hero_play_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(state.t("common.play"), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onOpenFilm(featured) },
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("hero_details_button"),
                        ) {
                            Icon(Icons.Filled.Info, null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(state.t("common.details"), color = CinemaIvory)
                        }
                    }
                    // Hero pager indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        heroFilms.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .width(if (idx == heroIndex) 24.dp else 8.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (idx == heroIndex) CinemaGold else CinemaIvory.copy(alpha = 0.35f))
                                    .clickable { heroIndex = idx }
                            )
                        }
                    }
                }
            }
        }

        // Subscription Status Ribbon
        if (state.activeSubscription == null) {
            item(key = "sub_banner") {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onNavigate("subscriptions") }
                        .testTag("home_sub_banner"),
                    color = CinemaSecondary,
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Subscriptions,
                            contentDescription = null,
                            tint = CinemaGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = state.t("home.noSub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = CinemaIvory,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = state.t("common.add"),
                            style = MaterialTheme.typography.labelLarge,
                            color = CinemaGold,
                        )
                    }
                }
            }
        }

        // Continue Watching Rail
        if (state.history.isNotEmpty()) {
            item(key = "continue") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = state.t("home.continue"),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.history, key = { it.itemId }) { item ->
                            Surface(
                                modifier = Modifier
                                    .width(210.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onResumeProgress(item) },
                                color = CinemaSecondary,
                                border = BorderStroke(1.dp, CinemaBorder),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .background(hueBrush(item.hue)),
                                    ) {
                                        if (item.posterUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = item.posterUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(CinemaBg.copy(alpha = 0.35f))
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = CinemaGold,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(36.dp),
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { item.progressPercent },
                                        color = CinemaGold,
                                        trackColor = CinemaMuted,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp),
                                    )
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CinemaIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CinemaSubtext,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Channels Rail
        item(key = "live_rail") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = state.t("home.liveNow"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("live") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(livePreviewChannels, key = { it.id }) { ch ->
                        Surface(
                            modifier = Modifier
                                .width(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPlayChannel(ch) },
                            color = CinemaSecondary,
                            border = BorderStroke(1.dp, CinemaBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(hueBrush(ch.hue)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = CatalogData.channelInitials(ch.name),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CinemaIvory,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    QualityBadge(ch.quality)
                                }
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CinemaIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    LiveEqualizer(color = CinemaLiveRed, height = 10.dp)
                                    Text(
                                        text = "#${ch.number} • ${ch.countryCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CinemaSubtext,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Featured Films Rail
        item(key = "films_rail") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = state.t("home.films"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("films") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(CatalogData.films, key = { it.id }) { film ->
                        FilmPosterCard(
                            film = film,
                            lang = state.lang,
                            onClick = { onOpenFilm(film) },
                            modifier = Modifier.width(136.dp),
                        )
                    }
                }
            }
        }

        // Popular Series Rail
        item(key = "series_rail") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = state.t("home.series"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("series") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(CatalogData.series, key = { it.id }) { s ->
                        SeriesPosterCard(
                            series = s,
                            lang = state.lang,
                            onClick = { onOpenSeries(s) },
                            modifier = Modifier.width(136.dp),
                        )
                    }
                }
            }
        }

        // Kids Corner Rail
        item(key = "kids_rail") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = state.t("home.kids"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("kids") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(CatalogData.kidsFilms, key = { it.id }) { film ->
                        FilmPosterCard(
                            film = film,
                            lang = state.lang,
                            onClick = { onOpenFilm(film) },
                            modifier = Modifier.width(136.dp),
                        )
                    }
                }
            }
        }

        // Platforms Row
        item(key = "platforms") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = state.t("home.platforms"),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(CatalogData.platforms, key = { it.id }) { p ->
                        Surface(
                            color = CinemaSecondary,
                            border = BorderStroke(1.dp, CinemaBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.width(116.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(hueBrush(p.hue))
                                        .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = p.initials,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CinemaIvory,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CinemaIvory,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
