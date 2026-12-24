package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.FilmPosterCard
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.theme.CinemaBg

@Composable
fun KidsScreen(
    state: RokhouUiState,
    onOpenFilm: (Film) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val kidsChannels = remember { CatalogData.channels.filter { it.bouquetIds.contains("kids") } }
    val filmRows = remember { CatalogData.kidsFilms.chunked(2) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.kids"),
                subtitle = state.t("kids.subtitle"),
            )
        }
        item {
            SectionHeader(title = state.t("kids.films"))
        }
        items(filmRows) { rowFilms ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowFilms.forEach { film ->
                    FilmPosterCard(
                        film = film,
                        lang = state.lang,
                        onClick = { onOpenFilm(film) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowFilms.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        item {
            Column {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = state.t("kids.channels"))
            }
        }
        items(kidsChannels, key = { it.id }) { ch ->
            ChannelRowCard(
                channel = ch,
                isFavorite = state.favorites.contains(ch.id),
                isLocked = false,
                onPlay = { onPlayChannel(ch) },
                onToggleFavorite = { onToggleFavorite(ch.id) },
            )
        }
    }
}
