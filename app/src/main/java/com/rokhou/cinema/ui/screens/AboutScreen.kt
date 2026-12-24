package com.rokhou.cinema.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rokhou.cinema.R
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.ui.RokhouUiState
import com.rokhou.cinema.ui.components.CinemaHairlineHeader
import com.rokhou.cinema.ui.components.GlassPanel
import com.rokhou.cinema.ui.components.SectionHeader
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaSilver

@Composable
fun AboutScreen(
    state: RokhouUiState,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                title = state.t("nav.about"),
                subtitle = state.t("about.subtitle"),
            )
        }

        item {
            GlassPanel(
                shape = RoundedCornerShape(18.dp),
                borderColor = CinemaGold.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_art),
                            contentDescription = "ROKHOU CINEMA",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.5.dp, CinemaGoldLight.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = state.t("app.name"),
                                style = MaterialTheme.typography.headlineSmall,
                                color = CinemaGoldLight,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = state.t("about.version"),
                                style = MaterialTheme.typography.labelLarge,
                                color = CinemaSilver,
                            )
                        }
                    }
                    Text(
                        text = state.t("about.description"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinemaIvory,
                    )
                    Surface(
                        color = CinemaGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(20.dp))
                            Text(
                                text = state.t("about.localNote"),
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaIvory,
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = state.t("about.devices"))
        }

        items(CatalogData.devices, key = { it.id }) { dev ->
            val icon = when (dev.iconKey) {
                "tv" -> Icons.Filled.Tv
                "box" -> Icons.Filled.Devices
                "phone" -> Icons.Filled.PhoneAndroid
                "tablet" -> Icons.Filled.TabletAndroid
                else -> Icons.Filled.DesktopWindows
            }
            GlassPanel(shape = RoundedCornerShape(14.dp), borderColor = CinemaBorder, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(icon, contentDescription = null, tint = CinemaGoldLight, modifier = Modifier.size(24.dp))
                    Column {
                        Text(dev.name.get(state.lang), style = MaterialTheme.typography.titleSmall, color = CinemaIvory, fontWeight = FontWeight.Bold)
                        Text(dev.note.get(state.lang), style = MaterialTheme.typography.bodySmall, color = CinemaSilver)
                    }
                }
            }
        }
    }
}
