package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.FilmPosterCard
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory

@Composable
fun KidsScreen(
    state: RokhouUiState,
    onOpenFilm: (Film) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val kidsChannels = remember(state.displayChannels) {
        val exact = state.displayChannels.filter { ch ->
            ch.bouquetIds.contains("kids") ||
                ch.name.contains("kids", true) ||
                ch.name.contains("cartoon", true) ||
                (ch.groupTitle?.contains("kids", true) == true) ||
                (ch.groupTitle?.contains("أطفال", true) == true)
        }
        exact.ifEmpty { CatalogData.channels.filter { it.bouquetIds.contains("kids") } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("kids_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.kids"),
                subtitle = state.t("kids.subtitle"),
                trailing = {
                    Surface(
                        color = CinemaGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, CinemaGoldLight.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.ChildCare, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(16.dp))
                            Text(state.t("profiles.kidsBadge"), style = MaterialTheme.typography.labelMedium, color = CinemaIvory, fontWeight = FontWeight.Bold)
                        }
                    }
                },
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = state.t("kids.films"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(CatalogData.kidsFilms, key = { it.id }) { film ->
                        FilmPosterCard(
                            film = film,
                            lang = state.lang,
                            onClick = { onOpenFilm(film) },
                            modifier = Modifier.width(146.dp),
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = state.t("kids.channels"))
        }

        items(kidsChannels, key = { it.id }) { ch ->
            ChannelRowCard(
                channel = ch,
                isFavorite = state.favorites.contains(ch.id),
                isLocked = false,
                nowLabelPrefix = state.t("live.nowPlaying"),
                onPlay = { onPlayChannel(ch) },
                onToggleFavorite = { onToggleFavorite(ch.id) },
            )
        }
    }
}
