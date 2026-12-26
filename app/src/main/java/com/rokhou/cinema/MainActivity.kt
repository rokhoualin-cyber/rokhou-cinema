package com.rokhou.cinema

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.BackgroundSection
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.ui.RokhouViewModel
import com.rokhou.cinema.ui.TvGlobalShortcut
import com.rokhou.cinema.ui.TvRemoteController
import com.rokhou.cinema.ui.components.CinematicBackgroundHost
import com.rokhou.cinema.ui.components.FilmDetailSheet
import com.rokhou.cinema.ui.components.PlayerOverlay
import com.rokhou.cinema.ui.components.ProfileAvatarBadge
import com.rokhou.cinema.ui.components.SeriesDetailSheet
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.screens.AboutScreen
import com.rokhou.cinema.ui.screens.FilmsScreen
import com.rokhou.cinema.ui.screens.HomeScreen
import com.rokhou.cinema.ui.screens.KidsScreen
import com.rokhou.cinema.ui.screens.LiveTvScreen
import com.rokhou.cinema.ui.screens.MusicScreen
import com.rokhou.cinema.ui.screens.PairScreen
import com.rokhou.cinema.ui.screens.SearchScreen
import com.rokhou.cinema.ui.screens.SeriesScreen
import com.rokhou.cinema.ui.screens.SettingsScreen
import com.rokhou.cinema.ui.screens.SplashScreen
import com.rokhou.cinema.ui.screens.SportScreen
import com.rokhou.cinema.ui.screens.SubscriptionsScreen
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGlassStrong
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSilver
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
    NavDestination("music", "nav.music", Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    NavDestination("kids", "nav.kids", Icons.Filled.ChildCare, Icons.Outlined.ChildCare),
    NavDestination("search", "nav.search", Icons.Filled.Search, Icons.Outlined.Search),
    NavDestination("subscriptions", "nav.subs", Icons.Filled.Subscriptions, Icons.Outlined.Subscriptions),
    NavDestination("pair", "nav.pair", Icons.Filled.QrCode2, Icons.Outlined.QrCode2),
    NavDestination("settings", "nav.settings", Icons.Filled.Settings, Icons.Outlined.Settings),
    NavDestination("about", "nav.about", Icons.Filled.Info, Icons.Outlined.Info),
)

private val AllDestinations = PrimaryDestinations + SecondaryDestinations

