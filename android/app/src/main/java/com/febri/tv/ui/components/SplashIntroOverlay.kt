package com.febri.tv.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.febri.tv.ui.theme.FebriBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animasi pembuka saat aplikasi FEBRI TV dibuka:
 * teks "FEBRI TV" dengan perpaduan transisi warna merah-putih dan gerak masuk yang halus.
 * Mengetuk layar akan langsung melewati intro.
 */
@Composable
fun SplashIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entranceAlpha = remember { Animatable(0f) }
    val entranceScale = remember { Animatable(0.92f) }
    val entranceOffsetY = remember { Animatable(18f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_red_white")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -180f,
        targetValue = 680f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_shimmer_shift"
    )

    LaunchedEffect(Unit) {
        launch {
            entranceAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
            )
        }
        launch {
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
            )
        }
        launch {
            entranceOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
            )
        }
        delay(2200L)
        onFinished()
    }

    val redWhiteBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFDC2626),
            Color(0xFFFFFFFF),
            Color(0xFFEF4444),
            Color(0xFFFFFFFF)
        ),
        start = Offset(shimmerShift, 0f),
        end = Offset(shimmerShift + 300f, 40f)
    )

    val lineBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFDC2626).copy(alpha = 0.85f),
            Color(0xFFFFFFFF),
            Color(0xFFEF4444).copy(alpha = 0.85f)
        ),
        start = Offset(shimmerShift * 0.6f, 0f),
        end = Offset(shimmerShift * 0.6f + 160f, 0f)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FebriBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(entranceAlpha.value)
                .graphicsLayer {
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                    translationY = entranceOffsetY.value
                }
        ) {
            Text(
                text = "FEBRI TV",
                style = TextStyle(
                    brush = redWhiteBrush,
                    fontSize = 40.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.5.sp,
                    shadow = Shadow(
                        color = Color(0xFFDC2626).copy(alpha = 0.4f),
                        offset = Offset(0f, 3f),
                        blurRadius = 14f
                    )
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(116.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(lineBrush)
            )
        }
    }
}
