package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.SeriesPosterCard
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.components.hueBrush
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSilver

@Composable
fun SeriesScreen(
    state: RokhouUiState,
    onOpenSeries: (SeriesItem) -> Unit,
    contentPadding: PaddingValues,
) {
    val lang = state.lang
    val sourceSeries = state.displaySeries
    val importedMode = state.importedPlaylist?.series?.isNotEmpty() == true

    var query by remember { mutableStateOf("") }
    var selectedGenre by remember(importedMode) { mutableStateOf("ALL") }

    val availableCategories = remember(sourceSeries, importedMode) {
        if (importedMode) {
            sourceSeries.mapNotNull { it.groupTitle?.takeIf(String::isNotBlank) }.distinct().sorted()
        } else {
            sourceSeries.flatMap { it.genreIds }.distinct()
        }
    }

    val filtered = remember(sourceSeries, query, selectedGenre, state.favorites, lang, importedMode) {
        sourceSeries.filter { s ->
            val q = query.trim()
            val matchQuery = q.isEmpty() ||
                s.title.get(lang).contains(q, true) ||
                s.title.en.contains(q, true) ||
                s.creator.contains(q, true)
            val matchGenre = when {
                selectedGenre == "ALL" -> true
                selectedGenre == "FAV" -> state.favorites.contains(s.id)
                importedMode -> s.groupTitle == selectedGenre
                else -> s.genreIds.contains(selectedGenre)
            }
            matchQuery && matchGenre
        }
    }

    val featured = filtered.firstOrNull()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("series_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            CinemaHairlineHeader(
                title = state.t("nav.series"),
                trailing = {
                    Surface(
                        color = CinemaGlass,
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "${filtered.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CinemaGoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                },
            )
        }

        if (featured != null && query.isBlank()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val shape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp)
                        .clip(shape)
                        .background(hueBrush(featured.hue))
                        .cinemaFocusHighlight(shape)
                        .clickable { onOpenSeries(featured) }
                        .testTag("series_featured_banner"),
                ) {
                    if (featured.backdrop.isNotBlank()) {
                        AsyncImage(
                            model = featured.backdrop,
                            contentDescription = featured.title.get(lang),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CinemaBg.copy(alpha = 0.72f), CinemaBg.copy(alpha = 0.25f), Color.Transparent)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = CinemaSilver.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, CinemaSilver.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = state.t("series.featured"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaIvory,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Icon(Icons.Filled.Star, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(14.dp))
                            Text("%.1f".format(featured.rating), style = MaterialTheme.typography.labelMedium, color = CinemaIvory)
                        }
                        Text(
                            text = featured.title.get(lang),
                            style = MaterialTheme.typography.headlineSmall,
                            color = CinemaIvory,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Button(
                            onClick = { onOpenSeries(featured) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(state.t("common.details"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(state.t("common.search"), color = CinemaSilver.copy(alpha = 0.7f)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CinemaGoldLight) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = CinemaBorder,
                    focusedContainerColor = CinemaGlass,
                    unfocusedContainerColor = CinemaGlass,
                    focusedTextColor = CinemaIvory,
                    unfocusedTextColor = CinemaIvory,
                    cursorColor = CinemaGoldLight,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                    .testTag("series_search_input"),
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedGenre == "ALL",
                        onClick = { selectedGenre = "ALL" },
                        label = { Text(state.t("common.all")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            containerColor = CinemaGlass,
                            labelColor = CinemaIvory,
                        ),
                    )
                }
                item {
                    FilterChip(
                        selected = selectedGenre == "FAV",
                        onClick = { selectedGenre = "FAV" },
                        leadingIcon = { Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(state.t("common.favorites")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            selectedLeadingIconColor = CinemaOnGold,
                            containerColor = CinemaGlass,
                            labelColor = CinemaIvory,
                        ),
                    )
                }
                items(availableCategories, key = { it }) { cat ->
                    val label = if (importedMode) cat else CatalogData.genreLabels[cat]?.get(lang) ?: cat
                    FilterChip(
                        selected = selectedGenre == cat,
                        onClick = { selectedGenre = cat },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            containerColor = CinemaGlass,
                            labelColor = CinemaIvory,
                        ),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = state.t("common.noResults"),
                        color = CinemaSilver,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { s ->
                SeriesPosterCard(
                    series = s,
                    lang = lang,
                    onClick = { onOpenSeries(s) },
                )
            }
        }
    }
}