class MainActivity : ComponentActivity() {
    private var incomingPairCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        extractPairingCode(intent)
        setContent {
            val vm: RokhouViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()

            RokhouCinemaTheme(isRtl = state.lang.isRtl) {
                RokhouAppRoot(
                    vm = vm,
                    incomingPairCode = incomingPairCode,
                    onConsumePairCode = { incomingPairCode = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractPairingCode(intent)
    }

    private fun extractPairingCode(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme.equals("rokhou", true) && data.host.equals("pair", true)) {
            val code = data.lastPathSegment ?: data.toString()
            if (code.isNotBlank()) incomingPairCode = code
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RokhouAppRoot(
    vm: RokhouViewModel,
    incomingPairCode: String? = null,
    onConsumePairCode: () -> Unit = {},
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentRoute by rememberSaveable { mutableStateOf("home") }
    var routeStack by rememberSaveable { mutableStateOf(listOf<String>()) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var detailFilm by remember { mutableStateOf<Film?>(null) }
    var detailSeries by remember { mutableStateOf<SeriesItem?>(null) }
    var hasRequestedInitialFocus by rememberSaveable { mutableStateOf(false) }
    var pendingRailFocusRestore by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val navigateTo: (String) -> Unit = { destination ->
        if (destination == "home") {
            routeStack = emptyList()
            currentRoute = "home"
        } else if (destination != currentRoute) {
            routeStack = if (routeStack.lastOrNull() == currentRoute) routeStack else routeStack + currentRoute
            currentRoute = destination
        }
    }

    val navigateBack: () -> Unit = {
        if (routeStack.isNotEmpty()) {
            val previous = routeStack.last()
            routeStack = routeStack.dropLast(1)
            currentRoute = previous
        } else {
            currentRoute = "home"
        }
        pendingRailFocusRestore = true
    }

    LaunchedEffect(incomingPairCode) {
        val raw = incomingPairCode ?: return@LaunchedEffect
        vm.applyIncomingPairingCode(raw)
        showSplash = false
        navigateTo("pair")
        onConsumePairCode()
    }

    LaunchedEffect(state.snackMessage) {
        val msg = state.snackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnack()
    }

    val hasDismissibleOverlayOrBack =
        detailFilm != null ||
            detailSeries != null ||
            showProfileDialog ||
            showMoreSheet ||
            routeStack.isNotEmpty() ||
            currentRoute != "home"

    if (!showSplash && state.activePlayback == null && hasDismissibleOverlayOrBack) {
        BackHandler {
            when {
                detailFilm != null -> detailFilm = null
                detailSeries != null -> detailSeries = null
                showProfileDialog -> showProfileDialog = false
                showMoreSheet -> showMoreSheet = false
                else -> navigateBack()
            }
        }
    }

    val activeBgSection = remember(currentRoute) { BackgroundSection.forRoute(currentRoute) }
    val manualPresetId = state.settings.selectedBackgrounds[activeBgSection.name]
    val railFocusMap = remember {
        AllDestinations.associate { it.route to FocusRequester() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || showSplash || state.activePlayback != null) {
                    return@onPreviewKeyEvent false
                }
                if (TvRemoteController.shouldIgnoreKeyRepeat(
                        event.nativeKeyEvent.keyCode,
                        event.nativeKeyEvent.repeatCount,
                    )
                ) {
                    return@onPreviewKeyEvent true
                }
                when (TvRemoteController.resolveGlobalShortcut(event.nativeKeyEvent.keyCode)) {
                    TvGlobalShortcut.OPEN_SEARCH -> {
                        navigateTo("search")
                        true
                    }
                    TvGlobalShortcut.OPEN_LIVE -> {
                        navigateTo("live")
                        true
                    }
                    TvGlobalShortcut.OPEN_MENU -> {
                        showMoreSheet = true
                        true
                    }
                    TvGlobalShortcut.NONE -> false
                }
            },
    ) {
        // Dynamic 7-theme, 35-preset cinematic background system behind ALL screens
        if (!showSplash) {
            CinematicBackgroundHost(
                section = activeBgSection,
                manualPresetId = manualPresetId,
                autoRotate = state.settings.backgroundRotation,
                ambientMotion = state.settings.ambientMotion,
                pauseMotion = state.activePlayback != null || showSplash,
            )
        }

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
                        Surface(
                            color = CinemaGlassStrong,
                            border = BorderStroke(1.dp, CinemaBorder.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            NavigationRail(
                                containerColor = Color.Transparent,
                                contentColor = CinemaIvory,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .focusGroup()
                                    .verticalScroll(rememberScrollState())
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .windowInsetsPadding(WindowInsets.navigationBars),
                                header = {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(vertical = 10.dp),
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_launcher_art),
                                            contentDescription = "ROKHOU CINEMA",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, CinemaGoldLight.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .cinemaFocusHighlight(RoundedCornerShape(999.dp))
                                                .clickable { showProfileDialog = true }
                                                .testTag("rail_profile_btn"),
                                        ) {
                                            ProfileAvatarBadge(profile = state.activeProfile, size = 34.dp, selected = true)
                                        }
                                    }
                                },
                            ) {
                                AllDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, state.t(dest.labelKey)) },
                                        label = { Text(state.t(dest.labelKey), maxLines = 1) },
                                        alwaysShowLabel = false,
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = CinemaOnGold,
                                            selectedTextColor = CinemaGoldLight,
                                            indicatorColor = CinemaGold,
                                            unselectedIconColor = CinemaSilver.copy(alpha = 0.85f),
                                            unselectedTextColor = CinemaSilver.copy(alpha = 0.85f),
                                        ),
                                        modifier = Modifier
                                            .then(railFocusMap[dest.route]?.let { Modifier.focusRequester(it) } ?: Modifier)
                                            .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                                            .testTag("rail_tab_${dest.route}"),
                                    )
                                }
                            }
                            LaunchedEffect(showSplash, currentRoute, pendingRailFocusRestore) {
                                if (!showSplash && !hasRequestedInitialFocus) {
                                    hasRequestedInitialFocus = true
                                    runCatching { railFocusMap[currentRoute]?.requestFocus() }
                                } else if (!showSplash && pendingRailFocusRestore) {
                                    pendingRailFocusRestore = false
                                    runCatching { railFocusMap[currentRoute]?.requestFocus() }
                                }
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            if (currentRoute != "home") {
                                Surface(
                                    color = CinemaGlass,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.statusBars),
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .cinemaFocusHighlight(RoundedCornerShape(10.dp))
                                                    .clickable { navigateTo("home") }
                                                    .padding(4.dp),
                                            ) {
                                                Image(
                                                    painter = painterResource(R.drawable.ic_launcher_art),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .border(1.dp, CinemaGold.copy(alpha = 0.55f), RoundedCornerShape(7.dp)),
                                                )
                                                Text(
                                                    text = "ROKHOU CINEMA",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = CinemaGoldLight,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                IconButton(
                                                    onClick = { navigateTo("search") },
                                                    modifier = Modifier.testTag("topbar_search_btn"),
                                                ) {
                                                    Icon(Icons.Filled.Search, contentDescription = state.t("nav.search"), tint = CinemaIvory)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .cinemaFocusHighlight(RoundedCornerShape(999.dp))
                                                        .clickable { showProfileDialog = true }
                                                        .padding(2.dp)
                                                        .testTag("topbar_profile_btn"),
                                                ) {
                                                    ProfileAvatarBadge(profile = state.activeProfile, size = 30.dp, selected = true)
                                                }
                                                LanguageQuickSwitch(
                                                    current = state.lang,
                                                    onSelect = { vm.setLanguage(it) },
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color.Transparent, CinemaGold.copy(alpha = 0.45f), CinemaSilver.copy(alpha = 0.35f), Color.Transparent)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                Surface(
                                    color = CinemaGlassStrong,
                                    border = BorderStroke(1.dp, CinemaBorder.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                                ) {
                                    NavigationBar(
                                        containerColor = Color.Transparent,
                                        contentColor = CinemaIvory,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        PrimaryDestinations.forEach { dest ->
                                            val selected = currentRoute == dest.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTo(dest.route) },
                                                icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, state.t(dest.labelKey)) },
                                                label = { Text(state.t(dest.labelKey), maxLines = 1) },
                                                alwaysShowLabel = false,
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = CinemaOnGold,
                                                    selectedTextColor = CinemaGoldLight,
                                                    indicatorColor = CinemaGold,
                                                    unselectedIconColor = CinemaSilver.copy(alpha = 0.85f),
                                                    unselectedTextColor = CinemaSilver.copy(alpha = 0.85f),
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
                                            alwaysShowLabel = false,
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = CinemaOnGold,
                                                selectedTextColor = CinemaGoldLight,
                                                indicatorColor = CinemaGold,
                                                unselectedIconColor = CinemaSilver.copy(alpha = 0.85f),
                                                unselectedTextColor = CinemaSilver.copy(alpha = 0.85f),
                                            ),
                                            modifier = Modifier.testTag("nav_tab_more"),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        val screenPadding = PaddingValues(
                            top = if (currentRoute == "home") 0.dp else innerPadding.calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding(),
                        )
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (currentRoute) {
                                "home" -> HomeScreen(
                                    state = state,
                                    onPlayFilm = { vm.playFilm(it) },
                                    onOpenFilm = { detailFilm = it },
                                    onOpenSeries = { detailSeries = it },
                                    onPlayChannel = { vm.playChannel(it) },
                                    onResumeProgress = { vm.resumeProgress(it) },
                                    onNavigate = { navigateTo(it) },
                                    contentPadding = screenPadding,
                                )
                                "live" -> LiveTvScreen(
                                    state = state,
                                    onPlayChannel = { ch, list -> vm.playChannel(ch, list) },
                                    onToggleFavorite = { vm.toggleFavorite(it) },
                                    onVerifyPin = { vm.unlockParental(it) },
                                    onLockParental = { vm.lockParental() },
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
                                "music" -> MusicScreen(
                                    state = state,
                                    onPlayChannel = { ch, list -> vm.playChannel(ch, list) },
                                    onToggleFavorite = { vm.toggleFavorite(it) },
                                    contentPadding = screenPadding,
                                )
                                "search" -> SearchScreen(
                                    state = state,
                                    onPlayChannel = { ch, list -> vm.playChannel(ch, list) },
                                    onOpenFilm = { detailFilm = it },
                                    onOpenSeries = { detailSeries = it },
                                    onToggleFavorite = { vm.toggleFavorite(it) },
                                    onRecordSearch = { vm.recordSearch(it) },
                                    onClearRecentSearches = { vm.clearRecentSearches() },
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
                                    onSync = { vm.syncSubscription(it) },
                                    onTestConnection = { vm.testConnection(it) },
                                    onActivate = { vm.activateSubscription(it) },
                                    onDelete = { vm.deleteSubscription(it) },
                                    onRestoreDefault = { vm.restoreDefaultSubscription() },
                                    onRegeneratePairCode = { vm.regeneratePairingCode() },
                                    onOpenPairScreen = { navigateTo("pair") },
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
                                    onDone = { navigateTo("subscriptions") },
                                    contentPadding = screenPadding,
                                )
                                "settings" -> SettingsScreen(
                                    state = state,
                                    onSetLanguage = { vm.setLanguage(it) },
                                    onUpdateSettings = { vm.updateSettings(it) },
                                    onSelectBackground = { sec, id -> vm.selectBackground(sec, id) },
                                    onAddProfile = { n, h, k -> vm.addProfile(n, h, k) },
                                    onSwitchProfile = { vm.switchProfile(it) },
                                    onDeleteProfile = { vm.deleteProfile(it) },
                                    onShowMessage = { vm.showSnack(it) },
                                    contentPadding = screenPadding,
                                )
                                "about" -> AboutScreen(
                                    state = state,
                                    contentPadding = screenPadding,
                                )
                            }

                            // Floating glass header on Home hero
                            if (currentRoute == "home") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Surface(
                                        color = CinemaGlassStrong,
                                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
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
                                                color = CinemaGoldLight,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        IconButton(
                                            onClick = { navigateTo("search") },
                                            modifier = Modifier.testTag("home_search_btn"),
                                        ) {
                                            Icon(Icons.Filled.Search, contentDescription = state.t("nav.search"), tint = CinemaIvory)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .cinemaFocusHighlight(RoundedCornerShape(999.dp))
                                                .clickable { showProfileDialog = true }
                                                .padding(2.dp)
                                                .testTag("home_profile_btn"),
                                        ) {
                                            ProfileAvatarBadge(profile = state.activeProfile, size = 30.dp, selected = true)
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
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = state.t("app.name"),
                        style = MaterialTheme.typography.titleLarge,
                        color = CinemaGoldLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    SecondaryDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        Surface(
                            color = if (selected) CinemaGold.copy(alpha = 0.18f) else CinemaGlass,
                            border = BorderStroke(1.dp, if (selected) CinemaGoldLight.copy(alpha = 0.6f) else CinemaBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                                .clickable {
                                    navigateTo(dest.route)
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
                                    tint = if (selected) CinemaGoldLight else CinemaIvory,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = state.t(dest.labelKey),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) CinemaGoldLight else CinemaIvory,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Profile Switcher Dialog
        if (showProfileDialog) {
            AlertDialog(
                onDismissRequest = { showProfileDialog = false },
                containerColor = CinemaSecondary,
                titleContentColor = CinemaIvory,
                title = { Text(state.t("profiles.title")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.profiles.forEach { profile ->
                            val active = profile.id == state.activeProfile.id
                            Surface(
                                color = if (active) CinemaGold.copy(alpha = 0.18f) else CinemaGlass,
                                border = BorderStroke(1.dp, if (active) CinemaGoldLight else CinemaBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.switchProfile(profile)
                                        showProfileDialog = false
                                    }
                                    .testTag("dialog_profile_${profile.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        ProfileAvatarBadge(profile = profile, size = 36.dp, selected = active)
                                        Column {
                                            Text(profile.name, style = MaterialTheme.typography.titleSmall, color = CinemaIvory, fontWeight = FontWeight.Bold)
                                            if (profile.isKids) {
                                                Text(state.t("profiles.kidsBadge"), style = MaterialTheme.typography.labelSmall, color = CinemaGoldLight)
                                            }
                                        }
                                    }
                                    if (active) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = CinemaGoldLight)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showProfileDialog = false
                            navigateTo("settings")
                        }
                    ) {
                        Text(state.t("nav.settings"), color = CinemaGoldLight)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showProfileDialog = false }) {
                        Text(state.t("common.close"), color = CinemaSilver)
                    }
                },
            )
        }

        // Detail Sheets
        detailFilm?.let { film ->
            FilmDetailSheet(
                film = film,
                state = state,
                onRequestFilmDetails = { vm.loadFilmDetailsIfNeeded(it) },
                onPlay = { vm.playFilm(it) },
                onToggleFavorite = { vm.toggleFavorite(it) },
                onDismiss = { detailFilm = null },
            )
        }
        detailSeries?.let { s ->
            SeriesDetailSheet(
                series = s,
                state = state,
                onRequestEpisodes = { vm.loadSeriesEpisodesIfNeeded(it) },
                onRetryEpisodes = { vm.loadSeriesEpisodesIfNeeded(it, forceRetry = true) },
                onPlayEpisode = { ser, seasonNum, ep -> vm.playEpisode(ser, seasonNum, ep) },
                onToggleFavorite = { vm.toggleFavorite(it) },
                onDismiss = { detailSeries = null },
            )
        }

        // Fullscreen Player Overlay
        state.activePlayback?.let { req ->
            PlayerOverlay(
                request = req,
                settings = state.settings,
                t = { state.t(it) },
                onProgressSave = { vm.saveProgress(req, it) },
                onZapChannel = { vm.zapChannel(it) },
                onUpdateAudioSubtitle = { audio, sub ->
                    vm.updateSettings { it.copy(audioLanguage = audio, subtitleLanguage = sub) }
                },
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
        color = CinemaGlassStrong,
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
                        .cinemaFocusHighlight(RoundedCornerShape(999.dp))
                        .background(if (active) CinemaGold else Color.Transparent)
                        .clickable { onSelect(lang) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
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
