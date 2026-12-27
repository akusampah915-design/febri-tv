package com.febri.tv.ui.components

import android.content.Context
import android.media.AudioManager
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.febri.tv.data.model.Channel
import com.febri.tv.data.network.NetworkClient
import com.febri.tv.data.network.SubtitleTranslator
import com.febri.tv.ui.theme.FebriError
import com.febri.tv.ui.theme.YanaRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class InlineResizeMode(val label: String, val mode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Full", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM)
}

private data class InlineQualityOption(
    val id: String,
    val label: String,
    val groupIndex: Int = -1,
    val trackIndex: Int = -1
) {
    companion object {
        val AUTO = InlineQualityOption(id = "auto", label = "Otomatis")
    }
}

/**
 * Pemutar video Media3/ExoPlayer di bagian atas layar Beranda (16:9).
 * Mendukung kontrol prev/next, play/pause, status LIVE/kualitas, volume/mute,
 * pilihan resolusi & ukuran layar, Subtitle Otomatis (ID), watermark putih YANA TV
 * (kiri atas & kiri bawah + jam real-time WIB), serta ekspansi ke Fullscreen immersive.
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopInlinePlayer(
    channel: Channel?,
    hasChannels: Boolean,
    isFavorite: Boolean,
    lowBufferMode: Boolean,
    isConnected: Boolean,
    isPausedForFullscreen: Boolean,
    onToggleFavorite: (String) -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onEnterFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volumeLevel by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var isMuted by remember { mutableStateOf(false) }

    var showControls by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }

    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    // Jam real-time WIB ringan di pojok kiri bawah pemutar (berhenti saat dijeda)
    val wibFormatter = remember {
        SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }
    }
    var wibTime by remember { mutableStateOf(wibFormatter.format(Date())) }

    // Subtitle otomatis Bahasa Indonesia (audio asli tidak diubah)
    var autoSubtitleEnabled by rememberSaveable { mutableStateOf(false) }
    var hasTextTrack by remember { mutableStateOf(false) }
    var tracksEvaluated by remember { mutableStateOf(false) }
    var rawCueText by remember { mutableStateOf("") }
    var translatedSubtitleText by remember { mutableStateOf("") }
    var subtitleStatus by remember { mutableStateOf<String?>(null) }

    // Pilihan ukuran layar & resolusi Media3
    var resizeName by rememberSaveable { mutableStateOf(InlineResizeMode.FIT.name) }
    val resizeOption = InlineResizeMode.entries.firstOrNull { it.name == resizeName }
        ?: InlineResizeMode.FIT
    var showQualitySheet by remember { mutableStateOf(false) }
    var availableQualities by remember { mutableStateOf(listOf(InlineQualityOption.AUTO)) }
    var selectedQualityId by remember { mutableStateOf(InlineQualityOption.AUTO.id) }

    val latestConnected by rememberUpdatedState(isConnected)
    val latestPausedForFs by rememberUpdatedState(isPausedForFullscreen)

    val exoPlayer = remember(lowBufferMode) {
        val okHttpFactory = OkHttpDataSource.Factory(NetworkClient.okHttpClient)
            .setUserAgent(NetworkClient.DEFAULT_USER_AGENT)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        val loadControl = if (lowBufferMode) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(1500, 12000, 1000, 1500)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(2500, 25000, 1500, 2500)
                .build()
        }
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    // Listener Media3
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    videoHeight = videoSize.height
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                tracksEvaluated = true
                hasTextTrack = tracks.groups.any { group ->
                    group.type == C.TRACK_TYPE_TEXT &&
                        (0 until group.length).any { idx -> group.isTrackSupported(idx) }
                }

                val qualityList = mutableListOf(InlineQualityOption.AUTO)
                val seenHeights = mutableSetOf<Int>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_VIDEO) {
                        for (tIdx in 0 until group.length) {
                            if (group.isTrackSupported(tIdx)) {
                                val fmt = group.getTrackFormat(tIdx)
                                val h = fmt.height
                                if (h > 0 && seenHeights.add(h)) {
                                    qualityList.add(
                                        InlineQualityOption(
                                            id = "${gIdx}_$tIdx",
                                            label = "${h}p",
                                            groupIndex = gIdx,
                                            trackIndex = tIdx
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                availableQualities = listOf(InlineQualityOption.AUTO) +
                    qualityList.drop(1).sortedByDescending {
                        it.label.removeSuffix("p").toIntOrNull() ?: 0
                    }
            }

            override fun onCues(cueGroup: CueGroup) {
                val joined = cueGroup.cues
                    .mapNotNull { it.text?.toString()?.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("\n")
                rawCueText = joined
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                errorMessage = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        if (!latestConnected) {
                            "Tidak ada koneksi internet. Periksa jaringan Anda."
                        } else {
                            "Koneksi ke siaran terputus atau timeout."
                        }
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                        "Link siaran tidak aktif atau akses ditolak server."
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
                        "Format siaran tidak didukung perangkat ini."
                    else ->
                        "Siaran gagal diputar. Ketuk Coba Lagi atau pilih channel lain."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Muat & putar otomatis saat channel dipilih
    LaunchedEffect(channel?.streamUrl, retryCounter, isPausedForFullscreen) {
        if (channel == null) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            errorMessage = null
            isBuffering = false
            isPlaying = false
            videoHeight = 0
            return@LaunchedEffect
        }
        if (isPausedForFullscreen) {
            exoPlayer.pause()
            return@LaunchedEffect
        }
        errorMessage = null
        isBuffering = true
        videoHeight = 0
        hasTextTrack = false
        tracksEvaluated = false
        rawCueText = ""
        translatedSubtitleText = ""
        subtitleStatus = null
        availableQualities = listOf(InlineQualityOption.AUTO)
        selectedQualityId = InlineQualityOption.AUTO.id
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .build()
        exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = isResumed
    }

    // Subtitle Otomatis (ID)
    LaunchedEffect(autoSubtitleEnabled, hasTextTrack, tracksEvaluated, rawCueText, channel?.streamUrl) {
        if (!autoSubtitleEnabled) {
            translatedSubtitleText = ""
            subtitleStatus = null
            return@LaunchedEffect
        }
        if (!tracksEvaluated) {
            subtitleStatus = "Memeriksa subtitle..."
            return@LaunchedEffect
        }
        if (!hasTextTrack) {
            translatedSubtitleText = ""
            subtitleStatus = "Stream ini belum memiliki track subtitle bawaan."
            return@LaunchedEffect
        }
        if (rawCueText.isBlank()) {
            translatedSubtitleText = ""
            subtitleStatus = "Subtitle ID aktif"
            return@LaunchedEffect
        }
        subtitleStatus = null
        val result = SubtitleTranslator.translateToIndonesian(rawCueText)
        result
            .onSuccess { translated ->
                translatedSubtitleText = translated
                subtitleStatus = null
            }
            .onFailure {
                translatedSubtitleText = rawCueText
                subtitleStatus = "Menampilkan subtitle asli (terjemahan offline)"
            }
    }

    // Volume / mute
    LaunchedEffect(isMuted, volumeLevel) {
        exoPlayer.volume = if (isMuted) 0f else 1f
        if (!isMuted) {
            val target = (volumeLevel * maxVolume).toInt().coerceIn(0, maxVolume)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    // Auto-hide kontrol setelah 4 detik saat sedang memutar
    LaunchedEffect(showControls, isPlaying, errorMessage, channel?.id) {
        if (channel != null && showControls && isPlaying && errorMessage == null) {
            delay(4000L)
            showControls = false
        }
    }

    // Jam WIB ringan hanya saat layar aktif
    LaunchedEffect(isResumed, isPausedForFullscreen) {
        if (isResumed && !isPausedForFullscreen) {
            while (true) {
                wibTime = wibFormatter.format(Date())
                delay(1000L)
            }
        }
    }

    // Pause/resume lifecycle
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isResumed = false
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    if (!latestPausedForFs && errorMessage == null && channel != null) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val qualityBadgeText = when {
        videoHeight >= 1080 -> "FHD"
        videoHeight >= 720 -> "HD"
        videoHeight > 0 -> "${videoHeight}p"
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (channel != null) {
                    showControls = !showControls
                }
            }
    ) {
        if (channel == null) {
            // Tampilan awal area player saat belum ada channel dipilih
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1A0D0F), Color(0xFF09090B))
                        )
                    )
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LiveTv,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "YANA TV",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.4.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (hasChannels) {
                        "Pilih kartu channel di bawah untuk mulai menonton"
                    } else {
                        "Tambahkan playlist URL/M3U/JSON untuk mulai menonton"
                    },
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        resizeMode = resizeOption.mode
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        subtitleView?.visibility = View.GONE
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                    if (view.resizeMode != resizeOption.mode) {
                        view.resizeMode = resizeOption.mode
                    }
                    if (view.subtitleView?.visibility != View.GONE) {
                        view.subtitleView?.visibility = View.GONE
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Watermark putih "YANA TV" kiri atas & kiri bawah + jam real-time WIB
            if (!showControls && errorMessage == null) {
                Text(
                    text = "YANA TV",
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.2.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 10.dp)
                )

                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = "YANA TV",
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 11.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.0.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 1.2f),
                                blurRadius = 3.5f
                            )
                        )
                    )
                    Text(
                        text = "$wibTime WIB",
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.7f),
                                offset = Offset(0f, 1.2f),
                                blurRadius = 3f
                            )
                        )
                    )
                }
            }

            // Subtitle Otomatis (ID)
            if (autoSubtitleEnabled && errorMessage == null) {
                val showText = translatedSubtitleText.isNotBlank()
                val showNote = !showText && !isBuffering && subtitleStatus != null
                if (showText || showNote) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = if (showControls) 44.dp else 40.dp
                            )
                    ) {
                        if (showText) {
                            Text(
                                text = translatedSubtitleText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (subtitleStatus != null) {
                            Text(
                                text = subtitleStatus.orEmpty(),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .padding(top = if (showText) 3.dp else 0.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Loading indicator
            if (isBuffering && errorMessage == null) {
                CircularProgressIndicator(
                    color = YanaRed,
                    strokeWidth = 2.8.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                )
            }

            // Error state jelas di area player tanpa crash
            if (errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.86f))
                        .padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Siaran Tidak Dapat Diputar",
                        color = FebriError,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { retryCounter++ },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = YanaRed)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Coba Lagi", fontSize = 12.sp)
                    }
                }
            }

            // Kontrol overlay pemutar atas
            androidx.compose.animation.AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.8f)
                                )
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    // Bar atas: LIVE/HD badge, nama channel, quality, CC, favorite
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (errorMessage == null) YanaRed else Color.Gray)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (qualityBadgeText != null) "LIVE · $qualityBadgeText" else "LIVE",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = channel.displayName,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showQualitySheet = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HighQuality,
                                contentDescription = "Kualitas video & ukuran layar",
                                tint = if (selectedQualityId != InlineQualityOption.AUTO.id) YanaRed else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { autoSubtitleEnabled = !autoSubtitleEnabled },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (autoSubtitleEnabled) {
                                    Icons.Rounded.ClosedCaption
                                } else {
                                    Icons.Rounded.ClosedCaptionOff
                                },
                                contentDescription = "Subtitle Otomatis (ID)",
                                tint = if (autoSubtitleEnabled) YanaRed else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(channel.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorit",
                                tint = if (isFavorite) YanaRed else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Bar tengah: Prev / Play-Pause / Next
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPreviousChannel,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Channel sebelumnya",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    if (errorMessage != null) retryCounter++ else exoPlayer.play()
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(YanaRed)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Jeda" else "Putar",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        IconButton(
                            onClick = onNextChannel,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Channel berikutnya",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Bar bawah: Volume, Resize, Fullscreen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted || volumeLevel == 0f) {
                                    Icons.Rounded.VolumeOff
                                } else {
                                    Icons.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) "Aktifkan suara" else "Bisukan",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Slider(
                            value = if (isMuted) 0f else volumeLevel,
                            onValueChange = {
                                isMuted = false
                                volumeLevel = it
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = YanaRed,
                                activeTrackColor = YanaRed,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        )
                        TextButton(
                            onClick = {
                                val nextIdx = (InlineResizeMode.entries.indexOf(resizeOption) + 1) %
                                    InlineResizeMode.entries.size
                                resizeName = InlineResizeMode.entries[nextIdx].name
                            }
                        ) {
                            Text(
                                text = resizeOption.label,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = onEnterFullscreen,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "Layar penuh",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQualitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showQualitySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Ukuran Layar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InlineResizeMode.entries.forEach { option ->
                        val selected = resizeOption == option
                        FilterChip(
                            selected = selected,
                            onClick = { resizeName = option.name },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                Text(
                    text = "Kualitas / Resolusi Video",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (availableQualities.size <= 1) {
                    Text(
                        text = "Stream ini hanya menyediakan satu kualitas otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableQualities.forEach { option ->
                            val selected = selectedQualityId == option.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (selected) 1.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedQualityId = option.id
                                        val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                        if (option.groupIndex >= 0 && option.trackIndex >= 0) {
                                            val groups = exoPlayer.currentTracks.groups
                                            if (option.groupIndex < groups.size) {
                                                val targetGroup = groups[option.groupIndex]
                                                builder.setOverrideForType(
                                                    TrackSelectionOverride(
                                                        targetGroup.mediaTrackGroup,
                                                        option.trackIndex
                                                    )
                                                )
                                            }
                                        }
                                        exoPlayer.trackSelectionParameters = builder.build()
                                        showQualitySheet = false
                                    }
                            ) {
                                Text(
                                    text = option.label,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
