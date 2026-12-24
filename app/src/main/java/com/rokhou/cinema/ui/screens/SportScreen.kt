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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.MatchItem
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.LiveEqualizer
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext

@Composable
fun SportScreen(
    state: RokhouUiState,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val liveMatches = remember { CatalogData.matches.filter { it.isLive } }
    val upcomingMatches = remember { CatalogData.matches.filter { !it.isLive } }
    val sportChannels = remember { CatalogData.channels.filter { it.bouquetIds.contains("sport") } }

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
                title = state.t("nav.sport"),
                subtitle = state.t("sport.subtitle"),
            )
        }
        item {
            SectionHeader(title = state.t("sport.liveMatches"))
        }
        items(liveMatches, key = { it.id }) { match ->
            MatchScoreCard(match = match, state = state, onClick = {
                CatalogData.findChannel(match.channelId)?.let(onPlayChannel)
            })
        }
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(title = state.t("sport.upcomingMatches"))
        }
        items(upcomingMatches, key = { it.id }) { match ->
            MatchScoreCard(match = match, state = state, onClick = {
                CatalogData.findChannel(match.channelId)?.let(onPlayChannel)
            })
        }
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(title = state.t("sport.channels"))
        }
        items(sportChannels, key = { it.id }) { ch ->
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

@Composable
private fun MatchScoreCard(
    match: MatchItem,
    state: RokhouUiState,
    onClick: () -> Unit,
) {
    val ch = remember(match.channelId) { CatalogData.findChannel(match.channelId) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = CinemaSecondary,
        border = BorderStroke(1.dp, if (match.isLive) CinemaGold.copy(alpha = 0.55f) else CinemaBorder),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.SportsSoccer, null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                    Text(match.competition.get(state.lang), style = MaterialTheme.typography.labelLarge, color = CinemaSubtext)
                }
                if (match.isLive) {
                    Surface(
                        color = CinemaLiveRed.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, CinemaLiveRed),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            LiveEqualizer(color = CinemaLiveRed, height = 9.dp)
                            Text(state.t("common.live"), style = MaterialTheme.typography.labelSmall, color = CinemaIvory, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(match.kickoff, style = MaterialTheme.typography.labelLarge, color = CinemaGold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(match.home, style = MaterialTheme.typography.titleMedium, color = CinemaIvory, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                Surface(
                    color = CinemaMuted,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(horizontal = 10.dp),
                ) {
                    Text(
                        text = match.score ?: "VS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (match.isLive) CinemaGold else CinemaSubtext,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Text(match.away, style = MaterialTheme.typography.titleMedium, color = CinemaIvory, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
            if (ch != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${state.t("sport.watchMatch")}: ${ch.name}", style = MaterialTheme.typography.labelMedium, color = CinemaGold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.PlayArrow, null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
