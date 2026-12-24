package com.rokhou.cinema

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.ui.RokhouViewModel
import com.rokhou.cinema.ui.components.FilmDetailSheet
import com.rokhou.cinema.ui.components.PlayerOverlay
import com.rokhou.cinema.ui.components.SeriesDetailSheet
import com.rokhou.cinema.ui.screens.AboutScreen
import com.rokhou.cinema.ui.screens.FilmsScreen
import com.rokhou.cinema.ui.screens.HomeScreen
import com.rokhou.cinema.ui.screens.KidsScreen
import com.rokhou.cinema.ui.screens.LiveTvScreen
import com.rokhou.cinema.ui.screens.PairScreen
import com.rokhou.cinema.ui.screens.SeriesScreen
import com.rokhou.cinema.ui.screens.SettingsScreen
import com.rokhou.cinema.ui.screens.SplashScreen
import com.rokhou.cinema.ui.screens.SportScreen
import com.rokhou.cinema.ui.screens.SubscriptionsScreen
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext
import com.rokhou.cinema.ui.theme.RokhouCinemaTheme

private data class NavDestination(
    val route: String,
    val labelKey: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val PrimaryDestinations = listOf(
    NavDestination("home", "nav.home", Icons.Filled.Home, Icons.Outlined.Home),
    NavDestination("live", "nav.live", Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
    NavDestination("films", "nav.films", Icons.Filled.Movie, Icons.Outlined.Movie),
    NavDestination("series", "nav.series", Icons.Filled.Tv, Icons.Outlined.Tv),
)

private val SecondaryDestinations = listOf(
    NavDestination("sport", "nav.sport", Icons.Filled.SportsSoccer, Icons.Outlined.SportsSoccer),
    NavDestination("kids", "nav.kids", Icons.Filled.ChildCare, Icons.Outlined.ChildCare),
    NavDestination("subscriptions", "nav.subs", Icons.Filled.Subscriptions, Icons.Outlined.Subscriptions),
    NavDestination("pair", "nav.pair", Icons.Filled.QrCode2, Icons.Outlined.QrCode2),
    NavDestination("settings", "nav.settings", Icons.Filled.Settings, Icons.Outlined.Settings),
    NavDestination("about", "nav.about", Icons.Filled.Info, Icons.Outlined.Info),
)

private val AllDestinations = PrimaryDestinations + SecondaryDestinations

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val vm: RokhouViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()

            RokhouCinemaTheme(isRtl = state.lang.isRtl) {
                RokhouAppRoot(vm = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RokhouAppRoot(vm: RokhouViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentRoute by rememberSaveable { mutableStateOf("home") }
    var showMoreSheet by remember { mutableStateOf(false) }
    var detailFilm by remember { mutableStateOf<Film?>(null) }
    var detailSeries by remember { mutableStateOf<SeriesItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackMessage) {
        val msg = state.snackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnack()
    }

    if (currentRoute != "home" && state.activePlayback == null && !showSplash) {
        BackHandler { currentRoute = "home" }
    }

    Box(modifier = Modifier.fillMaxSize().background(CinemaBg)) {
        if (showSplash) {
            SplashScreen(
                appName = state.t("app.name"),
                tagline = state.t("app.tagline"),
                skipLabel = state.t("common.skip"),
                onFinished = { showSplash = false },
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = CinemaSecondary,
                            contentColor = CinemaIvory,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars),
                            header = {
                                Image(
                                    painter = painterResource(R.drawable.ic_launcher_art),
                                    contentDescription = "ROKHOU CINEMA",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .padding(vertical = 12.dp)
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            },
                        ) {
                            AllDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentRoute = dest.route },
                                    icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, state.t(dest.labelKey)) },
                                    label = { Text(state.t(dest.labelKey), maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CinemaOnGold,
                                        selectedTextColor = CinemaGold,
                                        indicatorColor = CinemaGold,
                                        unselectedIconColor = CinemaSubtext,
                                        unselectedTextColor = CinemaSubtext,
                                    ),
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = CinemaBg,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            if (currentRoute != "home") {
                                Surface(
                                    color = CinemaBg.copy(alpha = 0.94f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.statusBars),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Image(
                                                painter = painterResource(R.drawable.ic_launcher_art),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(RoundedCornerShape(6.dp)),
                                            )
                                            Text("ROKHOU CINEMA", style = MaterialTheme.typography.titleMedium, color = CinemaGold, fontWeight = FontWeight.Bold)
                                        }
                                        LanguageQuickSwitch(
                                            current = state.lang,
                                            onSelect = { vm.setLanguage(it) },
                                        )
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = CinemaSecondary,
                                    contentColor = CinemaIvory,
                                    windowInsets = WindowInsets.navigationBars,
                                ) {
                                    PrimaryDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentRoute = dest.route },
                                            icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, state.t(dest.labelKey)) },
                                            label = { Text(state.t(dest.labelKey), maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = CinemaOnGold,
                                                selectedTextColor = CinemaGold,
                                                indicatorColor = CinemaGold,
                                                unselectedIconColor = CinemaSubtext,
                                                unselectedTextColor = CinemaSubtext,
                                            ),
                                            modifier = Modifier.testTag("nav_tab_${dest.route}"),
                                        )
                                    }
                                    val moreSelected = SecondaryDestinations.any { it.route == currentRoute }
                                    NavigationBarItem(
                                        selected = moreSelected,
                                        onClick = { showMoreSheet = true },
                                        icon = { Icon(if (moreSelected) Icons.Filled.Menu else Icons.Outlined.Menu, state.t("nav.more")) },
                                        label = { Text(state.t("nav.more"), maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CinemaOnGold,
                                            selectedTextColor = CinemaGold,
                                            indicatorColor = CinemaGold,
                                            unselectedIconColor = CinemaSubtext,
                                            unselectedTextColor = CinemaSubtext,
                                        ),
                                        modifier = Modifier.testTag("nav_tab_more"),
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        val screenPadding = PaddingValues(
                            top = if (currentRoute == "home") 0.dp else innerPadding.calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding(),
                        )
                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = currentRoute,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "route_fade",
                            ) { route ->
                                when (route) {
                                    "home" -> HomeScreen(
                                        state = state,
                                        onPlayFilm = { vm.playFilm(it) },
                                        onOpenFilm = { detailFilm = it },
                                        onOpenSeries = { detailSeries = it },
                                        onPlayChannel = { vm.playChannel(it) },
                                        onResumeProgress = { vm.resumeProgress(it) },
                                        onNavigate = { currentRoute = it },
                                        contentPadding = screenPadding,
                                    )
                                    "live" -> LiveTvScreen(
                                        state = state,
                                        onPlayChannel = { vm.playChannel(it) },
                                        onToggleFavorite = { vm.toggleFavorite(it) },
                                        onVerifyPin = { vm.unlockParental(it) },
                                        contentPadding = screenPadding,
                                    )
                                    "films" -> FilmsScreen(
                                        state = state,
                                        onOpenFilm = { detailFilm = it },
                                        contentPadding = screenPadding,
                                    )
                                    "series" -> SeriesScreen(
                                        state = state,
                                        onOpenSeries = { detailSeries = it },
                                        contentPadding = screenPadding,
                                    )
                                    "sport" -> SportScreen(
                                        state = state,
                                        onPlayChannel = { vm.playChannel(it) },
                                        onToggleFavorite = { vm.toggleFavorite(it) },
                                        contentPadding = screenPadding,
                                    )
                                    "kids" -> KidsScreen(
                                        state = state,
                                        onOpenFilm = { detailFilm = it },
                                        onPlayChannel = { vm.playChannel(it) },
                                        onToggleFavorite = { vm.toggleFavorite(it) },
                                        contentPadding = screenPadding,
                                    )
                                    "subscriptions" -> SubscriptionsScreen(
                                        state = state,
                                        onSaveSubscription = { id, name, type, server, user, pass, m3u, mac, exp ->
                                            vm.upsertSubscription(id, name, type, server, user, pass, m3u, mac, exp)
                                        },
                                        onActivate = { vm.activateSubscription(it) },
                                        onDelete = { vm.deleteSubscription(it) },
                                        onRegeneratePairCode = { vm.regeneratePairingCode() },
                                        onOpenPairScreen = { currentRoute = "pair" },
                                        contentPadding = screenPadding,
                                    )
                                    "pair" -> PairScreen(
                                        state = state,
                                        onSubmitPairing = { name, type, server, user, pass, m3u, mac ->
                                            vm.upsertSubscription(
                                                id = null,
                                                name = name,
                                                type = type,
                                                serverUrl = server,
                                                username = user,
                                                password = pass,
                                                m3uUrl = m3u,
                                                macAddress = mac,
                                                expiresAt = "",
                                                activateImmediately = true,
                                            )
                                        },
                                        onDone = { currentRoute = "subscriptions" },
                                        contentPadding = screenPadding,
                                    )
                                    "settings" -> SettingsScreen(
                                        state = state,
                                        onSetLanguage = { vm.setLanguage(it) },
                                        onUpdateSettings = { vm.updateSettings(it) },
                                        onShowMessage = { vm.showSnack(it) },
                                        contentPadding = screenPadding,
                                    )
                                    "about" -> AboutScreen(
                                        state = state,
                                        contentPadding = screenPadding,
                                    )
                                }
                            }

                            // Floating brand & language chip on Home hero
                            if (currentRoute == "home") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Surface(
                                        color = CinemaBg.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.ic_launcher_art),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(5.dp)),
                                            )
                                            Text(
                                                text = "ROKHOU",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CinemaGold,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                    LanguageQuickSwitch(
                                        current = state.lang,
                                        onSelect = { vm.setLanguage(it) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // More menu bottom sheet (compact screens)
        if (showMoreSheet) {
            ModalBottomSheet(
                onDismissRequest = { showMoreSheet = false },
                containerColor = CinemaSecondary,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = state.t("app.name"),
                        style = MaterialTheme.typography.titleLarge,
                        color = CinemaGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    SecondaryDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        Surface(
                            color = if (selected) CinemaGold.copy(alpha = 0.16f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) CinemaGold.copy(alpha = 0.45f) else CinemaBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    currentRoute = dest.route
                                    showMoreSheet = false
                                }
                                .testTag("more_item_${dest.route}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = null,
                                    tint = if (selected) CinemaGold else CinemaIvory,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = state.t(dest.labelKey),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) CinemaGold else CinemaIvory,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detail Sheets
        detailFilm?.let { film ->
            FilmDetailSheet(
                film = film,
                state = state,
                onPlay = { vm.playFilm(it) },
                onDismiss = { detailFilm = null },
            )
        }
        detailSeries?.let { s ->
            SeriesDetailSheet(
                series = s,
                state = state,
                onPlayEpisode = { ser, seasonNum, ep -> vm.playEpisode(ser, seasonNum, ep) },
                onDismiss = { detailSeries = null },
            )
        }

        // Fullscreen Player Overlay
        state.activePlayback?.let { req ->
            PlayerOverlay(
                request = req,
                t = { state.t(it) },
                onProgressSave = { vm.saveProgress(req, it) },
                onClose = { vm.closePlayer() },
            )
        }
    }
}

@Composable
private fun LanguageQuickSwitch(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
) {
    Surface(
        color = CinemaBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, CinemaBorder),
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLanguage.entries.forEach { lang ->
                val active = lang == current
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) CinemaGold else Color.Transparent)
                        .clickable { onSelect(lang) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .testTag("quick_lang_${lang.code}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = lang.code.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active) CinemaOnGold else CinemaIvory,
                    )
                }
            }
        }
    }
}
