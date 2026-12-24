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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rokhou.cinema.data.BackgroundCatalog
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.AppSettings
import com.rokhou.cinema.model.BackgroundSection
import com.rokhou.cinema.model.UserProfile
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.ProfileAvatarBadge
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaCrimson
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSubtext

@Composable
fun SettingsScreen(
    state: RokhouUiState,
    onSetLanguage: (AppLanguage) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSelectBackground: (BackgroundSection, String?) -> Unit,
    onAddProfile: (String, Float, Boolean) -> Unit,
    onSwitchProfile: (UserProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var pinDraft by remember(state.settings.parentalPin) { mutableStateOf(state.settings.parentalPin) }
    var selectedBgSection by remember { mutableStateOf(BackgroundSection.HOME) }
    var showAddProfileDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.settings"),
                subtitle = state.t("settings.subtitle"),
            )
        }

        // 1. Dynamic Cinematic Background Gallery (All 7 Themes, 5 Presets Each)
        item {
            SettingsCard(
                icon = Icons.Filled.Wallpaper,
                title = state.t("settings.bgGallery"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.t("settings.bgAutoMode"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                        Text(state.t("settings.backgroundsHint"), style = MaterialTheme.typography.bodySmall, color = CinemaSilver)
                    }
                    Switch(
                        checked = state.settings.backgroundRotation,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(backgroundRotation = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CinemaOnGold,
                            checkedTrackColor = CinemaGold,
                            uncheckedTrackColor = CinemaMuted,
                        ),
                        modifier = Modifier.testTag("toggle_bg_rotation"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.t("settings.ambientMotion"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                        Text(state.t("settings.ambientMotionHint"), style = MaterialTheme.typography.bodySmall, color = CinemaSilver)
                    }
                    Switch(
                        checked = state.settings.ambientMotion,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(ambientMotion = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CinemaOnGold,
                            checkedTrackColor = CinemaGold,
                            uncheckedTrackColor = CinemaMuted,
                        ),
                        modifier = Modifier.testTag("toggle_ambient_motion"),
                    )
                }

                // Section selector tabs (7 sections)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BackgroundSection.entries, key = { it.name }) { sec ->
                        val active = selectedBgSection == sec
                        FilterChip(
                            selected = active,
                            onClick = { selectedBgSection = sec },
                            label = { Text(BackgroundCatalog.sectionLabel(sec).get(state.lang)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                            modifier = Modifier.testTag("bg_section_${sec.routeKey}"),
                        )
                    }
                }

                val presets = remember(selectedBgSection) { BackgroundCatalog.presetsFor(selectedBgSection) }
                val manualId = state.settings.selectedBackgrounds[selectedBgSection.name]

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Auto-Rotate tile
                    item {
                        val autoSelected = manualId.isNullOrBlank()
                        Surface(
                            color = if (autoSelected) CinemaGold.copy(alpha = 0.2f) else CinemaGlass,
                            border = BorderStroke(if (autoSelected) 2.dp else 1.dp, if (autoSelected) CinemaGoldLight else CinemaBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .width(118.dp)
                                .height(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                                .clickable { onSelectBackground(selectedBgSection, null) }
                                .testTag("bg_preset_auto_${selectedBgSection.routeKey}"),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("AUTO 60s", style = MaterialTheme.typography.labelLarge, color = if (autoSelected) CinemaGoldLight else CinemaIvory, fontWeight = FontWeight.Bold)
                                if (autoSelected) {
                                    Spacer(Modifier.height(4.dp))
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    items(presets, key = { it.id }) { preset ->
                        val isSelected = manualId == preset.id
                        val shape = RoundedCornerShape(12.dp)
                        val colorFilter = remember(preset.saturation) {
                            if (preset.saturation >= 0.99f) null
                            else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(preset.saturation) })
                        }
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(86.dp)
                                .clip(shape)
                                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) CinemaGoldLight else CinemaBorder, shape)
                                .cinemaFocusHighlight(shape)
                                .clickable { onSelectBackground(selectedBgSection, preset.id) }
                                .testTag("bg_preset_${preset.id}"),
                        ) {
                            AsyncImage(
                                model = preset.drawableRes,
                                contentDescription = preset.name.get(state.lang),
                                contentScale = ContentScale.Crop,
                                colorFilter = colorFilter,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(modifier = Modifier.fillMaxSize().background(preset.tintColor))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, CinemaBg.copy(alpha = 0.85f))))
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CinemaGold),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = CinemaOnGold, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = preset.name.get(state.lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaIvory,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(7.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2. Viewer Profiles Manager
        item {
            SettingsCard(
                icon = Icons.Filled.Person,
                title = state.t("profiles.title"),
            ) {
                Text(state.t("profiles.subtitle"), style = MaterialTheme.typography.bodySmall, color = CinemaSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.profiles, key = { it.id }) { profile ->
                        val active = profile.id == state.activeProfile.id
                        Surface(
                            color = if (active) CinemaGold.copy(alpha = 0.16f) else CinemaGlass,
                            border = BorderStroke(1.dp, if (active) CinemaGoldLight else CinemaBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .cinemaFocusHighlight(RoundedCornerShape(14.dp))
                                .clickable { onSwitchProfile(profile) }
                                .testTag("profile_chip_${profile.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ProfileAvatarBadge(profile = profile, size = 32.dp, selected = active)
                                Column {
                                    Text(profile.name, style = MaterialTheme.typography.labelLarge, color = CinemaIvory, fontWeight = FontWeight.Bold)
                                    if (profile.isKids) {
                                        Text(state.t("profiles.kidsBadge"), style = MaterialTheme.typography.labelSmall, color = CinemaGoldLight)
                                    }
                                }
                                if (state.profiles.size > 1 && profile.id != "default") {
                                    IconButton(
                                        onClick = { onDeleteProfile(profile.id) },
                                        modifier = Modifier.testTag("delete_profile_${profile.id}"),
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = state.t("common.delete"), tint = CinemaCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { showAddProfileDialog = true },
                            border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(54.dp).testTag("add_profile_btn"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = CinemaGoldLight)
                            Spacer(Modifier.width(4.dp))
                            Text(state.t("profiles.add"), color = CinemaGoldLight)
                        }
                    }
                }
            }
        }

        // 3. Language & Remote
        item {
            SettingsCard(
                icon = Icons.Filled.Language,
                title = state.t("settings.language"),
            ) {
                Text(state.t("settings.languageHint"), style = MaterialTheme.typography.bodySmall, color = CinemaSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppLanguage.entries) { lang ->
                        FilterChip(
                            selected = state.lang == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                            modifier = Modifier.testTag("lang_chip_${lang.code}"),
                        )
                    }
                }
            }
        }

        // 4. Remote sensitivity
        item {
            SettingsCard(
                icon = Icons.Filled.Settings,
                title = state.t("settings.remote"),
            ) {
                Text(state.t("settings.remoteHint"), style = MaterialTheme.typography.bodySmall, color = CinemaSilver)
                val opts = listOf(
                    "slow" to state.t("settings.remoteSlow"),
                    "normal" to state.t("settings.remoteNormal"),
                    "fast" to state.t("settings.remoteFast"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(opts) { (code, label) ->
                        FilterChip(
                            selected = state.settings.remoteSensitivity == code,
                            onClick = { onUpdateSettings { it.copy(remoteSensitivity = code) } },
                            label = { Text(label) },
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

        // 5. Player Preferences
        item {
            SettingsCard(
                icon = Icons.Filled.PlayCircle,
                title = state.t("settings.player"),
            ) {
                Text(state.t("settings.quality"), style = MaterialTheme.typography.labelLarge, color = CinemaSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("auto", "4k", "fhd", "hd", "sd")) { q ->
                        FilterChip(
                            selected = state.settings.quality.equals(q, true),
                            onClick = { onUpdateSettings { it.copy(quality = q) } },
                            label = { Text(q.uppercase()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
                Text(state.t("settings.audio"), style = MaterialTheme.typography.labelLarge, color = CinemaSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("ar" to "العربية", "fr" to "Français", "en" to "English")) { (code, label) ->
                        FilterChip(
                            selected = state.settings.audioLanguage == code,
                            onClick = { onUpdateSettings { it.copy(audioLanguage = code) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaGold,
                                selectedLabelColor = CinemaOnGold,
                                containerColor = CinemaGlass,
                                labelColor = CinemaIvory,
                            ),
                        )
                    }
                }
                Text(state.t("settings.subtitles"), style = MaterialTheme.typography.labelLarge, color = CinemaSilver)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("off" to state.t("common.off"), "ar" to "AR", "fr" to "FR", "en" to "EN")) { (code, label) ->
                        FilterChip(
                            selected = state.settings.subtitleLanguage == code,
                            onClick = { onUpdateSettings { it.copy(subtitleLanguage = code) } },
                            label = { Text(label) },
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

        // 6. Parental Control
        item {
            SettingsCard(
                icon = Icons.Filled.Security,
                title = state.t("settings.parental"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(state.t("settings.parentalLock"), style = MaterialTheme.typography.titleSmall, color = CinemaIvory)
                    Switch(
                        checked = state.settings.parentalLocked,
                        onCheckedChange = { locked -> onUpdateSettings { it.copy(parentalLocked = locked) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CinemaOnGold,
                            checkedTrackColor = CinemaGold,
                            uncheckedTrackColor = CinemaMuted,
                        ),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                            if (pinDraft.length == 4 && pinDraft.all(Char::isDigit)) {
                                onUpdateSettings { it.copy(parentalPin = pinDraft) }
                                onShowMessage(state.t("settings.pinSaved"))
                            } else {
                                onShowMessage(state.t("settings.pinInvalid"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(state.t("common.save"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAddProfileDialog) {
        var name by remember { mutableStateOf("") }
        var isKids by remember { mutableStateOf(false) }
        var hue by remember { mutableFloatStateOf(40f) }

        AlertDialog(
            onDismissRequest = { showAddProfileDialog = false },
            containerColor = CinemaSecondary,
            titleContentColor = CinemaIvory,
            title = { Text(state.t("profiles.add")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(24) },
                        label = { Text(state.t("profiles.nameHint")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_profile_name"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(40f, 210f, 330f, 145f, 275f).forEach { h ->
                            val picked = hue == h
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.hsl(h, 0.55f, 0.40f))
                                    .border(if (picked) 2.dp else 1.dp, if (picked) CinemaGoldLight else CinemaBorder, RoundedCornerShape(10.dp))
                                    .clickable { hue = h }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(state.t("profiles.kidsToggle"), style = MaterialTheme.typography.bodySmall, color = CinemaSilver, modifier = Modifier.weight(1f))
                        Switch(checked = isKids, onCheckedChange = { isKids = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddProfile(name, hue, isKids)
                            showAddProfileDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                ) {
                    Text(state.t("common.add"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProfileDialog = false }) {
                    Text(state.t("common.cancel"), color = CinemaIvory)
                }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    GlassPanel(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = CinemaIvory, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}
