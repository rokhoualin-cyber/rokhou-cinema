package com.rokhou.cinema.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.rokhou.cinema.data.CatalogData
import com.rokhou.cinema.model.AppLanguage
import com.rokhou.cinema.model.Channel
import com.rokhou.cinema.model.Film
import com.rokhou.cinema.model.SeriesItem
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaCrimson
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSubtext

fun hueBrush(hue: Float): Brush {
    val safeHue = ((hue % 360f) + 360f) % 360f
    val c1 = Color.hsl(safeHue, 0.46f, 0.22f)
    val c2 = Color.hsl((safeHue + 28f) % 360f, 0.36f, 0.10f)
    return Brush.linearGradient(colors = listOf(c1, c2, CinemaBg))
}

@Composable
fun CinemaHairlineHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(20.dp)
                        .background(CinemaGold, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CinemaIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinemaSubtext,
                    modifier = Modifier.padding(start = 13.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(14.dp)
                    .background(CinemaGold, RoundedCornerShape(1.dp))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = CinemaIvory,
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = CinemaGold,
                )
            }
        }
    }
}

@Composable
fun LiveEqualizer(
    color: Color = CinemaGold,
    height: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(540, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(470, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    Row(
        modifier = modifier.height(height),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(height * frac)
                    .background(color, RoundedCornerShape(1.5.dp))
            )
        }
    }
}

@Composable
fun QualityBadge(quality: String, modifier: Modifier = Modifier) {
    val is4k = quality.equals("4K", ignoreCase = true)
    Surface(
        modifier = modifier,
        color = if (is4k) CinemaGold.copy(alpha = 0.18f) else CinemaMuted,
        border = BorderStroke(1.dp, if (is4k) CinemaGold.copy(alpha = 0.65f) else CinemaBorder),
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            text = quality.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (is4k) CinemaGold else CinemaIvory,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun FilmPosterCard(
    film: Film,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("film_card_${film.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(hueBrush(film.hue))
                .border(1.dp, CinemaBorder, RoundedCornerShape(10.dp)),
        ) {
            AsyncImage(
                model = film.poster,
                contentDescription = film.title.get(lang),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Gold top hairline signature
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, CinemaGold.copy(alpha = 0.6f), Color.Transparent)
                        )
                    )
            )
            // Bottom dark veil
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, CinemaBg.copy(alpha = 0.92f))
                        )
                    )
            )
            // Rating chip
            Surface(
                color = CinemaBg.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "%.1f".format(film.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaIvory,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = film.title.get(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${film.year} • ${film.duration}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaSubtext,
                )
            }
        }
    }
}

@Composable
fun SeriesPosterCard(
    series: SeriesItem,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("series_card_${series.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(hueBrush(series.hue))
                .border(1.dp, CinemaBorder, RoundedCornerShape(10.dp)),
        ) {
            AsyncImage(
                model = series.poster,
                contentDescription = series.title.get(lang),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, CinemaGold.copy(alpha = 0.6f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, CinemaBg.copy(alpha = 0.92f))
                        )
                    )
            )
            Surface(
                color = CinemaBg.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "%.1f".format(series.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaIvory,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = series.title.get(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${series.year} • ${series.seasons.size}S • ${series.totalEpisodes}E",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaSubtext,
                )
            }
        }
    }
}

@Composable
fun ChannelRowCard(
    channel: Channel,
    isFavorite: Boolean,
    isLocked: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val country = remember(channel.countryCode) {
        CatalogData.countries.find { it.code == channel.countryCode }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
            .testTag("channel_card_${channel.id}"),
        color = CinemaSecondary,
        border = BorderStroke(1.dp, CinemaBorder),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(hueBrush(channel.hue))
                    .border(1.dp, CinemaGold.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (isLocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = CatalogData.channelInitials(channel.name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CinemaIvory,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = CinemaIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    QualityBadge(channel.quality)
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${country?.flag.orEmpty()} ${channel.countryCode} • #${channel.number}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaSubtext,
                    )
                    LiveEqualizer(color = CinemaLiveRed, height = 10.dp)
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_btn_${channel.id}"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) CinemaGold else CinemaSubtext,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CinemaMuted)
                    .border(1.dp, CinemaGold.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun PinUnlockDialog(
    title: String,
    hint: String,
    unlockLabel: String,
    cancelLabel: String,
    wrongMessage: String,
    onVerify: (String) -> Boolean,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaSecondary,
        titleContentColor = CinemaIvory,
        textContentColor = CinemaSubtext,
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = CinemaGold,
            )
        },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(hint, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4 && it.all(Char::isDigit)) {
                            pin = it
                            error = false
                        }
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = error,
                    supportingText = if (error) {
                        { Text(wrongMessage, color = CinemaCrimson) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onVerify(pin)) onUnlocked() else error = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = CinemaOnGold),
                modifier = Modifier.testTag("pin_unlock_button"),
            ) {
                Text(unlockLabel)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, CinemaBorder),
            ) {
                Text(cancelLabel, color = CinemaIvory)
            }
        },
    )
}

@Composable
fun QrCodeImage(
    content: String,
    size: Dp = 200.dp,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(content) {
        runCatching {
            val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, 512, 512)
            val width = matrix.width
            val height = matrix.height
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bmp.setPixel(
                        x,
                        y,
                        if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE,
                    )
                }
            }
            bmp
        }.getOrNull()
    }
    if (bitmap != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "QR Code",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
