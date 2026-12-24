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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.MatchItem
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.LiveEqualizer
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaEmerald
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaSilver

@Composable
fun SportScreen(
    state: RokhouUiState,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val lang = state.lang
    val sportChannels = remember(state.displayChannels) {
        val exact = state.displayChannels.filter { ch ->
            ch.bouquetIds.contains("sport") ||
                ch.name.contains("sport", true) ||
                ch.name.contains("bein", true) ||
                ch.name.contains("arena", true) ||
                ch.name.contains("foot", true) ||
                (ch.groupTitle?.contains("sport", true) == true) ||
                (ch.groupTitle?.contains("رياض", true) == true)
        }
        exact.ifEmpty { CatalogData.channels.filter { it.bouquetIds.contains("sport") } }
    }
    val liveMatches = remember { CatalogData.matches.filter { it.isLive } }
    val upcomingMatches = remember { CatalogData.matches.filter { !it.isLive } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sport_screen"),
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
                title = state.t("nav.sport"),
                subtitle = state.t("sport.subtitle"),
                trailing = {
                    Surface(
                        color = CinemaEmerald.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, CinemaEmerald.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.SportsSoccer, contentDescription = null, tint = CinemaIvory, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${sportChannels.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CinemaIvory,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                },
            )
        }

        // Live Stadium Scoreboards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = state.t("sport.liveMatches"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(liveMatches, key = { it.id }) { match ->
                        MatchCard(
                            match = match,
                            lang = lang,
                            liveLabel = state.t("common.live"),
                            watchLabel = state.t("sport.watchMatch"),
                            onWatch = {
                                val ch = state.displayChannels.find { it.id == match.channelId }
                                    ?: CatalogData.findChannel(match.channelId)
                                    ?: sportChannels.firstOrNull()
                                if (ch != null) onPlayChannel(ch)
                            },
                        )
                    }
                }
            }
        }

        // Upcoming Matches
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = state.t("sport.upcomingMatches"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(upcomingMatches, key = { it.id }) { match ->
                        MatchCard(
                            match = match,
                            lang = lang,
                            liveLabel = state.t("common.upcoming"),
                            watchLabel = state.t("sport.watchMatch"),
                            onWatch = {
                                val ch = state.displayChannels.find { it.id == match.channelId }
                                    ?: CatalogData.findChannel(match.channelId)
                                    ?: sportChannels.firstOrNull()
                                if (ch != null) onPlayChannel(ch)
                            },
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = state.t("sport.channels"))
        }

        items(sportChannels, key = { it.id }) { ch ->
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

@Composable
private fun MatchCard(
    match: MatchItem,
    lang: com.rokhou.cinema.model.AppLanguage,
    liveLabel: String,
    watchLabel: String,
    onWatch: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val channelName = remember(match.channelId) {
        CatalogData.findChannel(match.channelId)?.name ?: "Sport TV"
    }
    GlassPanel(
        shape = shape,
        borderColor = if (match.isLive) CinemaEmerald.copy(alpha = 0.65f) else CinemaBorder,
        modifier = Modifier
            .width(270.dp)
            .clip(shape)
            .cinemaFocusHighlight(shape)
            .clickable(onClick = onWatch)
            .testTag("match_card_${match.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        if (match.isLive) listOf(Color(0x38155B3D), Color.Transparent)
                        else listOf(Color(0x28E8B44A), Color.Transparent)
                    )
                )
                .padding(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = match.competition.get(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = CinemaSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = if (match.isLive) CinemaLiveRed.copy(alpha = 0.25f) else CinemaGlass,
                        border = BorderStroke(1.dp, if (match.isLive) CinemaLiveRed.copy(alpha = 0.7f) else CinemaBorder),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (match.isLive) LiveEqualizer(color = CinemaLiveRed, height = 9.dp)
                            Text(
                                text = liveLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (match.isLive) Color(0xFFFF8D8D) else CinemaGoldLight,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = match.home,
                        style = MaterialTheme.typography.titleSmall,
                        color = CinemaIvory,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        Text(
                            text = match.score ?: match.kickoff,
                            style = MaterialTheme.typography.titleMedium,
                            color = CinemaGoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = match.away,
                        style = MaterialTheme.typography.titleSmall,
                        color = CinemaIvory,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(CinemaGold.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        text = "$watchLabel $channelName",
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaSilver.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}
