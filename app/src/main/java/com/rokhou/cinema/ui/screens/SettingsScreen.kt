package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext

@Composable
fun SettingsScreen(
    state: RokhouUiState,
    onSetLanguage: (AppLanguage) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var pinDraft by remember(state.settings.parentalPin) { mutableStateOf(state.settings.parentalPin) }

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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.settings"),
                subtitle = state.t("settings.subtitle"),
            )
        }

        // General
        item {
            SettingsCard(icon = Icons.Filled.Language, title = state.t("settings.general")) {
                Text(state.t("settings.language"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                Text(state.t("settings.languageHint"), style = MaterialTheme.typography.bodySmall, color = CinemaSubtext)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppLanguage.entries) { lang ->
                        FilterChip(
                            selected = state.lang == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaMuted,
                                labelColor = CinemaIvory,
                            ),
                            modifier = Modifier.testTag("lang_chip_${lang.code}"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.t("settings.backgrounds"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                        Text(state.t("settings.backgroundsHint"), style = MaterialTheme.typography.bodySmall, color = CinemaSubtext)
                    }
                    Switch(
                        checked = state.settings.backgroundRotation,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(backgroundRotation = checked) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = CinemaGold, checkedThumbColor = CinemaOnGold),
                    )
                }
                Text(state.t("settings.remote"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("slow" to "settings.remoteSlow", "normal" to "settings.remoteNormal", "fast" to "settings.remoteFast")) { (id, labelKey) ->
                        FilterChip(
                            selected = state.settings.remoteSensitivity == id,
                            onClick = { onUpdateSettings { it.copy(remoteSensitivity = id) } },
                            label = { Text(state.t(labelKey)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaMuted,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
            }
        }

        // Player
        item {
            SettingsCard(icon = Icons.Filled.PlayCircle, title = state.t("settings.player")) {
                Text(state.t("settings.playerEngine"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("exo" to "ExoPlayer", "native" to "Native", "vlc" to "External")) { (id, label) ->
                        FilterChip(
                            selected = state.settings.player == id,
                            onClick = { onUpdateSettings { it.copy(player = id) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaMuted,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
                Text(state.t("settings.quality"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("auto", "4K", "FHD", "HD", "SD")) { q ->
                        FilterChip(
                            selected = state.settings.quality.equals(q, true),
                            onClick = { onUpdateSettings { it.copy(quality = q) } },
                            label = { Text(q.uppercase()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaMuted,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
                Text(state.t("settings.audio"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("ar" to "العربية", "fr" to "Français", "en" to "English")) { (code, label) ->
                        FilterChip(
                            selected = state.settings.audioLanguage == code,
                            onClick = { onUpdateSettings { it.copy(audioLanguage = code) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaMuted,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
                Text(state.t("settings.subtitles"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("off" to state.t("common.off"), "ar" to "العربية", "fr" to "Français", "en" to "English")) { (code, label) ->
                        FilterChip(
                            selected = state.settings.subtitleLanguage == code,
                            onClick = { onUpdateSettings { it.copy(subtitleLanguage = code) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaMuted,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
            }
        }

        // Parental Control
        item {
            SettingsCard(icon = Icons.Filled.Security, title = state.t("settings.parental")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(state.t("settings.parentalLock"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                    Switch(
                        checked = state.settings.parentalLocked,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(parentalLocked = checked) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = CinemaGold, checkedThumbColor = CinemaOnGold),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinDraft = it },
                        label = { Text(state.t("settings.parentalPin")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (pinDraft.length == 4) {
                                onUpdateSettings { it.copy(parentalPin = pinDraft) }
                                onShowMessage(state.t("settings.pinSaved"))
                            } else {
                                onShowMessage(state.t("settings.pinInvalid"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(state.t("common.save"))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        color = CinemaSecondary,
        border = BorderStroke(1.dp, CinemaBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = CinemaGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = CinemaIvory)
            }
            content()
        }
    }
}
