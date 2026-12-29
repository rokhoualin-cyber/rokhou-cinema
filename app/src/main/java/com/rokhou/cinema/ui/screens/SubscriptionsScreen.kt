package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.rokhou.cinema.model.SubscriptionStatus
import com.rokhou.cinema.model.SubscriptionType
import com.rokhou.cinema.data.parseSubscriptionText
import com.rokhou.cinema.model.isValidHttpUrl
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.QrCodeImage
import com.rokhou.cinema.ui.components.cinemaFocusHighlight
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaCrimson
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSuccess

@OptIn(ExperimentalLayoutApi::class)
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
    onSync: (Subscription) -> Unit,
    onTestConnection: (Subscription) -> Unit = {},
    onActivate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRestoreDefault: () -> Unit = {},
    onRegeneratePairCode: () -> Unit,
    onOpenPairScreen: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var editingSub by remember { mutableStateOf<Subscription?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Subscription?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("subscriptions_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CinemaHairlineHeader(
                title = state.t("nav.subs"),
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
                        showForm = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("add_subscription_btn"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.t("subs.add"), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showQrDialog = true },
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .cinemaFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("pair_qr_btn"),
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.t("subs.pairQr"), color = CinemaGoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (state.subscriptions.none { it.isBuiltIn }) {
            item {
                OutlinedButton(
                    onClick = onRestoreDefault,
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .cinemaFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("restore_default_sub_btn"),
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.t("subs.restoreDefault"), color = CinemaGoldLight)
                }
            }
        }

        if (state.subscriptions.isEmpty()) {
            item {
                GlassPanel(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Subscriptions, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(42.dp))
                        Text(state.t("subs.emptyTitle"), style = MaterialTheme.typography.titleLarge, color = CinemaIvory, textAlign = TextAlign.Center)
                        Text(state.t("subs.emptyHint"), style = MaterialTheme.typography.bodyMedium, color = CinemaSilver, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(state.subscriptions, key = { it.id }) { sub ->
                val isSyncing = state.syncingSubscriptionId == sub.id
                val isTesting = state.testingSubscriptionId == sub.id
                GlassPanel(
                    shape = RoundedCornerShape(16.dp),
                    borderColor = if (sub.isActive) CinemaGold.copy(alpha = 0.7f) else CinemaBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sub_card_${sub.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(CinemaGold.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val icon = when (sub.type) {
                                        SubscriptionType.XTREAM -> Icons.Filled.Router
                                        SubscriptionType.M3U -> Icons.Filled.Link
                                        SubscriptionType.M3U8 -> Icons.Filled.Radio
                                        SubscriptionType.STALKER -> Icons.Filled.Subscriptions
                                    }
                                    Icon(icon, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(sub.name, style = MaterialTheme.typography.titleMedium, color = CinemaIvory, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (sub.isBuiltIn) {
                                            Surface(
                                                color = CinemaGold.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = state.t("subs.builtInBadge"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CinemaGoldLight,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(sub.type.label, style = MaterialTheme.typography.labelSmall, color = CinemaSilver)
                                }
                            }
                            Surface(
                                color = when {
                                    sub.status == SubscriptionStatus.ERROR || sub.status == SubscriptionStatus.EXPIRED -> CinemaCrimson.copy(alpha = 0.22f)
                                    sub.isActive -> CinemaSuccess.copy(alpha = 0.22f)
                                    else -> CinemaGlass
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        sub.status == SubscriptionStatus.ERROR || sub.status == SubscriptionStatus.EXPIRED -> CinemaCrimson.copy(alpha = 0.65f)
                                        sub.isActive -> CinemaSuccess.copy(alpha = 0.65f)
                                        else -> CinemaBorder
                                    },
                                ),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = when {
                                        sub.status == SubscriptionStatus.EXPIRED -> state.t("subs.statusExpired")
                                        sub.isActive -> state.t("common.active")
                                        else -> state.t("common.inactive")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sub.status == SubscriptionStatus.ERROR || sub.status == SubscriptionStatus.EXPIRED) CinemaCrimson else if (sub.isActive) CinemaSuccess else CinemaSilver,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (sub.channelCount > 0 || sub.movieCount > 0 || sub.seriesCount > 0) {
                            Text(
                                text = "${sub.channelCount} • ${sub.movieCount} • ${sub.seriesCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaGoldLight,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        val metaParts = buildList {
                            add(if (sub.expiresAt.isNotBlank()) "UTC ${sub.expiresAt}" else state.t("subs.unlimited"))
                            if (sub.maxConnections > 0) add("${sub.activeConnections}/${sub.maxConnections}")
                            if (sub.isTrial) add(state.t("subs.trial"))
                            if (sub.allowedOutputFormats.isNotEmpty()) add(sub.allowedOutputFormats.joinToString("/").uppercase())
                        }
                        Text(
                            text = metaParts.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (sub.lastError.isNotBlank()) {
                            Text(
                                text = sub.lastError,
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaCrimson,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!sub.isActive) {
                                Button(
                                    onClick = { onActivate(sub.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.cinemaFocusHighlight(RoundedCornerShape(10.dp)),
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(state.t("common.activate"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (sub.type == SubscriptionType.XTREAM) {
                                OutlinedButton(
                                    onClick = { onTestConnection(sub) },
                                    enabled = !isTesting && !isSyncing,
                                    border = BorderStroke(1.dp, CinemaSilver.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .cinemaFocusHighlight(RoundedCornerShape(10.dp))
                                        .testTag("sub_test_btn_${sub.id}"),
                                ) {
                                    if (isTesting) {
                                        CircularProgressIndicator(color = CinemaIvory, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(state.t("subs.testing"), color = CinemaIvory, style = MaterialTheme.typography.labelMedium)
                                    } else {
                                        Text(state.t("subs.test"), color = CinemaIvory, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { onSync(sub) },
                                enabled = !isSyncing && !isTesting,
                                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.cinemaFocusHighlight(RoundedCornerShape(10.dp)),
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(color = CinemaGoldLight, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                                } else {
                                    Icon(Icons.Filled.Sync, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isSyncing) state.t("subs.syncing") else state.t("subs.sync"),
                                    color = CinemaGoldLight,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingSub = sub
                                    showForm = true
                                },
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = state.t("common.edit"), tint = CinemaSilver)
                            }
                            IconButton(
                                onClick = { deleteCandidate = sub },
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = state.t("common.delete"), tint = CinemaCrimson)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        SubscriptionFormDialog(
            state = state,
            existing = editingSub,
            onDismiss = { showForm = false },
            onSave = { name, type, server, user, pass, m3u, mac, exp ->
                onSaveSubscription(editingSub?.id, name, type, server, user, pass, m3u, mac, exp)
                showForm = false
            },
        )
    }

    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            containerColor = CinemaSecondary,
            titleContentColor = CinemaIvory,
            textContentColor = CinemaSilver,
            title = { Text(state.t("subs.qrTitle"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(state.t("subs.qrHint"), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    QrCodeImage(content = "rokhou://pair/${state.pairingCode}", size = 190.dp)
                    Surface(
                        color = CinemaGlass,
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${state.t("subs.code")}: ${state.pairingCode}",
                            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.sp),
                            color = CinemaGoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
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
                    Text(state.t("subs.openPair"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onRegeneratePairCode) {
                    Text(state.t("player.retry"), color = CinemaSilver)
                }
            },
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CinemaSecondary,
            titleContentColor = CinemaIvory,
            textContentColor = CinemaSilver,
            title = { Text(state.t("subs.deleteConfirmTitle")) },
            text = { Text("${state.t("subs.deleteConfirmBody")}\n\n${target.name}") },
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
}

@Composable
private fun SubscriptionFormDialog(
    state: RokhouUiState,
    existing: Subscription?,
    onDismiss: () -> Unit,
    onSave: (String, SubscriptionType, String, String, String, String, String, String) -> Unit,
) {
    val hideExistingCreds = existing?.isBuiltIn == true
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember { mutableStateOf(existing?.type ?: SubscriptionType.XTREAM) }
    var server by remember { mutableStateOf(if (hideExistingCreds) "" else existing?.serverUrl.orEmpty()) }
    var user by remember { mutableStateOf(if (hideExistingCreds) "" else existing?.username.orEmpty()) }
    var pass by remember { mutableStateOf(if (hideExistingCreds) "" else existing?.password.orEmpty()) }
    var m3u by remember { mutableStateOf(if (hideExistingCreds) "" else existing?.m3uUrl.orEmpty()) }
    var mac by remember { mutableStateOf(if (hideExistingCreds) "" else existing?.macAddress.orEmpty()) }
    var exp by remember { mutableStateOf(existing?.expiresAt.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaSecondary,
        titleContentColor = CinemaIvory,
        title = { Text(if (existing == null) state.t("subs.add") else state.t("subs.edit")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    modifier = Modifier.fillMaxWidth().testTag("sub_form_smart"),
                )
                Text(state.t("subs.smartHint"), style = MaterialTheme.typography.labelSmall, color = CinemaSilver)
                if (smartMessage != null) {
                    Text(smartMessage!!, style = MaterialTheme.typography.labelSmall, color = CinemaGoldLight)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(state.t("subs.name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sub_form_name"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                if (hideExistingCreds) {
                    Text(
                        text = state.t("subs.keepCredentialHint"),
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaGoldLight,
                    )
                }
                OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text(state.t("subs.expires")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) {
                    Text(error!!, color = CinemaCrimson, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = when {
                        hideExistingCreds && type == SubscriptionType.XTREAM ->
                            name.isNotBlank() && (server.isBlank() || isValidHttpUrl(server))
                        hideExistingCreds && (type == SubscriptionType.M3U || type == SubscriptionType.M3U8) ->
                            name.isNotBlank() && (m3u.isBlank() || isValidHttpUrl(m3u))
                        hideExistingCreds && type == SubscriptionType.STALKER ->
                            name.isNotBlank() && (server.isBlank() || isValidHttpUrl(server))
                        type == SubscriptionType.XTREAM -> name.isNotBlank() && isValidHttpUrl(server) && user.isNotBlank()
                        type == SubscriptionType.M3U || type == SubscriptionType.M3U8 -> name.isNotBlank() && isValidHttpUrl(m3u)
                        type == SubscriptionType.STALKER -> name.isNotBlank() && isValidHttpUrl(server) && mac.isNotBlank()
                        else -> false
                    }
                    if (!ok) {
                        error = state.t("subs.validationError")
                    } else {
                        onSave(name, type, server, user, pass, m3u, mac, exp)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                modifier = Modifier.testTag("sub_form_save_btn"),
            ) {
                Text(state.t("common.save"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(state.t("common.cancel"), color = CinemaIvory)
            }
        },
    )
}
