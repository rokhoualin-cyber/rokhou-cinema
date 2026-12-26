package com.rokhou.cinema.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Episode
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaCrimson
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSubtext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilmDetailSheet(
    film: Film,
    state: RokhouUiState,
    onRequestFilmDetails: (Film) -> Unit = {},
    onPlay: (Film) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(film.id) {
        onRequestFilmDetails(film)
    }
    val extra = state.loadedFilmDetails[film.id]
    val displayRating = extra?.rating?.takeIf { it > 0.0 } ?: film.rating
    val displayYear = extra?.year ?: film.year
    val displayDuration = extra?.durationMinutes ?: film.duration
    val displayPlot = extra?.plot?.takeIf { it.isNotBlank() } ?: film.synopsis.get(state.lang)
    val displayDirector = extra?.director?.takeIf { it.isNotBlank() } ?: film.director
    val displayCast = extra?.cast?.takeIf { it.isNotEmpty() } ?: film.cast
    val displayBackdrop = extra?.backdrop?.takeIf { it.isNotBlank() } ?: film.backdrop.ifBlank { film.poster }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isFav = state.favorites.contains(film.id)
    val progress = remember(state.history, film.id) {
        state.history.firstOrNull { it.itemId == film.id }?.progressPercent
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CinemaSecondary,
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(hueBrush(film.hue)),
            ) {
                val resId = film.localBackdropRes
                val previewPainter = if (LocalInspectionMode.current && resId != null) painterResource(resId) else null
                if (resId != null || displayBackdrop.isNotBlank()) {
                    AsyncImage(
                        model = resId ?: displayBackdrop,
                        contentDescription = film.title.get(state.lang),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to CinemaBg.copy(alpha = 0.2f),
                                0.65f to CinemaSecondary.copy(alpha = 0.6f),
                                1f to CinemaSecondary,
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, CinemaGoldLight.copy(alpha = 0.7f), Color.Transparent)
                            )
                        )
                )
                IconButton(
                    onClick = { onToggleFavorite(film.id) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .background(CinemaBg.copy(alpha = 0.65f), CircleShape)
                        .border(1.dp, CinemaGold.copy(alpha = 0.45f), CircleShape)
                        .cinemaFocusHighlight(CircleShape),
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = state.t("common.favorites"),
                        tint = if (isFav) CinemaGoldLight else CinemaIvory,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = CinemaGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Star, null, tint = CinemaGoldLight, modifier = Modifier.size(14.dp))
                            Text("%.1f".format(displayRating), color = CinemaGoldLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Text("$displayYear • $displayDuration ${state.t("common.min")}", color = CinemaSilver, style = MaterialTheme.typography.bodyMedium)
                }
                Text(film.title.get(state.lang), style = MaterialTheme.typography.displayMedium, color = CinemaIvory)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    film.genreIds.forEach { gid ->
                        Surface(
                            color = CinemaGlass,
                            border = BorderStroke(1.dp, CinemaSilver.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = CatalogData.genreLabels[gid]?.get(state.lang) ?: gid,
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaIvory,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (progress != null && progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = CinemaGoldLight,
                        trackColor = CinemaMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                }
                Text(displayPlot, style = MaterialTheme.typography.bodyLarge, color = CinemaIvory.copy(alpha = 0.90f))
                if (displayDirector.isNotBlank()) {
                    Text("${state.t("common.director")}: $displayDirector", style = MaterialTheme.typography.bodyMedium, color = CinemaSubtext)
                }
                if (displayCast.isNotEmpty()) {
                    Text("${state.t("common.cast")}: ${displayCast.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = CinemaSubtext)
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onPlay(film)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                        .testTag("film_detail_play_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (progress != null && progress > 0.05f) state.t("common.resume") else state.t("common.play"),
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailSheet(
    series: SeriesItem,
    state: RokhouUiState,
    onRequestEpisodes: (SeriesItem) -> Unit,
    onRetryEpisodes: (SeriesItem) -> Unit = {},
    onToggleFavorite: (String) -> Unit,
    onPlayEpisode: (SeriesItem, Int, Episode) -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(series.id) {
        onRequestEpisodes(series)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effectiveSeasons = series.seasons.ifEmpty { state.loadedSeriesSeasons[series.id].orEmpty() }
    val episodeError = state.seriesEpisodeErrors[series.id]
    val isLoading = state.loadingSeriesId == series.id && effectiveSeasons.isEmpty()
    val isFav = state.favorites.contains(series.id)
    var selectedSeasonIdx by remember(series.id) { mutableIntStateOf(0) }
    val safeIdx = selectedSeasonIdx.coerceIn(0, (effectiveSeasons.size - 1).coerceAtLeast(0))
    val currentSeason = effectiveSeasons.getOrNull(safeIdx)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CinemaSecondary,
        dragHandle = null,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(hueBrush(series.hue)),
                ) {
                    if (series.backdrop.isNotBlank() || series.poster.isNotBlank()) {
                        AsyncImage(
                            model = series.backdrop.ifBlank { series.poster },
                            contentDescription = series.title.get(state.lang),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to CinemaBg.copy(alpha = 0.2f),
                                    0.65f to CinemaSecondary.copy(alpha = 0.6f),
                                    1f to CinemaSecondary,
                                )
                            )
                    )
                    IconButton(
                        onClick = { onToggleFavorite(series.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .background(CinemaBg.copy(alpha = 0.65f), CircleShape)
                            .border(1.dp, CinemaSilver.copy(alpha = 0.45f), CircleShape)
                            .cinemaFocusHighlight(CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = state.t("common.favorites"),
                            tint = if (isFav) CinemaGoldLight else CinemaIvory,
                        )
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Star, null, tint = CinemaGoldLight, modifier = Modifier.size(16.dp))
                        Text("%.1f".format(series.rating), color = CinemaGoldLight, fontWeight = FontWeight.Bold)
                        val seasonCountLabel = if (effectiveSeasons.isNotEmpty()) " • ${effectiveSeasons.size} ${state.t("common.seasons")}" else ""
                        Text("• ${series.year}$seasonCountLabel", color = CinemaSilver, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(series.title.get(state.lang), style = MaterialTheme.typography.displayMedium, color = CinemaIvory)
                    Text(series.synopsis.get(state.lang), style = MaterialTheme.typography.bodyMedium, color = CinemaIvory.copy(alpha = 0.88f))
                    if (series.creator.isNotBlank()) {
                        Text("${state.t("common.creator")}: ${series.creator}", style = MaterialTheme.typography.bodySmall, color = CinemaSubtext)
                    }
                }
            }

            when {
                isLoading -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(color = CinemaGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(state.t("series.loadingEpisodes"), color = CinemaSilver)
                        }
                    }
                }
                currentSeason == null && !episodeError.isNullOrBlank() -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = episodeError,
                                color = CinemaCrimson,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            OutlinedButton(
                                onClick = { onRetryEpisodes(series) },
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .cinemaFocusHighlight(RoundedCornerShape(10.dp))
                                    .testTag("retry_episodes_btn"),
                            ) {
                                Text(state.t("series.retryEpisodes"), color = CinemaGoldLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                currentSeason == null -> {
                    item {
                        Text(
                            text = state.t("series.noEpisodes"),
                            color = CinemaSubtext,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                        )
                    }
                }
                else -> {
                    item {
                        LazyRow(
                            modifier = Modifier.padding(horizontal = 22.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(effectiveSeasons.indices.toList()) { idx ->
                                val s = effectiveSeasons[idx]
                                FilterChip(
                                    selected = idx == safeIdx,
                                    onClick = { selectedSeasonIdx = idx },
                                    label = { Text("${state.t("common.season")} ${s.number}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CinemaGold,
                                        selectedLabelColor = CinemaOnGold,
                                        containerColor = CinemaMuted,
                                        labelColor = CinemaIvory,
                                    ),
                                    modifier = Modifier.cinemaFocusHighlight(RoundedCornerShape(8.dp)),
                                )
                            }
                        }
                    }
                    items(currentSeason.episodes, key = { it.id }) { ep ->
                        val epProgress = remember(state.history, series.id, ep.id) {
                            state.history.firstOrNull { it.itemId == "${series.id}_${ep.id}" }?.progressPercent
                        }
                        Surface(
                            color = CinemaGlass,
                            border = BorderStroke(1.dp, CinemaBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                                .clickable {
                                    onDismiss()
                                    onPlayEpisode(series, currentSeason.number, ep)
                                },
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(
                                                Brush.linearGradient(listOf(CinemaGold.copy(alpha = 0.22f), CinemaMuted)),
                                                RoundedCornerShape(10.dp),
                                            )
                                            .border(1.dp, CinemaGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("${ep.number}", color = CinemaGoldLight, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ep.title.get(state.lang), style = MaterialTheme.typography.titleSmall, color = CinemaIvory, fontWeight = FontWeight.SemiBold)
                                        Text("${ep.duration} ${state.t("common.min")}", style = MaterialTheme.typography.labelSmall, color = CinemaSilver.copy(alpha = 0.8f))
                                    }
                                    Icon(Icons.Filled.PlayArrow, null, tint = CinemaGoldLight)
                                }
                                if (epProgress != null && epProgress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { epProgress },
                                        color = CinemaGoldLight,
                                        trackColor = CinemaMuted,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(26.dp)) }
        }
    }
}
