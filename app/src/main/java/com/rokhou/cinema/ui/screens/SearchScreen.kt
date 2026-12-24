package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.FilmPosterCard
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.components.SeriesPosterCard
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSubtext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: RokhouUiState,
    onPlayChannel: (Channel, List<Channel>) -> Unit,
    onOpenFilm: (Film) -> Unit,
    onOpenSeries: (SeriesItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRecordSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    contentPadding: PaddingValues,
) {
    val lang = state.lang
    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val matchedChannels = remember(state.displayChannels, trimmed) {
        if (trimmed.isEmpty()) emptyList()
        else state.displayChannels.filter {
            it.name.contains(trimmed, true) ||
                it.countryCode.contains(trimmed, true) ||
                (it.groupTitle?.contains(trimmed, true) == true)
        }.take(20)
    }

    val matchedFilms = remember(state.displayFilms, trimmed, lang) {
        if (trimmed.isEmpty()) emptyList()
        else state.displayFilms.filter {
            it.title.get(lang).contains(trimmed, true) ||
                it.title.en.contains(trimmed, true) ||
                it.title.fr.contains(trimmed, true) ||
                it.director.contains(trimmed, true) ||
                (it.groupTitle?.contains(trimmed, true) == true)
        }.take(24)
    }

    val matchedSeries = remember(state.displaySeries, trimmed, lang) {
        if (trimmed.isEmpty()) emptyList()
        else state.displaySeries.filter {
            it.title.get(lang).contains(trimmed, true) ||
                it.title.en.contains(trimmed, true) ||
                it.title.fr.contains(trimmed, true) ||
                it.creator.contains(trimmed, true) ||
                (it.groupTitle?.contains(trimmed, true) == true)
        }.take(24)
    }

    val historyProgress = remember(state.history) {
        state.history.associateBy({ it.itemId }, { it.progressPercent })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("search_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.search"),
                subtitle = state.t("search.subtitle"),
            )
        }

        // TV-friendly Search Box (keyboard opens only on tap/OK)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = CinemaGlass,
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(state.t("common.search"), color = CinemaSilver.copy(alpha = 0.7f))
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = CinemaGoldLight)
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.testTag("search_clear_btn"),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = state.t("search.clear"), tint = CinemaSilver)
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (trimmed.length >= 2) onRecordSearch(trimmed)
                                keyboardController?.hide()
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaGold,
                            unfocusedBorderColor = CinemaBorder.copy(alpha = 0.4f),
                            focusedTextColor = CinemaIvory,
                            unfocusedTextColor = CinemaIvory,
                            cursorColor = CinemaGoldLight,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .cinemaFocusHighlight(RoundedCornerShape(16.dp))
                            .testTag("global_search_input"),
                    )
                }
                Text(
                    text = state.t("search.hintTv"),
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaSubtext,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }

        // Recent Search Chips
        if (state.recentSearches.isNotEmpty() && trimmed.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(18.dp))
                            Text(
                                text = state.t("search.recent"),
                                style = MaterialTheme.typography.titleMedium,
                                color = CinemaIvory,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        TextButton(
                            onClick = onClearRecentSearches,
                            modifier = Modifier.testTag("clear_recent_searches_btn"),
                        ) {
                            Text(state.t("search.clear"), color = CinemaGoldLight)
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.recentSearches.forEach { term ->
                            AssistChip(
                                onClick = { query = term },
                                label = { Text(term, color = CinemaIvory) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = CinemaGlass),
                                border = BorderStroke(1.dp, CinemaBorder),
                                modifier = Modifier
                                    .cinemaFocusHighlight(RoundedCornerShape(10.dp))
                                    .testTag("recent_search_$term"),
                            )
                        }
                    }
                }
            }
        }

        if (trimmed.isEmpty()) {
            // Browse highlights when query is empty
            item {
                SectionHeader(title = "${state.t("nav.films")} • ${state.displayFilms.size}")
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.displayFilms.take(8), key = { it.id }) { film ->
                        FilmPosterCard(
                            film = film,
                            lang = lang,
                            progressPercent = historyProgress[film.id],
                            onClick = { onOpenFilm(film) },
                            modifier = Modifier.width(136.dp),
                        )
                    }
                }
            }
            item {
                SectionHeader(title = "${state.t("nav.series")} • ${state.displaySeries.size}")
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.displaySeries.take(8), key = { it.id }) { s ->
                        SeriesPosterCard(
                            series = s,
                            lang = lang,
                            onClick = { onOpenSeries(s) },
                            modifier = Modifier.width(136.dp),
                        )
                    }
                }
            }
        } else {
            val total = matchedChannels.size + matchedFilms.size + matchedSeries.size
            if (total == 0) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(32.dp))
                            Text(
                                text = state.t("common.noResults"),
                                style = MaterialTheme.typography.titleMedium,
                                color = CinemaIvory,
                            )
                        }
                    }
                }
            }

            if (matchedChannels.isNotEmpty()) {
                item {
                    SectionHeader(title = "${state.t("nav.live")} (${matchedChannels.size})")
                }
                items(matchedChannels, key = { "ch_${it.id}" }) { ch ->
                    ChannelRowCard(
                        channel = ch,
                        isFavorite = state.favorites.contains(ch.id),
                        isLocked = false,
                        nowLabelPrefix = state.t("live.nowPlaying"),
                        onPlay = {
                            onRecordSearch(trimmed)
                            onPlayChannel(ch, matchedChannels)
                        },
                        onToggleFavorite = { onToggleFavorite(ch.id) },
                    )
                }
            }

            if (matchedFilms.isNotEmpty()) {
                item {
                    SectionHeader(title = "${state.t("nav.films")} (${matchedFilms.size})")
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(matchedFilms, key = { "film_${it.id}" }) { film ->
                            FilmPosterCard(
                                film = film,
                                lang = lang,
                                progressPercent = historyProgress[film.id],
                                onClick = {
                                    onRecordSearch(trimmed)
                                    onOpenFilm(film)
                                },
                                modifier = Modifier.width(142.dp),
                            )
                        }
                    }
                }
            }

            if (matchedSeries.isNotEmpty()) {
                item {
                    SectionHeader(title = "${state.t("nav.series")} (${matchedSeries.size})")
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(matchedSeries, key = { "ser_${it.id}" }) { s ->
                            SeriesPosterCard(
                                series = s,
                                lang = lang,
                                onClick = {
                                    onRecordSearch(trimmed)
                                    onOpenSeries(s)
                                },
                                modifier = Modifier.width(142.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
