package com.rokhou.cinema.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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
import com.rokhou.cinema.model.UserProfile
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaBorder
import com.rokhou.cinema.ui.theme.CinemaCrimson
import com.rokhou.cinema.ui.theme.CinemaGlass
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaLiveRed
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaOnGold
import com.rokhou.cinema.ui.theme.CinemaSecondary
import com.rokhou.cinema.ui.theme.CinemaSilver
import com.rokhou.cinema.ui.theme.CinemaSpecular
import com.rokhou.cinema.ui.theme.CinemaSubtext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Visible Android TV D-pad / keyboard focus ring with refined 3D elevation lift,
 * champagne-gold border sheen, and smooth scale transition.
 */
fun Modifier.cinemaFocusHighlight(shape: Shape = RoundedCornerShape(14.dp)): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.035f else 1f,
        animationSpec = tween(160),
        label = "tv_focus_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (focused) Modifier.shadow(14.dp, shape, ambientColor = CinemaGold, spotColor = CinemaGold)
            else Modifier
        )
        .border(
            width = if (focused) 2.dp else 0.dp,
            brush = Brush.linearGradient(
                if (focused) listOf(CinemaGoldLight, CinemaGold, CinemaSilver.copy(alpha = 0.7f))
                else listOf(Color.Transparent, Color.Transparent)
            ),
            shape = shape,
        )
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
        .focusable()
}

fun hueBrush(hue: Float): Brush {
    val safeHue = ((hue % 360f) + 360f) % 360f
    val c1 = Color.hsl(safeHue, 0.50f, 0.24f)
    val c2 = Color.hsl((safeHue + 32f) % 360f, 0.40f, 0.10f)
    return Brush.linearGradient(colors = listOf(c1, c2, CinemaBg))
}

