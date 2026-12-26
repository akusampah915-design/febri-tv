package com.febri.tv.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Teks "Yana TV" bernuansa merah-putih dengan animasi kilau menyapu halus
 * dari huruf awal ("Y") hingga huruf akhir ("V"), lalu mengulang kembali dari awal.
 * Animasi otomatis berhenti saat layar tidak aktif agar ringan di perangkat seperti vivo Y18.
 */
@Composable
fun RedWhiteSweepText(
    modifier: Modifier = Modifier,
    text: String = "Yana TV",
    fontSize: TextUnit = 20.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    fontStyle: FontStyle = FontStyle.Normal,
    letterSpacing: TextUnit = 1.sp,
    alpha: Float = 1f,
    durationMillis: Int = 2800,
    shadow: Shadow? = null
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var textWidthPx by remember { mutableFloatStateOf(0f) }
    var textHeightPx by remember { mutableFloatStateOf(0f) }

    val progress = if (isResumed) {
        val transition = rememberInfiniteTransition(label = "yana_red_white_sweep")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "yana_sweep_progress"
        )
        animated
    } else {
        0f
    }

    val safeW = textWidthPx.coerceAtLeast(180f)
    val safeH = textHeightPx.coerceAtLeast(36f)
    val bandWidth = safeW * 0.55f

    // Menyapu dari sebelum huruf awal hingga melewati huruf akhir, lalu mengulang dari awal
    val brush = if (isResumed) {
        val startX = -bandWidth + progress * (safeW + bandWidth * 2f)
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFDC2626),
                Color(0xFFEF4444),
                Color(0xFFFFFFFF),
                Color(0xFFFFFFFF),
                Color(0xFFEF4444),
                Color(0xFFDC2626)
            ),
            start = Offset(startX, 0f),
            end = Offset(startX + bandWidth, safeH * 0.45f)
        )
    } else {
        // Saat layar dijeda, tampilkan nuansa merah atas / putih bawah yang statis & ringan
        Brush.verticalGradient(
            0.0f to Color(0xFFEF4444),
            0.48f to Color(0xFFDC2626),
            0.54f to Color(0xFFFFFFFF),
            1.0f to Color(0xFFFFFFFF)
        )
    }

    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { result ->
            textWidthPx = result.size.width.toFloat()
            textHeightPx = result.size.height.toFloat()
        },
        style = TextStyle(
            brush = brush,
            alpha = alpha,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            letterSpacing = letterSpacing,
            shadow = shadow
        ),
        modifier = modifier
    )
}
