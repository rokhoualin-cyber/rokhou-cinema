package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.ChannelRowCard
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.PinUnlockDialog
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext

@Composable
fun LiveTvScreen(
    state: RokhouUiState,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var query by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("ALL") }
    var selectedBouquet by remember { mutableStateOf("ALL") }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val isParentalLocked = state.settings.parentalLocked && !state.parentalUnlocked

    val filteredChannels = remember(query, selectedCountry, selectedBouquet, state.favorites) {
        CatalogData.channels.filter { ch ->
            val matchQuery = query.isBlank() ||
                ch.name.contains(query, ignoreCase = true) ||
                ch.number.toString().contains(query)
            val matchCountry = selectedCountry == "ALL" || ch.countryCode == selectedCountry
            val matchBouquet = when (selectedBouquet) {
                "ALL" -> true
                "FAV" -> state.favorites.contains(ch.id)
                else -> ch.bouquetIds.contains(selectedBouquet)
            }
            matchQuery && matchCountry && matchBouquet
        }
    }

    if (pendingPinAction != null) {
        PinUnlockDialog(
            title = state.t("pin.title"),
            hint = state.t("pin.hint"),
            unlockLabel = state.t("pin.unlock"),
            cancelLabel = state.t("common.cancel"),
            wrongMessage = state.t("pin.wrong"),
            onVerify = onVerifyPin,
            onDismiss = { pendingPinAction = null },
            onUnlocked = {
                val action = pendingPinAction
                pendingPinAction = null
                action?.invoke()
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            CinemaHairlineHeader(
                title = state.t("nav.live"),
                subtitle = "${filteredChannels.size} ${state.t("live.channelsCount")} • ${state.t("live.subtitle")}",
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(state.t("common.search"), color = CinemaSubtext) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = CinemaGold) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CinemaSecondary,
                    unfocusedContainerColor = CinemaSecondary,
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = CinemaBorder,
                    focusedTextColor = CinemaIvory,
                    unfocusedTextColor = CinemaIvory,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("live_search_input"),
            )
        }

        // Bouquets filter
        item(key = "bouquets") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedBouquet == "ALL",
                        onClick = { selectedBouquet = "ALL" },
                        label = { Text(state.t("common.all")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            containerColor = CinemaSecondary,
                            labelColor = CinemaIvory,
                        ),
                        border = BorderStroke(1.dp, if (selectedBouquet == "ALL") CinemaGold else CinemaBorder),
                    )
                }
                item {
                    FilterChip(
                        selected = selectedBouquet == "FAV",
                        onClick = { selectedBouquet = "FAV" },
                        label = { Text("${state.t("common.favorites")} (${state.favorites.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            containerColor = CinemaSecondary,
                            labelColor = CinemaIvory,
                        ),
                        border = BorderStroke(1.dp, if (selectedBouquet == "FAV") CinemaGold else CinemaBorder),
                    )
                }
                items(CatalogData.bouquets, key = { it.id }) { b ->
                    val locked = b.adult && isParentalLocked
                    FilterChip(
                        selected = selectedBouquet == b.id,
                        onClick = {
                            if (locked) {
                                pendingPinAction = { selectedBouquet = b.id }
                            } else {
                                selectedBouquet = b.id
                            }
                        },
                        leadingIcon = if (locked) {
                            { Icon(Icons.Filled.Lock, null, modifier = Modifier.size(14.dp), tint = CinemaGold) }
                        } else null,
                        label = { Text(b.name.get(state.lang)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold,
                            selectedLabelColor = CinemaOnGold,
                            containerColor = CinemaSecondary,
                            labelColor = CinemaIvory,
                        ),
                        border = BorderStroke(1.dp, if (selectedBouquet == b.id) CinemaGold else CinemaBorder),
                    )
                }
            }
        }

        // Countries filter
        item(key = "countries") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCountry == "ALL",
                        onClick = { selectedCountry = "ALL" },
                        label = { Text("🌍 ${state.t("common.all")}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold.copy(alpha = 0.2f),
                            selectedLabelColor = CinemaGold,
                            containerColor = CinemaBg,
                            labelColor = CinemaSubtext,
                        ),
                        border = BorderStroke(1.dp, if (selectedCountry == "ALL") CinemaGold.copy(alpha = 0.6f) else CinemaBorder),
                    )
                }
                items(CatalogData.countries, key = { it.code }) { c ->
                    FilterChip(
                        selected = selectedCountry == c.code,
                        onClick = { selectedCountry = c.code },
                        label = { Text("${c.flag} ${c.name.get(state.lang)}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaGold.copy(alpha = 0.2f),
                            selectedLabelColor = CinemaGold,
                            containerColor = CinemaBg,
                            labelColor = CinemaSubtext,
                        ),
                        border = BorderStroke(1.dp, if (selectedCountry == c.code) CinemaGold.copy(alpha = 0.6f) else CinemaBorder),
                    )
                }
            }
        }

        if (filteredChannels.isEmpty()) {
            item(key = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                ) {
                    Text(
                        text = state.t("common.noResults"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = CinemaSubtext,
                    )
                }
            }
        } else {
            items(filteredChannels, key = { it.id }) { ch ->
                val locked = ch.bouquetIds.contains("adult") && isParentalLocked
                ChannelRowCard(
                    channel = ch,
                    isFavorite = state.favorites.contains(ch.id),
                    isLocked = locked,
                    onPlay = {
                        if (locked) pendingPinAction = { onPlayChannel(ch) }
                        else onPlayChannel(ch)
                    },
                    onToggleFavorite = { onToggleFavorite(ch.id) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}
