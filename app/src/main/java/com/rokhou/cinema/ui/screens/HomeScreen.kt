package com.rokhou.cinema.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.model.WatchProgress
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.FilmPosterCard
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.LiveEqualizer
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.components.SeriesPosterCard
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.components.hueBrush
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGlass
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

    val featured = heroFilms[heroIndex % heroFilms.size.coerceAtLeast(1)]
    val historyProgress = remember(state.history) {
        state.history.associateBy({ it.itemId }, { it.progressPercent })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Dramatic transparent-bottom Hero Spotlight over dynamic HOME background
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
            ) {
                Crossfade(
                    targetState = featured,
                    animationSpec = tween(900),
                    label = "hero_crossfade",
                ) { film ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        val res = film.localBackdropRes
                        if (res != null) {
                            Image(
                                painter = painterResource(res),
                                contentDescription = film.title.get(lang),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else if (film.backdrop.isNotBlank()) {
                            AsyncImage(
                                model = film.backdrop,
                                contentDescription = film.title.get(lang),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(hueBrush(film.hue)))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to CinemaBg.copy(alpha = 0.58f),
                                0.35f to Color.Transparent,
                                0.68f to CinemaBg.copy(alpha = 0.78f),
                                1f to CinemaBg.copy(alpha = 0.92f),
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = CinemaGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, CinemaGoldLight.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = state.t("home.featured"),
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaGoldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            color = CinemaGlass,
                            border = BorderStroke(1.dp, CinemaSilver.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "%.1f".format(featured.rating),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaIvory,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Text(
                        text = featured.title.get(lang),
                        style = MaterialTheme.typography.displaySmall,
                        color = CinemaIvory,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = featured.synopsis.get(lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinemaSilver.copy(alpha = 0.92f),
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("hero_play_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(state.t("common.play"), fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onOpenFilm(featured) },
                            border = BorderStroke(1.dp, CinemaSilver.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("hero_details_button"),
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = CinemaIvory, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(state.t("common.details"), color = CinemaIvory)
                        }
                    }

                    // Carousel indicator pills
                    if (heroFilms.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            heroFilms.forEachIndexed { idx, _ ->
                                val active = idx == (heroIndex % heroFilms.size)
                                Box(
                                    modifier = Modifier
                                        .height(4.dp)
                                        .width(if (active) 26.dp else 8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) CinemaGoldLight else CinemaIvory.copy(alpha = 0.30f))
                                        .clickable { heroIndex = idx }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subscription Status Pill
        item {
            val activeSub = state.activeSubscription
            GlassPanel(
                shape = RoundedCornerShape(14.dp),
                borderColor = if (activeSub != null) CinemaGold.copy(alpha = 0.45f) else CinemaBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                    .clickable { onNavigate("subscriptions") }
                    .testTag("home_sub_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (activeSub != null) CinemaGoldLight else CinemaSubtext)
                        )
                        Text(
                            text = if (activeSub != null) {
                                "${state.t("home.syncBanner")} ${activeSub.name} • ${activeSub.type.label}"
                            } else {
                                state.t("home.noSub")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (activeSub != null) CinemaIvory else CinemaSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = state.t("subs.add"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CinemaGoldLight,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Luxury Quick Access Portals strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = state.t("home.quickAccess"),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(QuickPortals, key = { it.route }) { portal ->
                        Surface(
                            color = CinemaGlass,
                            border = BorderStroke(1.dp, CinemaBorder.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onNavigate(portal.route) }
                                .testTag("quick_portal_${portal.route}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(hueBrush(portal.hue))
                                        .border(1.dp, CinemaGold.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = portal.icon,
                                        contentDescription = null,
                                        tint = CinemaGoldLight,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = state.t(portal.labelKey),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CinemaIvory,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Continue Watching rail
        if (state.history.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = state.t("home.continue"),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.history.take(10), key = { it.itemId }) { item ->
                            val shape = RoundedCornerShape(14.dp)
                            Surface(
                                color = CinemaGlass,
                                border = BorderStroke(1.dp, CinemaBorder),
                                shape = shape,
                                modifier = Modifier
                                    .width(230.dp)
                                    .clip(shape)
                                    .cinemaFocusHighlight(shape)
                                    .clickable { onResumeProgress(item) }
                                    .testTag("continue_${item.itemId}"),
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp)
                                            .background(hueBrush(item.hue)),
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
                                                        listOf(Color.Transparent, CinemaBg.copy(alpha = 0.85f))
                                                    )
                                                )
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(CinemaGold.copy(alpha = 0.88f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = CinemaOnGold)
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CinemaIvory,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CinemaSilver.copy(alpha = 0.8f),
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
        }

        // Featured Films rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = state.t("home.films"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("films") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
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

        // Live Channels Now rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = state.t("home.liveNow"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("live") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.displayChannels.take(14), key = { it.id }) { ch ->
                        val shape = RoundedCornerShape(14.dp)
                        Surface(
                            color = CinemaGlass,
                            border = BorderStroke(1.dp, CinemaBorder),
                            shape = shape,
                            modifier = Modifier
                                .width(176.dp)
                                .clip(shape)
                                .cinemaFocusHighlight(shape)
                                .clickable { onPlayChannel(ch) }
                                .testTag("home_live_${ch.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(hueBrush(ch.hue))
                                        .border(1.dp, CinemaGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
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
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CinemaIvory,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CinemaIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        LiveEqualizer(color = CinemaLiveRed, height = 9.dp)
                                        Text(
                                            text = ch.quality,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CinemaGoldLight,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Popular Series rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = state.t("home.series"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("series") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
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

        // Kids Corner rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = state.t("home.kids"),
                    actionLabel = state.t("home.seeAll"),
                    onAction = { onNavigate("kids") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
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

        // Platforms showcase
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = state.t("home.platforms"),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(CatalogData.platforms, key = { it.id }) { brand ->
                        Surface(
                            color = CinemaGlass,
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                                .clickable {
                                    when (brand.id) {
                                        "p3" -> onNavigate("sport")
                                        "p4" -> onNavigate("kids")
                                        "p6" -> onNavigate("music")
                                        "p2" -> onNavigate("films")
                                        else -> onNavigate("live")
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(hueBrush(brand.hue)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = brand.initials,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CinemaIvory,
                                    )
                                }
                                Text(brand.name, style = MaterialTheme.typography.labelLarge, color = CinemaIvory)
                            }
                        }
                    }
                }
            }
        }
    }
}
