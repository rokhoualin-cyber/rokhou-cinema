package com.rokhou.cinema.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.WatchProgress
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.FilmPosterCard
import com.rokhou.cinema.ui.components.LiveEqualizer
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.components.SeriesPosterCard
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.components.hueBrush
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGlassStrong
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSubtext
import kotlinx.coroutines.delay

private data class QuickPortal(
    val route: String,
    val labelKey: String,
    val icon: ImageVector,
    val hue: Float,
)

private val QuickPortals = listOf(
    QuickPortal("live", "nav.live", Icons.Filled.LiveTv, 0f),
    QuickPortal("films", "nav.films", Icons.Filled.Movie, 40f),
    QuickPortal("series", "nav.series", Icons.Filled.Tv, 215f),
    QuickPortal("sport", "nav.sport", Icons.Filled.SportsSoccer, 145f),
    QuickPortal("music", "nav.music", Icons.Filled.MusicNote, 300f),
    QuickPortal("kids", "nav.kids", Icons.Filled.ChildCare, 32f),
    QuickPortal("search", "nav.search", Icons.Filled.Search, 200f),
    QuickPortal("subscriptions", "nav.subs", Icons.Filled.Subscriptions, 46f),
    QuickPortal("pair", "nav.pair", Icons.Filled.QrCode2, 260f),
)

