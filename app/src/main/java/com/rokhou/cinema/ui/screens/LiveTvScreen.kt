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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.LiveEqualizer
import com.rokhou.cinema.ui.components.PinUnlockDialog
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.components.hueBrush
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSubtext

@Composable
fun LiveTvScreen(
    state: RokhouUiState,
    onPlayChannel: (Channel, List<Channel>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onLockParental: () -> Unit,
    contentPadding: PaddingValues,
) {
    val lang = state.lang
    val sourceChannels = state.displayChannels
    val importedMode = state.importedPlaylist?.channels?.isNotEmpty() == true

    var query by remember { mutableStateOf("") }
    var selectedCountry by remember(importedMode) { mutableStateOf("ALL") }
    var selectedBouquet by remember(importedMode) { mutableStateOf("ALL") }
    var showPinDialog by remember { mutableStateOf(false) }
    var pendingChannel by remember { mutableStateOf<Channel?>(null) }

    val availableGroups = remember(sourceChannels, importedMode) {
        if (!importedMode) emptyList()
        else sourceChannels.mapNotNull { it.groupTitle?.takeIf(String::isNotBlank) }.distinct().sorted()
    }

    val filtered = remember(sourceChannels, query, selectedCountry, selectedBouquet, state.favorites, importedMode) {
        sourceChannels.filter { ch ->
            val matchQuery = query.isBlank() || ch.name.contains(query.trim(), ignoreCase = true)
            val matchCountry = importedMode || selectedCountry == "ALL" || ch.countryCode == selectedCountry
            val matchBouquet = when {
                selectedBouquet == "ALL" -> true
                selectedBouquet == "FAV" -> state.favorites.contains(ch.id)
                importedMode -> ch.groupTitle == selectedBouquet
                else -> ch.bouquetIds.contains(selectedBouquet)
            }
            matchQuery && matchCountry && matchBouquet
        }
    }

    val lockedActive = state.settings.parentalLocked && !state.parentalUnlocked

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_tv_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.live"),
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = CinemaGlass,
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = "${filtered.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CinemaGoldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (state.settings.parentalLocked && state.parentalUnlocked) {
                            OutlinedButton(
                                onClick = onLockParental,
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("live_lock_btn"),
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = state.t("live.lockParental"), tint = CinemaGoldLight, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                },
            )
        }

        // Recent Channels horizontal strip
        if (state.recentChannels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(17.dp))
                        Text(
                            text = state.t("live.recent"),
                            style = MaterialTheme.typography.titleMedium,
                            color = CinemaIvory,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.recentChannels, key = { "recent_${it.id}" }) { ch ->
                            val shape = RoundedCornerShape(12.dp)
                            Surface(
                                color = CinemaGlass,
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f)),
                                shape = shape,
                                modifier = Modifier
                                    .width(154.dp)
                                    .clip(shape)
                                    .cinemaFocusHighlight(shape)
                                    .clickable { onPlayChannel(ch, state.recentChannels) }
                                    .testTag("recent_channel_${ch.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(hueBrush(ch.hue)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!ch.logoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = ch.logoUrl,
                                                contentDescription = ch.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize().padding(3.dp),
                                            )
                                        } else {
                                            Text(
                                                text = CatalogData.channelInitials(ch.name),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = CinemaIvory,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.labelLarge,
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

        // Glass search field
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(state.t("common.search"), color = CinemaSilver.copy(alpha = 0.7f)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CinemaGoldLight) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = CinemaBorder,
                    focusedContainerColor = CinemaGlass,
                    unfocusedContainerColor = CinemaGlass,
                    focusedTextColor = CinemaIvory,
                    unfocusedTextColor = CinemaIvory,
                    cursorColor = CinemaGoldLight,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                    .testTag("live_search_input"),
            )
        }

        // Country selector (for curated preview catalog)
        if (!importedMode) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCountry == "ALL",
                            onClick = { selectedCountry = "ALL" },
                            label = { Text(state.t("common.all")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCountry == "ALL",
                                borderColor = CinemaBorder,
                                selectedBorderColor = CinemaGoldLight,
                            ),
                        )
                    }
                    items(CatalogData.countries, key = { it.code }) { country ->
                        val active = selectedCountry == country.code
                        FilterChip(
                            selected = active,
                            onClick = { selectedCountry = country.code },
                            label = { Text("${country.flag} ${country.name.get(lang)}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = CinemaBorder,
                                selectedBorderColor = CinemaGoldLight,
                            ),
                        )
                    }
                }
            }
        }

        // Bouquets / Groups selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedBouquet == "ALL",
                        onClick = { selectedBouquet = "ALL" },
                        label = { Text(state.t("common.all")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            containerColor = CinemaGlass,
                            labelColor = CinemaIvory,
                        ),
                    )
                }
                item {
                    FilterChip(
                        selected = selectedBouquet == "FAV",
                        onClick = { selectedBouquet = "FAV" },
                        leadingIcon = { Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(state.t("common.favorites")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            selectedLeadingIconColor = CinemaOnGold,
                            containerColor = CinemaGlass,
                            labelColor = CinemaIvory,
                        ),
                    )
                }
                if (importedMode) {
                    items(availableGroups, key = { it }) { grp ->
                        FilterChip(
                            selected = selectedBouquet == grp,
                            onClick = { selectedBouquet = grp },
                            label = { Text(grp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                } else {
                    items(CatalogData.bouquets, key = { it.id }) { bq ->
                        FilterChip(
                            selected = selectedBouquet == bq.id,
                            onClick = {
                                if (bq.adult && lockedActive) {
                                    pendingChannel = null
                                    showPinDialog = true
                                } else {
                                    selectedBouquet = bq.id
                                }
                            },
                            leadingIcon = if (bq.adult && lockedActive) {
                                { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            label = { Text(bq.name.get(lang)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = state.t("common.noResults"),
                        color = CinemaSilver,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { ch ->
                val isAdult = ch.bouquetIds.contains("adult")
                val locked = isAdult && lockedActive
                ChannelRowCard(
                    channel = ch,
                    isFavorite = state.favorites.contains(ch.id),
                    isLocked = locked,
                    nowLabelPrefix = state.t("live.nowPlaying"),
                    onPlay = {
                        if (locked) {
                            pendingChannel = ch
                            showPinDialog = true
                        } else {
                            onPlayChannel(ch, filtered)
                        }
                    },
                    onToggleFavorite = { onToggleFavorite(ch.id) },
                )
            }
        }
    }

    if (showPinDialog) {
        PinUnlockDialog(
            title = state.t("pin.title"),
            hint = state.t("pin.hint"),
            unlockLabel = state.t("pin.unlock"),
            cancelLabel = state.t("common.cancel"),
            wrongMessage = state.t("pin.wrong"),
            onVerify = onVerifyPin,
            onDismiss = {
                showPinDialog = false
                pendingChannel = null
            },
            onUnlocked = {
                showPinDialog = false
                val target = pendingChannel
                pendingChannel = null
                if (target != null) {
                    onPlayChannel(target, filtered)
                } else {
                    selectedBouquet = "adult"
                }
            },
        )
    }
}
