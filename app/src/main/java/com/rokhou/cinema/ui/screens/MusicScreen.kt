package com.rokhou.cinema.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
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
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.LocalizedText
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.LiveEqualizer
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.components.hueBrush
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaSilver

private data class MusicMood(
    val id: String,
    val title: LocalizedText,
    val subtitle: LocalizedText,
    val hue: Float,
)

private val CuratedMusicMoods = listOf(
    MusicMood(
        id = "symphony",
        title = LocalizedText("أوركسترا الذهب", "Symphonie Or", "Golden Symphony"),
        subtitle = LocalizedText("مقطوعات كلاسيكية وسينمائية", "Classique & musiques de films", "Classical & cinema scores"),
        hue = 40f,
    ),
    MusicMood(
        id = "jazz",
        title = LocalizedText("جاز منتصف الليل", "Jazz de Minuit", "Midnight Jazz"),
        subtitle = LocalizedText("أمسية هادئة وإيقاعات مخملية", "Soirée feutrée & saxophone", "Velvet lounge & live brass"),
        hue = 330f,
    ),
    MusicMood(
        id = "oriental",
        title = LocalizedText("طرب وأصالة", "Nuit Orientale", "Oriental Nights"),
        subtitle = LocalizedText("عود ومقامات عربية أصيلة", "Oud et grandes voix", "Oud & timeless Arabic voices"),
        hue = 22f,
    ),
    MusicMood(
        id = "acoustic",
        title = LocalizedText("مسرح أكوستيك", "Scène Acoustique", "Acoustic Stage"),
        subtitle = LocalizedText("حفلات حية وأداء مباشر", "Concerts live & sessions", "Live concerts & sessions"),
        hue = 215f,
    ),
)

@Composable
fun MusicScreen(
    state: RokhouUiState,
    onPlayChannel: (Channel, List<Channel>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val lang = state.lang
    val musicChannels = remember(state.displayChannels) {
        val exact = state.displayChannels.filter { ch ->
            ch.bouquetIds.contains("music") ||
                ch.name.contains("music", true) ||
                ch.name.contains("melod", true) ||
                ch.name.contains("radio", true) ||
                ch.name.contains("concert", true) ||
                ch.name.contains("hits", true) ||
                (ch.groupTitle?.contains("music", true) == true) ||
                (ch.groupTitle?.contains("موسيقى", true) == true) ||
                (ch.groupTitle?.contains("musique", true) == true)
        }
        exact.ifEmpty { state.displayChannels.filter { it.bouquetIds.contains("entertainment") }.take(8) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("music_screen"),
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
                title = state.t("nav.music"),
                subtitle = state.t("music.subtitle"),
                trailing = {
                    Surface(
                        color = CinemaGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LiveEqualizer(color = CinemaGoldLight, height = 12.dp)
                            Text(
                                text = "${musicChannels.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CinemaGoldLight,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                },
            )
        }

        // Featured Concert Stage Hero Banner
        item {
            val leadChannel = musicChannels.firstOrNull()
            GlassPanel(
                shape = RoundedCornerShape(20.dp),
                borderColor = CinemaGold.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .cinemaFocusHighlight(RoundedCornerShape(20.dp))
                    .clickable(enabled = leadChannel != null) {
                        leadChannel?.let { onPlayChannel(it, musicChannels) }
                    }
                    .testTag("music_hero_card"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0x55D49E3B),
                                    Color(0x22C8D0DF),
                                    Color.Transparent,
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = CinemaGoldLight,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = state.t("common.live"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CinemaGoldLight,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = leadChannel?.name ?: state.t("nav.music"),
                                style = MaterialTheme.typography.headlineMedium,
                                color = CinemaIvory,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = state.t("music.subtitle"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CinemaSilver.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(CinemaGoldLight, CinemaGold)))
                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = state.t("common.play"),
                                tint = Color(0xFF14110A),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
        }

        // Curated Music Nights horizontal rail
        item {
            SectionHeader(title = state.t("music.collections"))
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(CuratedMusicMoods, key = { it.id }) { mood ->
                    val target = musicChannels.firstOrNull()
                    Surface(
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, CinemaBorder.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(196.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .cinemaFocusHighlight(RoundedCornerShape(16.dp))
                            .clickable(enabled = target != null) {
                                target?.let { onPlayChannel(it, musicChannels) }
                            }
                            .testTag("music_mood_${mood.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(hueBrush(mood.hue))
                                .padding(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .border(1.dp, CinemaGold.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = CinemaGoldLight,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = mood.title.get(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CinemaIvory,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = mood.subtitle.get(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaSilver.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Music Channels
        item {
            SectionHeader(title = state.t("music.liveNow"))
        }

        if (musicChannels.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = state.t("common.noResults"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinemaSilver,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(musicChannels, key = { it.id }) { ch ->
                ChannelRowCard(
                    channel = ch,
                    isFavorite = state.favorites.contains(ch.id),
                    isLocked = false,
                    nowLabelPrefix = state.t("live.nowPlaying"),
                    onPlay = { onPlayChannel(ch, musicChannels) },
                    onToggleFavorite = { onToggleFavorite(ch.id) },
                )
            }
        }
    }
}
