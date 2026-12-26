package com.febri.tv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.febri.tv.data.model.EpgNowNext
import com.febri.tv.data.network.NetworkClient
import com.febri.tv.data.network.SubtitleTranslator
import com.febri.tv.ui.components.ChannelCard
import com.febri.tv.ui.theme.FebriError
import com.febri.tv.ui.theme.YanaRed
import com.febri.tv.util.Formatters
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    channel: Channel,
    allChannels: List<Channel>,
    isFavorite: Boolean,
    epgNowNext: EpgNowNext,
    getNowNext: (Channel) -> EpgNowNext,
    favoriteIds: Set<String>,
    openInLandscape: Boolean,
    showEpgInfo: Boolean,
    lowBufferMode: Boolean,
    isConnected: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volumeLevel by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var isMuted by remember { mutableStateOf(false) }

    var isFullscreen by remember { mutableStateOf(openInLandscape) }
    var isLandscape by remember { mutableStateOf(openInLandscape) }
    var showControls by remember { mutableStateOf(true) }
    var showChannelSheet by remember { mutableStateOf(false) }

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var wasPlayingBeforePause by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var isPlayerResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    val latestIsConnected by rememberUpdatedState(isConnected)
    val latestIsFullscreen by rememberUpdatedState(isFullscreen)

    // Jam real-time WIB ringan di pojok kiri bawah pemutar (berhenti otomatis saat layar dijeda)
    val wibFormatter = remember {
        SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }
    }
    var wibTime by remember { mutableStateOf(wibFormatter.format(Date())) }

    // State subtitle otomatis (Bahasa Indonesia) — audio asli siaran tidak diubah
    var autoSubtitleEnabled by rememberSaveable { mutableStateOf(false) }
    var hasTextTrack by remember { mutableStateOf(false) }
    var tracksEvaluated by remember { mutableStateOf(false) }
    var activeTextLanguage by remember { mutableStateOf<String?>(null) }
    var rawCueText by remember { mutableStateOf("") }
    var translatedSubtitleText by remember { mutableStateOf("") }
    var subtitleStatus by remember { mutableStateOf<String?>(null) }

    // State ukuran layar (Fit / Full / Zoom) & kualitas video Media3
    var resizeOptionName by rememberSaveable { mutableStateOf(VideoResizeOption.FIT.name) }
    val resizeOption = VideoResizeOption.entries.firstOrNull { it.name == resizeOptionName }
        ?: VideoResizeOption.FIT
    var showQualitySheet by remember { mutableStateOf(false) }
    var availableQualities by remember { mutableStateOf(listOf(VideoQualityOption.AUTO)) }
    var selectedQualityId by remember { mutableStateOf(VideoQualityOption.AUTO.id) }

    // Konfigurasi ExoPlayer dengan OkHttpDataSource & buffer adaptif untuk hemat RAM
    val exoPlayer = remember(lowBufferMode) {
        val okHttpDataSourceFactory = OkHttpDataSource.Factory(NetworkClient.okHttpClient)
            .setUserAgent(NetworkClient.DEFAULT_USER_AGENT)
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpDataSourceFactory)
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

    // Listener status pemutar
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

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = mapPlaybackError(error, latestIsConnected)
            }

            override fun onTracksChanged(tracks: Tracks) {
                var foundTextTrack = false
                var selectedLang: String? = null
                var fallbackLang: String? = null
                val videoOptions = mutableListOf<VideoQualityOption>()

                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_TEXT) {
                        for (i in 0 until group.length) {
                            if (group.isTrackSupported(i)) {
                                foundTextTrack = true
                                val lang = group.getTrackFormat(i).language
                                if (fallbackLang == null && !lang.isNullOrBlank()) {
                                    fallbackLang = lang
                                }
                                if (group.isTrackSelected(i)) {
                                    selectedLang = lang
                                }
                            }
                        }
                    } else if (group.type == C.TRACK_TYPE_VIDEO) {
                        val mediaGroup = group.mediaTrackGroup
                        for (i in 0 until group.length) {
                            if (group.isTrackSupported(i)) {
                                val fmt = group.getTrackFormat(i)
                                val h = fmt.height
                                val br = fmt.bitrate
                                if (h > 0) {
                                    val id = "${mediaGroup.id}_${i}_${h}_$br"
                                    val label = "${h}p"
                                    videoOptions.add(
                                        VideoQualityOption(
                                            id = id,
                                            label = label,
                                            height = h,
                                            bitrate = br,
                                            override = TrackSelectionOverride(mediaGroup, i)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                val sortedVideos = videoOptions
                    .sortedWith(compareByDescending<VideoQualityOption> { it.height }.thenByDescending { it.bitrate })
                    .distinctBy { it.label }
                availableQualities = listOf(VideoQualityOption.AUTO) + sortedVideos
                if (availableQualities.none { it.id == selectedQualityId }) {
                    selectedQualityId = VideoQualityOption.AUTO.id
                }

                hasTextTrack = foundTextTrack
                activeTextLanguage = selectedLang ?: fallbackLang
                tracksEvaluated = true
            }

            override fun onCues(cueGroup: CueGroup) {
                val combined = cueGroup.cues
                    .mapNotNull { it.text?.toString()?.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("\n")
                rawCueText = combined
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Aktif/nonaktifkan pembacaan track subtitle Media3 tanpa mengubah audio asli
    LaunchedEffect(exoPlayer, autoSubtitleEnabled) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !autoSubtitleEnabled)
        if (autoSubtitleEnabled) {
            builder.setPreferredTextLanguages("id", "in", "en")
        }
        exoPlayer.trackSelectionParameters = builder.build()
        if (!autoSubtitleEnabled) {
            rawCueText = ""
            translatedSubtitleText = ""
            subtitleStatus = null
        }
    }

    // Terjemahkan cue subtitle aktif ke Bahasa Indonesia secara otomatis
    LaunchedEffect(
        autoSubtitleEnabled,
        rawCueText,
        activeTextLanguage,
        isConnected,
        hasTextTrack,
        tracksEvaluated
    ) {
        if (!autoSubtitleEnabled) {
            translatedSubtitleText = ""
            subtitleStatus = null
            return@LaunchedEffect
        }

        if (rawCueText.isBlank()) {
            translatedSubtitleText = ""
            subtitleStatus = when {
                !tracksEvaluated -> "Memeriksa track subtitle..."
                !hasTextTrack -> "Stream ini tidak memiliki track subtitle/CC bawaan"
                else -> null
            }
            return@LaunchedEffect
        }

        if (SubtitleTranslator.isIndonesianLanguageCode(activeTextLanguage)) {
            translatedSubtitleText = rawCueText
            subtitleStatus = null
            return@LaunchedEffect
        }

        if (!isConnected) {
            translatedSubtitleText = rawCueText
            subtitleStatus = "Offline · menampilkan teks asli"
            return@LaunchedEffect
        }

        val result = SubtitleTranslator.translateToIndonesian(rawCueText, activeTextLanguage)
        result.onSuccess { translated ->
            translatedSubtitleText = translated
            subtitleStatus = null
        }.onFailure {
            translatedSubtitleText = rawCueText
            subtitleStatus = "Terjemahan sementara gagal · teks asli"
        }
    }

    // Muat stream channel yang dipilih pengguna
    LaunchedEffect(channel.streamUrl, retryCounter) {
        errorMessage = null
        isBuffering = true
        hasTextTrack = false
        tracksEvaluated = false
        activeTextLanguage = null
        rawCueText = ""
        translatedSubtitleText = ""
        subtitleStatus = null
        availableQualities = listOf(VideoQualityOption.AUTO)
        selectedQualityId = VideoQualityOption.AUTO.id
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .build()
        val mediaItem = MediaItem.fromUri(channel.streamUrl)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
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
    LaunchedEffect(showControls, isPlaying, errorMessage) {
        if (showControls && isPlaying && errorMessage == null && !showChannelSheet) {
            delay(4000)
            showControls = false
        }
    }

    // Update jam real-time WIB hanya saat layar aktif agar ringan di vivo Y18
    LaunchedEffect(isPlayerResumed) {
        if (isPlayerResumed) {
            while (true) {
                wibTime = wibFormatter.format(Date())
                delay(1000L)
            }
        }
    }

    // Lifecycle pause/resume agar hemat RAM & baterai
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isPlayerResumed = false
                    wasPlayingBeforePause = exoPlayer.isPlaying
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    isPlayerResumed = true
                    if (errorMessage == null && wasPlayingBeforePause) {
                        exoPlayer.play()
                    }
                    if (latestIsFullscreen) {
                        applyImmersiveFullscreen(activity, true)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Orientasi & mode fullscreen edge-to-edge (immersive + cutout short edges untuk vivo Y18)
    DisposableEffect(activity, isLandscape, isFullscreen) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        applyImmersiveFullscreen(activity, isFullscreen)

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            applyImmersiveFullscreen(activity, false)
        }
    }

    BackHandler {
        if (isFullscreen || isLandscape) {
            isFullscreen = false
            isLandscape = false
        } else {
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Area Video
        Box(
            modifier = Modifier
                .then(
                    if (isFullscreen || isLandscape) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    }
                )
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showControls = !showControls }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = resizeOption.mode
                        subtitleView?.visibility = View.GONE
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                    if (view.resizeMode != resizeOption.mode) {
                        view.resizeMode = resizeOption.mode
                    }
                    // Sembunyikan subtitle bawaan agar tidak tumpang tindih dengan overlay terjemahan ID
                    if (view.subtitleView?.visibility != View.GONE) {
                        view.subtitleView?.visibility = View.GONE
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Watermark teks halus "YANA TV" berwarna putih di kiri atas (tidak menghalangi sentuhan/kontrol)
            if (!showControls && errorMessage == null) {
                Text(
                    text = "YANA TV",
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.4.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.6f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 14.dp)
                )

                // Logo/watermark "YANA TV" putih + jam real-time WIB di kiri bawah (tidak menghalangi sentuhan/kontrol)
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = "YANA TV",
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.2.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.6f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 4f
                            )
                        )
                    )
                    Text(
                        text = "$wibTime WIB",
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.6.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 1.2f),
                                blurRadius = 3f
                            )
                        ),
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }

            // Overlay subtitle terjemahan Bahasa Indonesia di bagian bawah (tidak menghalangi sentuhan)
            if (autoSubtitleEnabled && errorMessage == null) {
                val showSubtitleText = translatedSubtitleText.isNotBlank()
                val showSubtitleNote = !showSubtitleText && !isBuffering && subtitleStatus != null
                if (showSubtitleText || showSubtitleNote) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(
                                start = 18.dp,
                                end = 18.dp,
                                bottom = if (showControls) 56.dp else 48.dp
                            )
                    ) {
                        if (showSubtitleText) {
                            Text(
                                text = translatedSubtitleText,
                                color = Color.White,
                                fontSize = if (isFullscreen || isLandscape) 15.sp else 13.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                lineHeight = if (isFullscreen || isLandscape) 20.sp else 17.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        if (subtitleStatus != null) {
                            Text(
                                text = subtitleStatus.orEmpty(),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(top = if (showSubtitleText) 4.dp else 0.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Loading indicator
            if (isBuffering && errorMessage == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = YanaRed,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            // Error overlay + Tombol Coba Lagi
            if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Siaran Tidak Dapat Diputar",
                            style = MaterialTheme.typography.titleMedium,
                            color = FebriError
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { retryCounter++ },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Coba Lagi")
                            }
                        }
                    }
                }
            }

            // Overlay kontrol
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
                                    Color.Black.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    // Bar atas
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = Formatters.normalizeCategory(channel.groupTitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { showQualitySheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.HighQuality,
                                contentDescription = "Kualitas video & ukuran layar",
                                tint = if (selectedQualityId != VideoQualityOption.AUTO.id) YanaRed else Color.White
                            )
                        }
                        IconButton(onClick = { autoSubtitleEnabled = !autoSubtitleEnabled }) {
                            Icon(
                                imageVector = if (autoSubtitleEnabled) {
                                    Icons.Rounded.ClosedCaption
                                } else {
                                    Icons.Rounded.ClosedCaptionOff
                                },
                                contentDescription = if (autoSubtitleEnabled) {
                                    "Matikan Subtitle Otomatis (ID)"
                                } else {
                                    "Nyalakan Subtitle Otomatis (ID)"
                                },
                                tint = if (autoSubtitleEnabled) YanaRed else Color.White
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(channel.id) }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorit",
                                tint = if (isFavorite) YanaRed else Color.White
                            )
                        }
                        IconButton(onClick = { showChannelSheet = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.List,
                                contentDescription = "Daftar channel",
                                tint = Color.White
                            )
                        }
                    }

                    // Kontrol tengah: Prev / Play-Pause / Next
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPreviousChannel,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Channel sebelumnya",
                                tint = Color.White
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
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(YanaRed)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Jeda" else "Putar",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(
                            onClick = onNextChannel,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Channel berikutnya",
                                tint = Color.White
                            )
                        }
                    }

                    // Bar bawah: Volume, Rotasi, Fullscreen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { isMuted = !isMuted }) {
                            Icon(
                                imageVector = if (isMuted || volumeLevel == 0f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = if (isMuted) "Aktifkan suara" else "Bisukan",
                                tint = Color.White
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
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val nextIdx = (VideoResizeOption.entries.indexOf(resizeOption) + 1) %
                                    VideoResizeOption.entries.size
                                resizeOptionName = VideoResizeOption.entries[nextIdx].name
                            }
                        ) {
                            Text(
                                text = resizeOption.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { isLandscape = !isLandscape }) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = "Ubah orientasi layar",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = {
                            val next = !isFullscreen
                            isFullscreen = next
                            isLandscape = next
                        }) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullscreen) "Keluar layar penuh" else "Layar penuh",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Panel info channel & EPG (mode portrait)
        if (!isFullscreen && !isLandscape) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = channel.displayName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = Formatters.normalizeCategory(channel.groupTitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                if (showEpgInfo) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Jadwal Acara",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val now = epgNowNext.current
                            val next = epgNowNext.next
                            if (now != null) {
                                Text(
                                    text = "${Formatters.formatTime(now.startMillis)} - ${Formatters.formatTime(now.stopMillis)} · ${now.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val duration = (now.stopMillis - now.startMillis).coerceAtLeast(1L)
                                val elapsed = (System.currentTimeMillis() - now.startMillis).coerceIn(0L, duration)
                                LinearProgressIndicator(
                                    progress = { elapsed.toFloat() / duration.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                if (now.description.isNotBlank()) {
                                    Text(
                                        text = now.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (next != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Berikutnya (${Formatters.formatTime(next.startMillis)}): ${next.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    text = "Jadwal acara belum tersedia untuk channel ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Kontrol Subtitle Otomatis (ID) — audio asli siaran tetap diputar apa adanya
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { autoSubtitleEnabled = !autoSubtitleEnabled }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (autoSubtitleEnabled) {
                                Icons.Rounded.ClosedCaption
                            } else {
                                Icons.Rounded.ClosedCaptionOff
                            },
                            contentDescription = null,
                            tint = if (autoSubtitleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Subtitle Otomatis (ID)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val subDesc = when {
                                !autoSubtitleEnabled -> "Audio asli tetap diputar · ketuk untuk aktifkan"
                                !tracksEvaluated -> "Memeriksa track subtitle pada stream..."
                                !hasTextTrack -> "Stream ini tidak menyediakan track subtitle/CC bawaan"
                                SubtitleTranslator.isIndonesianLanguageCode(activeTextLanguage) ->
                                    "Subtitle Bahasa Indonesia bawaan aktif"
                                else -> "Menerjemahkan subtitle ke Bahasa Indonesia"
                            }
                            Text(
                                text = subDesc,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (autoSubtitleEnabled && tracksEvaluated && !hasTextTrack) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary.takeIf { autoSubtitleEnabled }
                                        ?: MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = autoSubtitleEnabled,
                            onCheckedChange = { autoSubtitleEnabled = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showChannelSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.List, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ganti Channel")
                    }
                    Button(
                        onClick = {
                            isFullscreen = true
                            isLandscape = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Rounded.Fullscreen, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Layar Penuh")
                    }
                }
            }
        }
    }

    if (showChannelSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showChannelSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Text(
                text = "Pilih Channel (${allChannels.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(allChannels, key = { "sheet_${it.id}" }) { ch ->
                    ChannelCard(
                        channel = ch,
                        isFavorite = ch.id in favoriteIds,
                        epgNowNext = getNowNext(ch),
                        onClick = {
                            showChannelSheet = false
                            onSelectChannel(ch)
                        },
                        onToggleFavorite = { onToggleFavorite(ch.id) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showQualitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQualitySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Ukuran Layar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoResizeOption.entries.forEach { option ->
                        val selected = resizeOption == option
                        FilterChip(
                            selected = selected,
                            onClick = { resizeOptionName = option.name },
                            label = { Text(option.label) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Text(
                    text = "Kualitas Video",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val nonAutoCount = availableQualities.count { !it.isAuto }
                if (nonAutoCount <= 1) {
                    Text(
                        text = if (nonAutoCount == 1) {
                            "Stream ini hanya menyediakan 1 resolusi video (${availableQualities.last().label})."
                        } else {
                            "Stream ini tidak mencantumkan daftar resolusi terpisah; mode Otomatis aktif."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                availableQualities.forEach { option ->
                    val selected = selectedQualityId == option.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedQualityId = option.id
                                val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                if (!option.isAuto && option.override != null) {
                                    builder.setOverrideForType(option.override)
                                }
                                exoPlayer.trackSelectionParameters = builder.build()
                                showQualitySheet = false
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (option.isAuto) "Otomatis (Adaptif)" else option.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private enum class VideoResizeOption(val label: String, val mode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Full", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM)
}

private data class VideoQualityOption(
    val id: String,
    val label: String,
    val height: Int,
    val bitrate: Int,
    val override: TrackSelectionOverride? = null,
    val isAuto: Boolean = false
) {
    companion object {
        val AUTO = VideoQualityOption(
            id = "auto",
            label = "Otomatis",
            height = 0,
            bitrate = 0,
            override = null,
            isAuto = true
        )
    }
}

private fun mapPlaybackError(error: PlaybackException, isConnected: Boolean): String {
    if (!isConnected) {
        return "Perangkat sedang offline. Periksa koneksi internet Anda lalu coba lagi."
    }
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            "Koneksi ke server siaran gagal atau waktu habis."
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
            "Server menolak atau stream tidak ditemukan (${error.message ?: "HTTP error"})."
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ->
            "Format siaran tidak didukung oleh pemutar."
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED ->
            "Perangkat gagal memproses video stream ini."
        else ->
            error.localizedMessage ?: "Terjadi kendala saat memutar channel."
    }
}

private fun applyImmersiveFullscreen(activity: Activity?, enabled: Boolean) {
    val window = activity?.window ?: return
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (enabled) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        WindowCompat.setDecorFitsSystemWindows(window, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            window.attributes = lp
        }
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}
