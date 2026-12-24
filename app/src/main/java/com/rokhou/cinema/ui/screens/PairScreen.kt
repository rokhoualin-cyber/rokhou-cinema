package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaCrimson
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSuccess
import com.rokhou.cinema.ui.theme.CinemaSubtext

@Composable
fun PairScreen(
    state: RokhouUiState,
    onSubmitPairing: (
        name: String,
        type: SubscriptionType,
        serverUrl: String,
        username: String,
        password: String,
        m3uUrl: String,
        macAddress: String,
    ) -> Unit,
    onDone: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var code by remember { mutableStateOf(state.pairingCode) }
    var type by remember { mutableStateOf(SubscriptionType.XTREAM) }
    var name by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }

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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.pair"),
                subtitle = state.t("pair.subtitle"),
            )
        }
        if (success) {
            item {
                Surface(
                    color = CinemaSecondary,
                    border = BorderStroke(1.dp, CinemaSuccess.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, tint = CinemaSuccess, modifier = Modifier.size(48.dp))
                        Text(state.t("pair.success"), style = MaterialTheme.typography.titleLarge, color = CinemaIvory)
                        Button(
                            onClick = onDone,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                        ) {
                            Text(state.t("nav.subs"))
                        }
                    }
                }
            }
        } else {
            item {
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
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.uppercase().take(8) },
                            label = { Text(state.t("pair.sessionCode")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(state.t("subs.type"), style = MaterialTheme.typography.labelLarge, color = CinemaSubtext)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubscriptionType.entries) { entry ->
                                FilterChip(
                                    selected = type == entry,
                                    onClick = { type = entry },
                                    label = { Text(entry.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CinemaGold,
                                        selectedLabelColor = CinemaOnGold,
                                        containerColor = CinemaMuted,
                                        labelColor = CinemaIvory,
                                    ),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; error = false },
                            label = { Text(state.t("subs.name")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        when (type) {
                            SubscriptionType.XTREAM -> {
                                OutlinedTextField(value = serverUrl, onValueChange = { serverUrl = it; error = false }, label = { Text(state.t("subs.server")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(state.t("subs.username")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(state.t("subs.password")) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            SubscriptionType.M3U, SubscriptionType.M3U8 -> {
                                OutlinedTextField(value = m3uUrl, onValueChange = { m3uUrl = it; error = false }, label = { Text(state.t("subs.m3uUrl")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            SubscriptionType.STALKER -> {
                                OutlinedTextField(value = serverUrl, onValueChange = { serverUrl = it; error = false }, label = { Text(state.t("subs.server")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text(state.t("subs.mac")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        if (error) {
                            Text(state.t("subs.validationError"), color = CinemaCrimson, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                val primaryUrl = if (type == SubscriptionType.M3U || type == SubscriptionType.M3U8) m3uUrl else serverUrl
                                if (name.isBlank() || primaryUrl.isBlank()) {
                                    error = true
                                } else {
                                    onSubmitPairing(name, type, serverUrl, username, password, m3uUrl, mac)
                                    success = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pair_submit_button"),
                        ) {
                            Text(state.t("pair.submit"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
