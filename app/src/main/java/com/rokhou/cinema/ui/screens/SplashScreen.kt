package com.rokhou.cinema.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.rokhou.cinema.ui.TvRemoteController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rokhou.cinema.R
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaGoldLight
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaSilver
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    appName: String,
    tagline: String,
    skipLabel: String,
    onFinished: () -> Unit,
) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.92f) }
    val progress = remember { Animatable(0f) }
    val splashFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { splashFocus.requestFocus() }
        alpha.animateTo(1f, tween(520))
        scale.animateTo(1f, tween(650))
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(1_850))
        delay(120)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg)
            .focusRequester(splashFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    TvRemoteController.isConfirmKey(event.nativeKeyEvent.keyCode)
                ) {
                    onFinished()
                    true
                } else false
            },
    ) {
        Image(
            painter = painterResource(R.drawable.img_splash_cinema),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.0f + progress.value * 0.12f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CinemaBg.copy(alpha = 0.28f),
                            CinemaBg.copy(alpha = 0.50f),
                            CinemaBg.copy(alpha = 0.88f),
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            TextButton(
                onClick = onFinished,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .testTag("splash_skip_button"),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = skipLabel,
                        color = CinemaGoldLight,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
                    .alpha(alpha.value)
                    .scale(scale.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .shadow(24.dp, RoundedCornerShape(26.dp), ambientColor = CinemaGold, spotColor = CinemaGold)
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(CinemaGoldLight, CinemaGold, CinemaSilver.copy(alpha = 0.6f))),
                            RoundedCornerShape(26.dp),
                        ),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_art),
                        contentDescription = appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = appName,
                    style = MaterialTheme.typography.displaySmall.copy(
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = CinemaGoldLight,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tagline,
                    style = MaterialTheme.typography.titleMedium,
                    color = CinemaSilver.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, CinemaGoldLight, CinemaSilver, Color.Transparent)
                            )
                        )
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "v1.2.3",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = CinemaIvory.copy(alpha = 0.65f),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LinearProgressIndicator(
                    progress = { progress.value },
                    color = CinemaGoldLight,
                    trackColor = CinemaIvory.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                )
            }
        }
    }
}
