package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Subscriptions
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rokhou.cinema.model.Subscription
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.QrCodeImage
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
fun SubscriptionsScreen(
    state: RokhouUiState,
    onSaveSubscription: (
        id: String?,
        name: String,
        type: SubscriptionType,
        serverUrl: String,
        username: String,
        password: String,
        m3uUrl: String,
        macAddress: String,
        expiresAt: String,
    ) -> Unit,
    onActivate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRegeneratePairCode: () -> Unit,
    onOpenPairScreen: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var editingSub by remember { mutableStateOf<Subscription?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Subscription?>(null) }
    var showQrDialog by remember { mutableStateOf(false) }

    if (showFormDialog) {
        SubscriptionFormDialog(
            state = state,
            existing = editingSub,
            onDismiss = {
                showFormDialog = false
                editingSub = null
            },
            onConfirm = { name, type, server, user, pass, m3u, mac, exp ->
                onSaveSubscription(editingSub?.id, name, type, server, user, pass, m3u, mac, exp)
                showFormDialog = false
                editingSub = null
            },
        )
    }

    if (deleteCandidate != null) {
        val target = deleteCandidate!!
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CinemaSecondary,
            title = { Text(state.t("subs.deleteConfirmTitle"), color = CinemaIvory) },
            text = { Text("${target.name} — ${state.t("subs.deleteConfirmBody")}", color = CinemaSubtext) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target.id)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson, contentColor = CinemaIvory),
                ) {
                    Text(state.t("common.delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(state.t("common.cancel"), color = CinemaIvory)
                }
            },
        )
    }

    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            containerColor = CinemaSecondary,
            title = { Text(state.t("subs.qrTitle"), color = CinemaIvory, textAlign = TextAlign.Center) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(state.t("subs.qrHint"), color = CinemaSubtext, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    QrCodeImage(content = "rokhou://pair/${state.pairingCode}", size = 180.dp)
                    Surface(
                        color = CinemaMuted,
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(state.t("subs.code"), style = MaterialTheme.typography.labelSmall, color = CinemaSubtext)
                            Text(
                                text = state.pairingCode,
                                style = MaterialTheme.typography.headlineMedium,
                                color = CinemaGold,
                                letterSpacing = 4.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showQrDialog = false
                        onOpenPairScreen()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                ) {
                    Text(state.t("subs.openPair"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrDialog = false }) {
                    Text(state.t("common.close"), color = CinemaIvory)
                }
            },
        )
    }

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
                title = state.t("nav.subs"),
                subtitle = state.t("subs.subtitle"),
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        editingSub = null
                        showFormDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_subscription_button"),
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.t("subs.add"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        onRegeneratePairCode()
                        showQrDialog = true
                    },
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pair_qr_button"),
                ) {
                    Icon(Icons.Filled.QrCode2, null, tint = CinemaGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.t("subs.pairQr"), color = CinemaIvory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (state.subscriptions.isEmpty()) {
            item {
                Surface(
                    color = CinemaSecondary,
                    border = BorderStroke(1.dp, CinemaBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Subscriptions, null, tint = CinemaGold.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                        Text(state.t("subs.emptyTitle"), style = MaterialTheme.typography.titleLarge, color = CinemaIvory, textAlign = TextAlign.Center)
                        Text(state.t("subs.emptyHint"), style = MaterialTheme.typography.bodyMedium, color = CinemaSubtext, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(state.subscriptions, key = { it.id }) { sub ->
                SubscriptionCard(
                    sub = sub,
                    state = state,
                    onActivate = { onActivate(sub.id) },
                    onEdit = {
                        editingSub = sub
                        showFormDialog = true
                    },
                    onDelete = { deleteCandidate = sub },
                )
            }
        }
    }
}

@Composable
private fun SubscriptionCard(
    sub: Subscription,
    state: RokhouUiState,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val typeIcon = when (sub.type) {
        SubscriptionType.XTREAM -> Icons.Filled.Router
        SubscriptionType.M3U -> Icons.Filled.Link
        SubscriptionType.M3U8 -> Icons.Filled.Radio
        SubscriptionType.STALKER -> Icons.Filled.Subscriptions
    }
    val detailUrl = when (sub.type) {
        SubscriptionType.M3U, SubscriptionType.M3U8 -> sub.m3uUrl
        SubscriptionType.XTREAM -> "${sub.serverUrl} • ${sub.username}"
        SubscriptionType.STALKER -> "${sub.serverUrl} • ${sub.macAddress}"
    }

    Surface(
        color = CinemaSecondary,
        border = BorderStroke(1.dp, if (sub.isActive) CinemaGold else CinemaBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(if (sub.isActive) CinemaGold.copy(alpha = 0.16f) else CinemaMuted, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(typeIcon, null, tint = if (sub.isActive) CinemaGold else CinemaSubtext, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(sub.name, style = MaterialTheme.typography.titleMedium, color = CinemaIvory, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Surface(
                            color = if (sub.isActive) CinemaSuccess.copy(alpha = 0.18f) else CinemaMuted,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = if (sub.isActive) state.t("common.active") else state.t("common.inactive"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sub.isActive) CinemaSuccess else CinemaSubtext,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(sub.type.label, style = MaterialTheme.typography.labelSmall, color = CinemaGold)
                }
            }
            if (detailUrl.isNotBlank()) {
                Text(detailUrl, style = MaterialTheme.typography.bodySmall, color = CinemaSubtext, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!sub.isActive) {
                    OutlinedButton(
                        onClick = onActivate,
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(state.t("common.activate"), color = CinemaGold)
                    }
                } else {
                    Text(
                        text = if (sub.expiresAt.isNotBlank()) sub.expiresAt else "${sub.channelCount} ${state.t("live.channelsCount")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CinemaSubtext,
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, state.t("common.edit"), tint = CinemaIvory, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, state.t("common.delete"), tint = CinemaCrimson, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionFormDialog(
    state: RokhouUiState,
    existing: Subscription?,
    onDismiss: () -> Unit,
    onConfirm: (String, SubscriptionType, String, String, String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember { mutableStateOf(existing?.type ?: SubscriptionType.XTREAM) }
    var serverUrl by remember { mutableStateOf(existing?.serverUrl.orEmpty()) }
    var username by remember { mutableStateOf(existing?.username.orEmpty()) }
    var password by remember { mutableStateOf(existing?.password.orEmpty()) }
    var m3uUrl by remember { mutableStateOf(existing?.m3uUrl.orEmpty()) }
    var mac by remember { mutableStateOf(existing?.macAddress.orEmpty()) }
    var expires by remember { mutableStateOf(existing?.expiresAt.orEmpty()) }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaSecondary,
        title = { Text(if (existing == null) state.t("subs.add") else state.t("subs.edit"), color = CinemaIvory) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                OutlinedTextField(value = expires, onValueChange = { expires = it }, label = { Text(state.t("subs.expires")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error) {
                    Text(state.t("subs.validationError"), color = CinemaCrimson, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val primaryUrl = if (type == SubscriptionType.M3U || type == SubscriptionType.M3U8) m3uUrl else serverUrl
                    if (name.isBlank() || primaryUrl.isBlank()) {
                        error = true
                    } else {
                        onConfirm(name, type, serverUrl, username, password, m3uUrl, mac, expires)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
            ) {
                Text(state.t("common.save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(state.t("common.cancel"), color = CinemaIvory)
            }
        },
    )
}
