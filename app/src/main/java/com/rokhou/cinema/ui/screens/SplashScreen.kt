package com.rokhou.cinema.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.rokhou.cinema.R
import com.rokhou.cinema.ui.theme.CinemaBg
import com.rokhou.cinema.ui.theme.CinemaGold
import com.rokhou.cinema.ui.theme.CinemaIvory
import com.rokhou.cinema.ui.theme.CinemaMuted
import com.rokhou.cinema.ui.theme.CinemaSubtext
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    appName: String,
    tagline: String,
    skipLabel: String,
    onFinished: () -> Unit,
) {
    LaunchedEffect(Unit) {
        delay(2_200)
        onFinished()
    }

    val transition = rememberInfiniteTransition(label = "splash")
    val beamAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1_400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beam_alpha",
    )
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_200, easing = LinearEasing), RepeatMode.Restart),
        label = "progress",
    )

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_splash_cinema) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBg)
            .clickable(onClick = onFinished),
    ) {
        AsyncImage(
            model = R.drawable.img_splash_cinema,
            contentDescription = appName,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.75f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CinemaBg.copy(alpha = 0.55f),
                            CinemaBg.copy(alpha = 0.35f),
                            CinemaBg.copy(alpha = 0.92f),
                        )
                    )
                )
        )
        // Subtle spotlight halo
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        listOf(CinemaGold.copy(alpha = 0.22f * beamAlpha), Color.Transparent)
                    )
                )
        )
        // Skip action
        TextButton(
            onClick = onFinished,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(12.dp)
                .testTag("splash_skip_button"),
        ) {
            Text(skipLabel, color = CinemaSubtext, style = MaterialTheme.typography.labelLarge)
        }
        // Center brand
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = CinemaBg.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.size(84.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_art),
                    contentDescription = appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp)),
                )
            }
            Text(
                text = "ROKHOU",
                style = MaterialTheme.typography.displayLarge,
                color = CinemaIvory,
                letterSpacing = 6.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, CinemaGold, Color.Transparent)
                        )
                    )
            )
            Text(
                text = "CINEMA",
                style = MaterialTheme.typography.titleLarge,
                color = CinemaGold,
                letterSpacing = 8.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = CinemaSubtext,
            )
        }
        // Bottom loading line
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LinearProgressIndicator(
                progress = { progress },
                color = CinemaGold,
                trackColor = CinemaMuted,
                modifier = Modifier
                    .width(160.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp)),
            )
        }
    }
}