@Composable
fun HomeScreen(
    state: RokhouUiState,
    onPlayFilm: (Film) -> Unit,
    onOpenFilm: (Film) -> Unit,
    onOpenSeries: (SeriesItem) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onNavigate: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val lang = state.lang
    val heroFilms = remember(state.displayFilms) {
        val local = state.displayFilms.filter { it.localBackdropRes != null }
        if (local.isNotEmpty()) local else state.displayFilms.take(5)
    }
    var heroIndex by remember(heroFilms.size) { mutableIntStateOf(0) }

    LaunchedEffect(state.settings.backgroundRotation, heroFilms.size) {
        if (!state.settings.backgroundRotation || heroFilms.size <= 1) return@LaunchedEffect
        while (true) {
            delay(8_500L)
            heroIndex = (heroIndex + 1) % heroFilms.size
        }
    }

    val featured = heroFilms.getOrNull(heroIndex % heroFilms.size.coerceAtLeast(1))
    val historyProgress = remember(state.history) {
        state.history.associateBy({ it.itemId }, { it.progressPercent })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 36.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        // Massive open cinematic stage letting the full-screen animated background dominate
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(470.dp),
            ) {
                if (featured != null) {
                    Crossfade(
                        targetState = featured,
                        animationSpec = tween(1_100),
                        label = "hero_crossfade",
                    ) { film ->
                        // Keep subtle blended art at top-center while letting animated background show through
                        val model = film.localBackdropRes ?: film.backdrop.ifBlank { film.poster.ifBlank { null } }
                        if (model != null) {
                            AsyncImage(
                                model = model,
                                contentDescription = film.title.get(lang),
                                contentScale = ContentScale.Crop,
                                alpha = 0.62f,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                // Soft feathered bottom transition — keeps giant animated background visible
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to CinemaBg.copy(alpha = 0.25f),
                                0.45f to Color.Transparent,
                                0.78f to CinemaBg.copy(alpha = 0.48f),
                                1f to Color.Transparent,
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (featured != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = CinemaGlassStrong,
                                border = BorderStroke(1.dp, CinemaGoldLight.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "%.1f".format(featured.rating),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CinemaIvory,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            val activeSub = state.activeSubscription
                            if (activeSub != null) {
                                Surface(
                                    color = CinemaGlass,
                                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .clickable { onNavigate("subscriptions") }
                                        .testTag("home_sub_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(CinemaGoldLight)
                                        )
                                        Text(
                                            text = activeSub.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CinemaIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "ROKHOU CINEMA  •  PRIVATE COLLECTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaGoldLight.copy(alpha = 0.88f),
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.2.sp,
                            maxLines = 1,
                        )
                        Text(
                            text = featured.title.get(lang),
                            style = MaterialTheme.typography.displayMedium,
                            color = CinemaIvory,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onPlayFilm(featured) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaGold,
                                    contentColor = CinemaOnGold,
                                ),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .cinemaFocusHighlight(RoundedCornerShape(999.dp))
                                    .testTag("hero_play_button"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(state.t("common.play"), fontWeight = FontWeight.ExtraBold)
                            }

                            Surface(
                                color = CinemaGlassStrong,
                                border = BorderStroke(1.dp, CinemaSilver.copy(alpha = 0.45f)),
                                shape = CircleShape,
                                modifier = Modifier
                                    .cinemaFocusHighlight(CircleShape)
                                    .testTag("hero_details_button"),
                            ) {
                                IconButton(onClick = { onOpenFilm(featured) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = state.t("common.details"),
                                        tint = CinemaIvory,
                                    )
                                }
                            }

                            if (state.activeSubscription == null) {
                                Surface(
                                    color = CinemaGlassStrong,
                                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .cinemaFocusHighlight(CircleShape)
                                        .testTag("home_sub_banner"),
                                ) {
                                    IconButton(onClick = { onNavigate("subscriptions") }) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = state.t("subs.add"),
                                            tint = CinemaGoldLight,
                                        )
                                    }
                                }
                            }
                        }

                        if (heroFilms.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                heroFilms.forEachIndexed { idx, _ ->
                                    val active = idx == (heroIndex % heroFilms.size)
                                    Box(
                                        modifier = Modifier
                                            .height(4.dp)
                                            .width(if (active) 28.dp else 8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (active) CinemaGoldLight else CinemaIvory.copy(alpha = 0.35f))
                                            .focusProperties { canFocus = false }
                                            .clickable { heroIndex = idx }
                                    )
                                }
                            }
                        }
                    } else {
                        // Clean open stage when active subscription has no VOD movies
                        Text(
                            text = state.activeSubscription?.name ?: state.t("app.name"),
                            style = MaterialTheme.typography.displayMedium,
                            color = CinemaIvory,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onNavigate(if (state.displayChannels.isNotEmpty()) "live" else "subscriptions") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaGold,
                                    contentColor = CinemaOnGold,
                                ),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .cinemaFocusHighlight(RoundedCornerShape(999.dp))
                                    .testTag("home_sub_banner"),
                            ) {
                                Icon(
                                    imageVector = if (state.displayChannels.isNotEmpty()) Icons.Filled.LiveTv else Icons.Filled.Add,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = state.t(if (state.displayChannels.isNotEmpty()) "nav.live" else "subs.add"),
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Minimal Icon-First Floating Portals
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(QuickPortals, key = { it.route }) { portal ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(66.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .cinemaFocusHighlight(RoundedCornerShape(16.dp))
                            .clickable { onNavigate(portal.route) }
                            .padding(vertical = 4.dp)
                            .testTag("quick_portal_${portal.route}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(CinemaGlassStrong)
                                .border(1.dp, CinemaGold.copy(alpha = 0.42f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = portal.icon,
                                contentDescription = state.t(portal.labelKey),
                                tint = CinemaGoldLight,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            text = state.t(portal.labelKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaIvory.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Continue Watching (visual-first cards)
        if (state.history.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = state.t("home.continue"),
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.history.take(10), key = { it.itemId }) { item ->
                            val shape = RoundedCornerShape(16.dp)
                            Box(
                                modifier = Modifier
                                    .width(216.dp)
                                    .height(124.dp)
                                    .clip(shape)
                                    .background(hueBrush(item.hue))
                                    .border(1.dp, CinemaBorder, shape)
                                    .cinemaFocusHighlight(shape)
                                    .clickable { onResumeProgress(item) }
                                    .testTag("continue_${item.itemId}"),
                            ) {
                                if (item.posterUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = item.posterUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, CinemaBg.copy(alpha = 0.88f))
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(CinemaGold.copy(alpha = 0.92f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = CinemaOnGold)
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CinemaIvory,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(CinemaMuted)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(item.progressPercent.coerceIn(0.05f, 1f))
                                                .height(3.dp)
                                                .background(Brush.horizontalGradient(listOf(CinemaGold, CinemaGoldLight)))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Channels Now rail (logo-first compact pills)
        if (state.displayChannels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = state.t("home.liveNow"),
                        actionLabel = state.t("home.seeAll"),
                        onAction = { onNavigate("live") },
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.displayChannels.take(16), key = { it.id }) { ch ->
                            val shape = RoundedCornerShape(16.dp)
                            Surface(
                                color = CinemaGlass,
                                border = BorderStroke(1.dp, CinemaBorder),
                                shape = shape,
                                modifier = Modifier
                                    .width(156.dp)
                                    .clip(shape)
                                    .cinemaFocusHighlight(shape)
                                    .clickable { onPlayChannel(ch) }
                                    .testTag("home_live_${ch.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(hueBrush(ch.hue)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!ch.logoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = ch.logoUrl,
                                                contentDescription = ch.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize().padding(4.dp),
                                            )
                                        } else {
                                            Text(
                                                text = CatalogData.channelInitials(ch.name),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = CinemaIvory,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CinemaIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        LiveEqualizer(color = CinemaLiveRed, height = 8.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Featured Films rail
        if (state.displayFilms.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = state.t("home.films"),
                        actionLabel = state.t("home.seeAll"),
                        onAction = { onNavigate("films") },
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.displayFilms.take(12), key = { it.id }) { film ->
                            FilmPosterCard(
                                film = film,
                                lang = lang,
                                progressPercent = historyProgress[film.id],
                                onClick = { onOpenFilm(film) },
                                modifier = Modifier.width(142.dp),
                            )
                        }
                    }
                }
            }
        }

        // Popular Series rail
        if (state.displaySeries.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = state.t("home.series"),
                        actionLabel = state.t("home.seeAll"),
                        onAction = { onNavigate("series") },
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.displaySeries.take(12), key = { it.id }) { s ->
                            SeriesPosterCard(
                                series = s,
                                lang = lang,
                                onClick = { onOpenSeries(s) },
                                modifier = Modifier.width(142.dp),
                            )
                        }
                    }
                }
            }
        }

        // Minimal Kids Corner (only when not on an active imported playlist)
        if (!state.isUsingImportedCatalog) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = state.t("home.kids"),
                        actionLabel = state.t("home.seeAll"),
                        onAction = { onNavigate("kids") },
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(CatalogData.kidsFilms, key = { it.id }) { film ->
                            FilmPosterCard(
                                film = film,
                                lang = lang,
                                onClick = { onOpenFilm(film) },
                                modifier = Modifier.width(136.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
