package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.sp
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.data.parseSubscriptionText
import com.rokhou.cinema.model.isValidHttpUrl
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.QrCodeImage
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.theme.CinemaCrimson
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSuccess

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
    var sessionCode by remember(state.pairingCode) { mutableStateOf(state.pairingCode) }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(SubscriptionType.XTREAM) }
    var server by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var m3u by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }
    var smartText by remember { mutableStateOf("") }
    var smartMessage by remember { mutableStateOf<String?>(null) }

    fun applySmart(raw: String, explicit: Boolean): Boolean {
        val parsed = parseSubscriptionText(raw)
        if (parsed == null) {
            if (explicit) smartMessage = state.t("subs.smartFailed")
            return false
        }
        if (name.isBlank() && parsed.name.isNotBlank()) name = parsed.name
        type = parsed.type
        when (parsed.type) {
            SubscriptionType.XTREAM -> {
                server = parsed.serverUrl; user = parsed.username; pass = parsed.password
            }
            SubscriptionType.M3U, SubscriptionType.M3U8 -> m3u = parsed.m3uUrl
            SubscriptionType.STALKER -> {
                server = parsed.serverUrl; mac = parsed.macAddress
            }
            else -> {}
        }
        error = null
        smartMessage = state.t("subs.smartDetected")
        return true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pair_screen"),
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
                title = state.t("nav.pair"),
                subtitle = state.t("pair.subtitle"),
            )
        }

        // Glass QR showcase
        item {
            GlassPanel(
                shape = RoundedCornerShape(18.dp),
                borderColor = CinemaGold.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    QrCodeImage(content = "rokhou://pair/$sessionCode", size = 112.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(state.t("pair.sessionCode"), style = MaterialTheme.typography.labelLarge, color = CinemaSilver)
                        Surface(
                            color = CinemaGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CinemaGoldLight.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = sessionCode,
                                style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.sp),
                                color = CinemaGoldLight,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        Text(state.t("subs.qrHint"), style = MaterialTheme.typography.bodySmall, color = CinemaSilver)
                    }
                }
            }
        }

        if (submitted) {
            item {
                GlassPanel(
                    shape = RoundedCornerShape(18.dp),
                    borderColor = CinemaSuccess.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CinemaSuccess, modifier = Modifier.size(44.dp))
                        Text(state.t("pair.success"), style = MaterialTheme.typography.titleLarge, color = CinemaIvory)
                        Button(
                            onClick = onDone,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                        ) {
                            Text(state.t("nav.subs"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            item {
                GlassPanel(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = smartText,
                            onValueChange = { value ->
                                smartText = value
                                smartMessage = null
                                if (value.trim().length >= 12) applySmart(value, false)
                            },
                            label = { Text(state.t("subs.smartTitle")) },
                            placeholder = { Text(state.t("subs.smartPlaceholder"), style = MaterialTheme.typography.labelSmall) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("pair_smart_input"),
                        )
                        Text(state.t("subs.smartHint"), style = MaterialTheme.typography.labelSmall, color = CinemaSilver)
                        if (smartMessage != null) {
                            Text(smartMessage!!, style = MaterialTheme.typography.labelSmall, color = CinemaGoldLight)
                        }
                        OutlinedTextField(
                            value = sessionCode,
                            onValueChange = { sessionCode = it.uppercase().take(8) },
                            label = { Text(state.t("pair.sessionCode")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; error = null },
                            label = { Text(state.t("subs.name")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("pair_name_input"),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubscriptionType.entries) { item ->
                                FilterChip(
                                    selected = type == item,
                                    onClick = { type = item; error = null },
                                    label = { Text(item.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CinemaGold,
                                        selectedLabelColor = CinemaOnGold,
                                        containerColor = CinemaGlass,
                                        labelColor = CinemaIvory,
                                    ),
                                )
                            }
                        }
                        when (type) {
                            SubscriptionType.XTREAM -> {
                                OutlinedTextField(value = server, onValueChange = { server = it; error = null }, label = { Text(state.t("subs.server")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = user, onValueChange = { user = it; error = null }, label = { Text(state.t("subs.username")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = pass, onValueChange = { pass = it; error = null }, label = { Text(state.t("subs.password")) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            SubscriptionType.M3U, SubscriptionType.M3U8 -> {
                                OutlinedTextField(value = m3u, onValueChange = { m3u = it; error = null }, label = { Text(state.t("subs.m3uUrl")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            SubscriptionType.STALKER -> {
                                OutlinedTextField(value = server, onValueChange = { server = it; error = null }, label = { Text(state.t("subs.server")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = mac, onValueChange = { mac = it; error = null }, label = { Text(state.t("subs.mac")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        if (error != null) {
                            Text(error!!, color = CinemaCrimson, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                val ok = when (type) {
                                    SubscriptionType.XTREAM -> name.isNotBlank() && isValidHttpUrl(server) && user.isNotBlank()
                                    SubscriptionType.M3U, SubscriptionType.M3U8 -> name.isNotBlank() && isValidHttpUrl(m3u)
                                    SubscriptionType.STALKER -> name.isNotBlank() && isValidHttpUrl(server) && mac.isNotBlank()
                                }
                                if (!ok) {
                                    error = state.t("subs.validationError")
                                } else {
                                    onSubmitPairing(name, type, server, user, pass, m3u, mac)
                                    submitted = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                                .testTag("pair_submit_btn"),
                        ) {
                            Text(state.t("pair.submit"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
