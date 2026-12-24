package com.rokhou.cinema.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilmDetailSheet(
    film: Film,
    state: RokhouUiState,
    onPlay: (Film) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                AsyncImage(
                    model = resId ?: film.backdrop,
                    contentDescription = film.title.get(state.lang),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, CinemaSecondary)
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.Star, null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                        Text("%.1f".format(film.rating), color = CinemaGold, fontWeight = FontWeight.Bold)
                    }
                    Text("• ${film.year} • ${film.duration} ${state.t("common.min")}", color = CinemaSubtext, style = MaterialTheme.typography.bodyMedium)
                }
                Text(film.title.get(state.lang), style = MaterialTheme.typography.headlineLarge, color = CinemaIvory)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    film.genreIds.forEach { gid ->
                        Surface(
                            color = CinemaMuted,
                            border = BorderStroke(1.dp, CinemaBorder),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = CatalogData.genreLabels[gid]?.get(state.lang) ?: gid,
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaIvory,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Text(film.synopsis.get(state.lang), style = MaterialTheme.typography.bodyLarge, color = CinemaIvory.copy(alpha = 0.88f))
                Text("${state.t("common.director")}: ${film.director}", style = MaterialTheme.typography.bodyMedium, color = CinemaSubtext)
                Text("${state.t("common.cast")}: ${film.cast.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = CinemaSubtext)
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onPlay(film)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("film_detail_play_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Spacer(Modifier.width(8.dp))
                    Text(state.t("common.play"), fontWeight = FontWeight.Bold)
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
    onPlayEpisode: (SeriesItem, Int, Episode) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSeasonIdx by remember(series.id) { mutableIntStateOf(0) }
    val currentSeason = series.seasons.getOrNull(selectedSeasonIdx) ?: series.seasons.first()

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
                    AsyncImage(
                        model = series.backdrop,
                        contentDescription = series.title.get(state.lang),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, CinemaSecondary)))
                    )
                }
            }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Star, null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                        Text("%.1f".format(series.rating), color = CinemaGold, fontWeight = FontWeight.Bold)
                        Text("• ${series.year} • ${series.seasons.size} ${state.t("common.seasons")}", color = CinemaSubtext, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(series.title.get(state.lang), style = MaterialTheme.typography.headlineLarge, color = CinemaIvory)
                    Text(series.synopsis.get(state.lang), style = MaterialTheme.typography.bodyMedium, color = CinemaIvory.copy(alpha = 0.88f))
                    Text("${state.t("common.creator")}: ${series.creator}", style = MaterialTheme.typography.bodySmall, color = CinemaSubtext)
                }
            }
            item {
                LazyRow(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(series.seasons.indices.toList()) { idx ->
                        val s = series.seasons[idx]
                        FilterChip(
                            selected = idx == selectedSeasonIdx,
                            onClick = { selectedSeasonIdx = idx },
                            label = { Text("${state.t("common.season")} ${s.number}") },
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
            items(currentSeason.episodes, key = { it.id }) { ep ->
                Surface(
                    color = CinemaBg,
                    border = BorderStroke(1.dp, CinemaBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onPlayEpisode(series, currentSeason.number, ep)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(CinemaMuted, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${ep.number}", color = CinemaGold, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ep.title.get(state.lang), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                            Text("${ep.duration} ${state.t("common.min")}", style = MaterialTheme.typography.labelSmall, color = CinemaSubtext)
                        }
                        Icon(Icons.Filled.PlayArrow, null, tint = CinemaGold)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