/**
 * Luxury translucent obsidian glass container with top specular champagne-gold hairline.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color = CinemaBorder.copy(alpha = 0.85f),
    highlightTop: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        color = CinemaGlass,
        border = BorderStroke(1.dp, borderColor),
        shape = shape,
        shadowElevation = 6.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (highlightTop) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, CinemaGold.copy(alpha = 0.45f), CinemaSilver.copy(alpha = 0.35f), Color.Transparent)
                            )
                        )
                )
            }
            Column(content = content)
        }
    }
}

@Composable
fun ProfileAvatarBadge(
    profile: UserProfile,
    size: Dp = 32.dp,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(hueBrush(profile.avatarHue))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) CinemaGoldLight else CinemaGold.copy(alpha = 0.45f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = profile.initials,
            style = MaterialTheme.typography.labelSmall,
            color = CinemaIvory,
            fontWeight = FontWeight.ExtraBold,
        )
    }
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
                        .width(3.5.dp)
                        .height(24.dp)
                        .background(
                            Brush.verticalGradient(listOf(CinemaGoldLight, CinemaGold, CinemaSilver.copy(alpha = 0.4f))),
                            RoundedCornerShape(2.dp),
                        )
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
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
                    color = CinemaSilver.copy(alpha = 0.85f),
                    modifier = Modifier.padding(start = 15.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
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
                    .width(2.5.dp)
                    .height(16.dp)
                    .background(
                        Brush.verticalGradient(listOf(CinemaGoldLight, CinemaGold)),
                        RoundedCornerShape(2.dp),
                    )
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = CinemaIvory,
                fontWeight = FontWeight.Bold,
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.cinemaFocusHighlight(RoundedCornerShape(8.dp)),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = CinemaGoldLight,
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
        color = if (is4k) CinemaGold.copy(alpha = 0.20f) else CinemaMuted.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (is4k) CinemaGoldLight.copy(alpha = 0.7f) else CinemaSilver.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(5.dp),
    ) {
        Text(
            text = quality.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (is4k) CinemaGoldLight else CinemaSilver,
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
    progressPercent: Float? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .cinemaFocusHighlight(shape)
            .clickable(onClick = onClick)
            .testTag("film_card_${film.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(hueBrush(film.hue))
                .border(1.dp, CinemaSpecular.copy(alpha = 0.28f), shape),
        ) {
            if (film.poster.isNotBlank()) {
                AsyncImage(
                    model = film.poster,
                    contentDescription = film.title.get(lang),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, CinemaGoldLight.copy(alpha = 0.75f), CinemaSilver.copy(alpha = 0.45f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, CinemaBg.copy(alpha = 0.72f), CinemaBg.copy(alpha = 0.96f))
                        )
                    )
            )
            Surface(
                color = CinemaBg.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = CinemaGoldLight,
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
                    .fillMaxWidth()
                    .padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = film.title.get(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaIvory,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${film.year} • ${film.duration}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaSilver.copy(alpha = 0.85f),
                )
                if (progressPercent != null && progressPercent > 0f) {
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(CinemaIvory.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressPercent.coerceIn(0.05f, 1f))
                                .height(2.5.dp)
                                .background(Brush.horizontalGradient(listOf(CinemaGold, CinemaGoldLight)))
                        )
                    }
                }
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
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .cinemaFocusHighlight(shape)
            .clickable(onClick = onClick)
            .testTag("series_card_${series.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(hueBrush(series.hue))
                .border(1.dp, CinemaSilver.copy(alpha = 0.22f), shape),
        ) {
            if (series.poster.isNotBlank()) {
                AsyncImage(
                    model = series.poster,
                    contentDescription = series.title.get(lang),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, CinemaSilver.copy(alpha = 0.65f), CinemaGold.copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, CinemaBg.copy(alpha = 0.72f), CinemaBg.copy(alpha = 0.96f))
                        )
                    )
            )
            Surface(
                color = CinemaBg.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, CinemaSilver.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = CinemaGoldLight,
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
                    .padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = series.title.get(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaIvory,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val metaText = if (series.seasons.isNotEmpty()) {
                    "${series.year} • ${series.seasons.size}S • ${series.totalEpisodes}E"
                } else {
                    "${series.year}"
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaSilver.copy(alpha = 0.85f),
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
    nowLabelPrefix: String? = null,
) {
    val country = remember(channel.countryCode) {
        CatalogData.countries.find { it.code == channel.countryCode }
    }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .cinemaFocusHighlight(shape)
            .clickable(onClick = onPlay)
            .testTag("channel_card_${channel.id}"),
        color = CinemaGlass,
        border = BorderStroke(1.dp, CinemaBorder.copy(alpha = 0.9f)),
        shape = shape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(hueBrush(channel.hue))
                    .border(1.dp, CinemaGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isLocked -> Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = CinemaGoldLight,
                        modifier = Modifier.size(20.dp),
                    )
                    !channel.logoUrl.isNullOrBlank() -> AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp),
                    )
                    else -> Text(
                        text = CatalogData.channelInitials(channel.name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CinemaIvory,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = CinemaIvory,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    QualityBadge(channel.quality)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${country?.flag.orEmpty()} ${channel.countryCode} • #${channel.number}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaSilver.copy(alpha = 0.85f),
                    )
                    LiveEqualizer(color = CinemaLiveRed, height = 10.dp)
                }
                if (!channel.nowPlaying.isNullOrBlank()) {
                    Text(
                        text = "${nowLabelPrefix.orEmpty()} ${channel.nowPlaying}".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaGoldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_btn_${channel.id}"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) CinemaGoldLight else CinemaSubtext,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(CinemaGold.copy(alpha = 0.25f), CinemaMuted)))
                    .border(1.dp, CinemaGold.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = CinemaGoldLight,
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
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CinemaGold.copy(alpha = 0.16f))
                    .border(1.dp, CinemaGold.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = CinemaGoldLight,
                )
            }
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
                Text(unlockLabel, fontWeight = FontWeight.Bold)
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

/**
 * Generates QR bitmap asynchronously off the main thread to avoid UI jank.
 */
@Composable
fun QrCodeImage(
    content: String,
    size: Dp = 200.dp,
    modifier: Modifier = Modifier,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = content) {
        value = withContext(Dispatchers.Default) {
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
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = CinemaGold, spotColor = CinemaGold)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(2.dp, CinemaGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val ready = bitmap
        if (ready != null) {
            Image(
                bitmap = ready.asImageBitmap(),
                contentDescription = "QR Code",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CircularProgressIndicator(color = CinemaGold, modifier = Modifier.size(28.dp))
        }
    }
}
