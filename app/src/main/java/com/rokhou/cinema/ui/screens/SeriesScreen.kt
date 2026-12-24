package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.SeriesPosterCard
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext

@Composable
fun SeriesScreen(
    state: RokhouUiState,
    onOpenSeries: (SeriesItem) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var query by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("ALL") }

    val allGenres = remember { CatalogData.series.flatMap { it.genreIds }.distinct() }
    val filtered = remember(query, selectedGenre) {
        CatalogData.series.filter { s ->
            val matchGenre = selectedGenre == "ALL" || s.genreIds.contains(selectedGenre)
            val matchQuery = query.isBlank() ||
                s.title.ar.contains(query, true) ||
                s.title.fr.contains(query, true) ||
                s.title.en.contains(query, true) ||
                s.creator.contains(query, true)
            matchGenre && matchQuery
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            CinemaHairlineHeader(
                title = state.t("nav.series"),
                subtitle = "${filtered.size} ${state.t("nav.series")}",
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(state.t("common.search"), color = CinemaSubtext) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = CinemaGold) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CinemaSecondary,
                    unfocusedContainerColor = CinemaSecondary,
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = CinemaBorder,
                    focusedTextColor = CinemaIvory,
                    unfocusedTextColor = CinemaIvory,
                ),
                modifier = Modifier
                    .fillMaxWidth()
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
                            containerColor = CinemaSecondary,
                            labelColor = CinemaIvory,
                        ),
                        border = BorderStroke(1.dp, if (selectedGenre == "ALL") CinemaGold else CinemaBorder),
                    )
                }
                items(allGenres, key = { it }) { gid ->
                    val label = CatalogData.genreLabels[gid]?.get(state.lang) ?: gid
                    FilterChip(
                        selected = selectedGenre == gid,
                        onClick = { selectedGenre = gid },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            containerColor = CinemaSecondary,
                            labelColor = CinemaIvory,
                        ),
                        border = BorderStroke(1.dp, if (selectedGenre == gid) CinemaGold else CinemaBorder),
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(state.t("common.noResults"), color = CinemaSubtext, style = MaterialTheme.typography.bodyLarge)
                }
            }
        } else {
            items(filtered, key = { it.id }) { s ->
                SeriesPosterCard(
                    series = s,
                    lang = state.lang,
                    onClick = { onOpenSeries(s) },
                )
            }
        }
    }
}
