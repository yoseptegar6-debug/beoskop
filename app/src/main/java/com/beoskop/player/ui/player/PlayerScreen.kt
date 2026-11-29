package com.beoskop.player.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.util.TypedValue
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.res.stringResource
import com.beoskop.player.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.beoskop.player.data.drive.DriveStreamingDataSource
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopSurfaceElevated
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.Formatters
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class GestureHudType { BRIGHTNESS, VOLUME }

private data class SubtitleTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val isSelected: Boolean,
    val group: Tracks.Group
)

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    onPlayNextEpisode: (Long) -> Unit = {},
    onSeriesCompleted: (Long) -> Unit = {},
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    val loadState by viewModel.loadState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    // Player UI states
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsInteractionTick by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekPreviewMs by remember { mutableLongStateOf(0L) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var playbackEnded by remember { mutableStateOf(false) }
    var nextEpisodeCountdown by remember { mutableStateOf<Int?>(null) }
    var nextEpisodeCancelled by remember { mutableStateOf(false) }

    // Speed & 2x long-press boost
    var currentSpeed by remember { mutableFloatStateOf(1.0f) }
    var speedInitialized by remember { mutableStateOf(false) }
    var isBoost2x by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }

    // Subtitles
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var textTracks by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }

    // Orientation toggle (defaults to auto sensor landscape per PRD)
    var forcePortrait by remember { mutableStateOf(false) }

    // Gestures HUD state
    var activeHud by remember { mutableStateOf<GestureHudType?>(null) }
    var hudPercent by remember { mutableFloatStateOf(0.5f) }
    var brightnessLevel by remember { mutableFloatStateOf(0.5f) }
    var volumeLevel by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
        )
    }
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }
    var seekFeedbackTick by remember { mutableIntStateOf(0) }

    val manualSubtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            subtitlesEnabled = true
            viewModel.selectManualSubtitle(uri)
        }
    }

    // Create ExoPlayer once with Drive OAuth OkHttpDataSource + local DefaultDataSource support
    val exoPlayer = remember {
        val driveHttpFactory = DriveStreamingDataSource.createFactory(
            baseClient = viewModel.okHttpClient,
            authManager = viewModel.driveAuthManager
        )
        val combinedFactory = DefaultDataSource.Factory(context, driveHttpFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(combinedFactory))
            .build()
            .apply {
                playWhenReady = true
            }
    }

    // Immersive landscape mode + brightness restore + screen-on lifecycle
    DisposableEffect(activity) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val originalOrientation = activity?.requestedOrientation
            ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

        if (originalBrightness in 0.01f..1.0f) {
            brightnessLevel = originalBrightness
        }

        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window?.let { w ->
            val controller = WindowCompat.getInsetsController(w, w.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            // Save final progress
            val pos = exoPlayer.currentPosition
            val dur = exoPlayer.duration
            if (dur > 0L) {
                viewModel.saveProgress(pos, dur)
            }
            exoPlayer.release()

            // Restore window brightness & orientation & system bars
            window?.let { w ->
                val params = w.attributes
                params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = params
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.getInsetsController(w, w.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = originalOrientation
        }
    }

    // Keep screen on only while playing
    LaunchedEffect(isPlaying, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        if (isPlaying) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Toggle orientation if user taps rotate button
    LaunchedEffect(forcePortrait) {
        activity?.requestedOrientation = if (forcePortrait) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    // Pause on app background & save progress
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                if (exoPlayer.isPlaying) exoPlayer.pause()
                val dur = exoPlayer.duration
                if (dur > 0L) {
                    viewModel.saveProgress(exoPlayer.currentPosition, dur)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Listen to ExoPlayer state, tracks, video size, errors
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    playbackError = null
                    val dur = exoPlayer.duration
                    if (dur > 0L) {
                        durationMs = dur
                        val size = exoPlayer.videoSize
                        viewModel.updateMetadata(dur, size.width, size.height)
                    }
                } else if (state == Player.STATE_ENDED) {
                    val dur = exoPlayer.duration
                    if (dur > 0L) viewModel.saveProgress(dur, dur)
                    controlsVisible = true
                    playbackEnded = true
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val collected = mutableListOf<SubtitleTrackOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_TEXT) {
                        for (tIdx in 0 until group.length) {
                            val format = group.getTrackFormat(tIdx)
                            val label = format.label
                                ?: format.language?.uppercase()
                                ?: "Subtitle ${collected.size + 1}"
                            collected.add(
                                SubtitleTrackOption(
                                    groupIndex = gIdx,
                                    trackIndex = tIdx,
                                    label = label,
                                    isSelected = group.isTrackSelected(tIdx),
                                    group = group
                                )
                            )
                        }
                    }
                }
                textTracks = collected
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                // Save current position immediately if connection drops mid-stream (PRD F22)
                val dur = exoPlayer.duration
                if (dur > 0L) viewModel.saveProgress(exoPlayer.currentPosition, dur)
                playbackError = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        context.getString(R.string.drive_error_disconnected)
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                        context.getString(R.string.drive_error_stream_http)
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                        "Codec video atau audio ini tidak didukung oleh perangkat kamu (${error.errorCodeName})."
                    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                    PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                        "File video tidak dapat diakses. Pastikan file masih ada dan izin belum dicabut."
                    else ->
                        "Gagal memutar video: ${error.localizedMessage ?: error.errorCodeName}"
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Initialize default speed from settings once
    LaunchedEffect(settings.defaultSpeed) {
        if (!speedInitialized) {
            currentSpeed = settings.defaultSpeed
            speedInitialized = true
            exoPlayer.playbackParameters = PlaybackParameters(currentSpeed, 1.0f)
        }
    }

    // Load or reload MediaItem when video or external subtitle/delay changes (preserving playback position!)
    var hasLoadedInitialPosition by remember { mutableStateOf(false) }
    LaunchedEffect(
        loadState.isReadyToInit,
        loadState.resolvedMediaUri,
        loadState.offlineBlocked,
        loadState.activeExternalSubtitle?.preparedUri
    ) {
        if (!loadState.isReadyToInit) return@LaunchedEffect
        if (loadState.offlineBlocked) {
            isBuffering = false
            playbackError = context.getString(R.string.drive_need_internet)
            return@LaunchedEffect
        }
        val item = loadState.videoWithProgress ?: return@LaunchedEffect
        val videoUri = loadState.resolvedMediaUri ?: return@LaunchedEffect

        val resumePos = if (!hasLoadedInitialPosition) {
            hasLoadedInitialPosition = true
            val saved = item.progress
            if (saved != null && !saved.selesai && saved.posisiMs > 0L) saved.posisiMs else 0L
        } else {
            exoPlayer.currentPosition.coerceAtLeast(0L)
        }

        val wasPlaying = exoPlayer.playWhenReady
        val builder = MediaItem.Builder().setUri(videoUri)

        val extSub = loadState.activeExternalSubtitle
        if (extSub != null) {
            val subConfig = MediaItem.SubtitleConfiguration.Builder(extSub.preparedUri)
                .setMimeType(extSub.mimeType)
                .setLabel(extSub.displayName)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }

        exoPlayer.setMediaItem(builder.build(), resumePos)
        exoPlayer.playbackParameters = PlaybackParameters(if (isBoost2x) 2.0f else currentSpeed, 1.0f)
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .build()
        exoPlayer.prepare()
        exoPlayer.playWhenReady = wasPlaying
    }

    // Apply playback speed (pitch always 1.0f per F7!)
    LaunchedEffect(currentSpeed, isBoost2x) {
        val targetSpeed = if (isBoost2x) 2.0f else currentSpeed
        exoPlayer.playbackParameters = PlaybackParameters(targetSpeed, 1.0f)
    }

    // Apply subtitle enabled toggle
    LaunchedEffect(subtitlesEnabled) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .build()
    }

    // Periodic position update + periodic Room progress save every 3s
    LaunchedEffect(exoPlayer) {
        var saveCounter = 0
        while (true) {
            if (!isSeeking) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            }
            if (exoPlayer.isPlaying && durationMs > 0L) {
                saveCounter++
                if (saveCounter >= 6) { // 6 * 500ms = 3s
                    saveCounter = 0
                    viewModel.saveProgress(currentPositionMs, durationMs)
                }
            }
            delay(500L)
        }
    }

    // Auto-hide controls after 3 seconds (F5)
    LaunchedEffect(controlsVisible, isPlaying, controlsInteractionTick, showSpeedSheet, showSubtitleSheet, isSeeking) {
        if (controlsVisible && isPlaying && !showSpeedSheet && !showSubtitleSheet && !isSeeking) {
            delay(3_000L)
            controlsVisible = false
        }
    }

    // Auto-clear seek feedback badge
    LaunchedEffect(seekFeedbackTick) {
        if (seekFeedbackText != null) {
            delay(850L)
            seekFeedbackText = null
        }
    }

    // F13: Auto-next episode with 5-second cancellable countdown, or return to Serial Detail on last episode
    LaunchedEffect(playbackEnded, nextEpisodeCancelled, loadState.nextEpisode, loadState.videoWithProgress) {
        if (!playbackEnded) return@LaunchedEffect
        val nextEp = loadState.nextEpisode
        if (nextEp != null && !nextEpisodeCancelled) {
            for (sec in 5 downTo 1) {
                nextEpisodeCountdown = sec
                delay(1_000L)
                if (nextEpisodeCancelled) {
                    nextEpisodeCountdown = null
                    return@LaunchedEffect
                }
            }
            nextEpisodeCountdown = null
            onPlayNextEpisode(nextEp.video.id)
        } else if (nextEp == null) {
            val serialId = loadState.videoWithProgress?.video?.serialId
            if (serialId != null) {
                delay(500L)
                onSeriesCompleted(serialId)
            }
        }
    }

    fun seekBy(deltaSeconds: Int) {
        val target = (exoPlayer.currentPosition + deltaSeconds * 1000L)
            .coerceIn(0L, durationMs.coerceAtLeast(0L))
        exoPlayer.seekTo(target)
        currentPositionMs = target
        seekFeedbackText = if (deltaSeconds > 0) "+${deltaSeconds} dtk" else "${deltaSeconds} dtk"
        seekFeedbackTick++
        controlsInteractionTick++
    }

    fun applyBrightness(newLevel: Float) {
        val clamped = newLevel.coerceIn(0.01f, 1.0f)
        brightnessLevel = clamped
        activity?.window?.let { w ->
            val attrs = w.attributes
            attrs.screenBrightness = clamped
            w.attributes = attrs
        }
    }

    fun applyVolume(newLevel: Float) {
        val clamped = newLevel.coerceIn(0f, 1f)
        volumeLevel = clamped
        val targetIndex = (clamped * maxVolume).roundToInt().coerceIn(0, maxVolume)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
    ) {
        // 1. Media3 PlayerView surface + SubtitleView styling
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    setBackgroundColor(AndroidColor.BLACK)
                    keepScreenOn = false
                }
            },
            update = { playerView ->
                playerView.subtitleView?.let { subView ->
                    subView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.subtitleTextSizeSp)
                    val styleCompat = when (settings.subtitleStyle) {
                        SubtitleStyle.SHADOW -> CaptionStyleCompat(
                            AndroidColor.WHITE,
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                            AndroidColor.BLACK,
                            Typeface.DEFAULT_BOLD
                        )
                        SubtitleStyle.BOX_SEMI -> CaptionStyleCompat(
                            AndroidColor.WHITE,
                            AndroidColor.argb(170, 0, 0, 0),
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_NONE,
                            AndroidColor.TRANSPARENT,
                            Typeface.DEFAULT
                        )
                        SubtitleStyle.HIGH_CONTRAST -> CaptionStyleCompat(
                            AndroidColor.rgb(255, 234, 0),
                            AndroidColor.argb(210, 0, 0, 0),
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            AndroidColor.BLACK,
                            Typeface.DEFAULT_BOLD
                        )
                    }
                    subView.setStyle(styleCompat)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Fullscreen Gesture Surface (Tap, Double Tap, Long-Press 2x, Left Brightness Drag, Right Volume Drag)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(settings.seekStepSeconds) {
                    var longPressActive = false
                    detectTapGestures(
                        onTap = {
                            controlsVisible = !controlsVisible
                            controlsInteractionTick++
                        },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) {
                                seekBy(-settings.seekStepSeconds)
                            } else {
                                seekBy(settings.seekStepSeconds)
                            }
                        },
                        onLongPress = {
                            longPressActive = true
                            isBoost2x = true
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (longPressActive) {
                                longPressActive = false
                                isBoost2x = false
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    var dragSideIsLeft = true
                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            dragSideIsLeft = startOffset.x < size.width / 2f
                            if (!dragSideIsLeft) {
                                volumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    .toFloat() / maxVolume.toFloat()
                            }
                            activeHud = if (dragSideIsLeft) GestureHudType.BRIGHTNESS else GestureHudType.VOLUME
                            hudPercent = if (dragSideIsLeft) brightnessLevel else volumeLevel
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val delta = -dragAmount / (size.height.coerceAtLeast(1) * 0.65f)
                            if (dragSideIsLeft) {
                                applyBrightness(brightnessLevel + delta)
                                hudPercent = brightnessLevel
                            } else {
                                applyVolume(volumeLevel + delta)
                                hudPercent = volumeLevel
                            }
                        },
                        onDragEnd = { activeHud = null },
                        onDragCancel = { activeHud = null }
                    )
                }
        )

        // 3. Long-press 2x speed pill
        AnimatedVisibility(
            visible = isBoost2x,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(BeoskopBlue.copy(alpha = 0.9f))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = BeoskopTextPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "2x Kecepatan",
                    style = MaterialTheme.typography.labelLarge,
                    color = BeoskopTextPrimary
                )
            }
        }

        // 4. Double-tap / button seek feedback pill
        AnimatedVisibility(
            visible = seekFeedbackText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val isBack = seekFeedbackText?.startsWith("-") == true
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(BeoskopBlack.copy(alpha = 0.78f))
                    .border(1.dp, BeoskopSky.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = if (isBack) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                    contentDescription = null,
                    tint = BeoskopSky,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = seekFeedbackText.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = BeoskopTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 5. Brightness / Volume Gesture HUD
        AnimatedVisibility(
            visible = activeHud != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val isBrightness = activeHud == GestureHudType.BRIGHTNESS
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(BeoskopSurface.copy(alpha = 0.9f))
                    .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Icon(
                    imageVector = if (isBrightness) Icons.Rounded.Brightness6 else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = BeoskopSky,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(110.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(BeoskopSurfaceBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(hudPercent.coerceIn(0f, 1f))
                            .align(Alignment.BottomCenter)
                            .clip(RoundedCornerShape(5.dp))
                            .background(BeoskopBlue)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${(hudPercent * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = BeoskopTextPrimary
                )
                Text(
                    text = if (isBrightness) "Kecerahan" else "Volume",
                    style = MaterialTheme.typography.labelSmall,
                    color = BeoskopTextSecondary
                )
            }
        }

        // 6. Buffering indicator
        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = BeoskopBlue,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
            )
        }

        // 7. Codec / File Error Overlay
        playbackError?.let { errorMsg ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(BeoskopBlack.copy(alpha = 0.88f))
                    .padding(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = BeoskopDanger,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Tidak Dapat Memutar Video",
                    style = MaterialTheme.typography.titleLarge,
                    color = BeoskopTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onBack) {
                        Text("Kembali")
                    }
                    Button(
                        onClick = {
                            playbackError = null
                            exoPlayer.prepare()
                            exoPlayer.play()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BeoskopBlue)
                    ) {
                        Text("Coba Lagi")
                    }
                }
            }
        }

        // 7.5. Auto-Next Episode 5-Second Countdown Card (F13)
        val countdownSec = nextEpisodeCountdown
        val upcomingEpisode = loadState.nextEpisode
        if (countdownSec != null && upcomingEpisode != null && playbackError == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 24.dp, vertical = 92.dp)
                    .width(300.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BeoskopSurface.copy(alpha = 0.94f))
                    .border(1.dp, BeoskopSky.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.player_next_episode_in, countdownSec),
                    style = MaterialTheme.typography.labelLarge,
                    color = BeoskopSky,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = upcomingEpisode.video.judul,
                    style = MaterialTheme.typography.titleSmall,
                    color = BeoskopTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            nextEpisodeCancelled = true
                            nextEpisodeCountdown = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                    }
                    Button(
                        onClick = {
                            nextEpisodeCountdown = null
                            onPlayNextEpisode(upcomingEpisode.video.id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BeoskopBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.player_play_now))
                    }
                }
            }
        }

        // 8. Controls Chrome (Top Bar + Center Transport + Bottom Seek Bar)
        AnimatedVisibility(
            visible = controlsVisible && playbackError == null && !isBoost2x,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to BeoskopBlack.copy(alpha = 0.78f),
                            0.3f to Color.Transparent,
                            0.7f to Color.Transparent,
                            1f to BeoskopBlack.copy(alpha = 0.86f)
                        )
                    )
            ) {
                // Top Bar: Back, Title, Subtitle, Speed, Rotate
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = BeoskopTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = loadState.videoWithProgress?.video?.judul ?: "BEOSKOP",
                        style = MaterialTheme.typography.titleMedium,
                        color = BeoskopTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Subtitle Button
                    IconButton(
                        onClick = {
                            showSubtitleSheet = true
                            controlsInteractionTick++
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Subtitles,
                            contentDescription = "Subtitle",
                            tint = if (subtitlesEnabled && (textTracks.isNotEmpty() || loadState.activeExternalSubtitle != null)) {
                                BeoskopSky
                            } else {
                                BeoskopTextPrimary
                            }
                        )
                    }

                    // Speed Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BeoskopSurface.copy(alpha = 0.7f))
                            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(8.dp))
                            .clickable {
                                showSpeedSheet = true
                                controlsInteractionTick++
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Kecepatan",
                                tint = BeoskopSky,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Formatters.formatSpeed(currentSpeed),
                                style = MaterialTheme.typography.labelLarge,
                                color = BeoskopTextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Orientation toggle button
                    IconButton(
                        onClick = {
                            forcePortrait = !forcePortrait
                            controlsInteractionTick++
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "Putar layar",
                            tint = BeoskopTextPrimary
                        )
                    }
                }

                // Center Play/Pause + Rewind/Forward transport buttons
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { seekBy(-settings.seekStepSeconds) },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(BeoskopBlack.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "Mundur ${settings.seekStepSeconds} detik",
                            tint = BeoskopTextPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            controlsInteractionTick++
                        },
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(BeoskopBlue)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda" else "Putar",
                            tint = BeoskopTextPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    IconButton(
                        onClick = { seekBy(settings.seekStepSeconds) },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(BeoskopBlack.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Maju ${settings.seekStepSeconds} detik",
                            tint = BeoskopTextPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Bottom Bar: Seek bar, timecodes, inline volume slider & quick buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    val displayedPos = if (isSeeking) seekPreviewMs else currentPositionMs
                    val maxDur = durationMs.coerceAtLeast(1L)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Formatters.formatDuration(displayedPos),
                            style = MaterialTheme.typography.labelLarge,
                            color = BeoskopTextPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Slider(
                            value = displayedPos.coerceIn(0L, maxDur).toFloat(),
                            onValueChange = { value ->
                                isSeeking = true
                                seekPreviewMs = value.toLong()
                                controlsInteractionTick++
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(seekPreviewMs)
                                currentPositionMs = seekPreviewMs
                                isSeeking = false
                                controlsInteractionTick++
                            },
                            valueRange = 0f..maxDur.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = BeoskopSky,
                                activeTrackColor = BeoskopBlue,
                                inactiveTrackColor = BeoskopTextSecondary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = Formatters.formatDuration(durationMs),
                            style = MaterialTheme.typography.labelLarge,
                            color = BeoskopTextSecondary
                        )
                    }

                    // Bottom secondary row: Volume slider (F8) + gesture hint
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.width(190.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Volume",
                                tint = BeoskopSky,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Slider(
                                value = volumeLevel,
                                onValueChange = {
                                    applyVolume(it)
                                    controlsInteractionTick++
                                },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = BeoskopSky,
                                    activeTrackColor = BeoskopBlue,
                                    inactiveTrackColor = BeoskopTextSecondary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = "Geser kiri: Kecerahan • Geser kanan: Volume • Tahan: 2x",
                            style = MaterialTheme.typography.labelSmall,
                            color = BeoskopTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Speed Picker Sheet (F7)
    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = BeoskopSurface,
            contentColor = BeoskopTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Kecepatan Putar (Nada Audio Tetap)",
                    style = MaterialTheme.typography.titleMedium,
                    color = BeoskopTextPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        FilterChip(
                            selected = currentSpeed == speed,
                            onClick = {
                                currentSpeed = speed
                                showSpeedSheet = false
                            },
                            label = { Text(Formatters.formatSpeed(speed)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BeoskopBlue,
                                selectedLabelColor = BeoskopTextPrimary,
                                containerColor = BeoskopSurfaceElevated,
                                labelColor = BeoskopTextSecondary
                            )
                        )
                    }
                }
            }
        }
    }

    // Subtitle Control Sheet (F10)
    if (showSubtitleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSubtitleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = BeoskopSurface,
            contentColor = BeoskopTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pengaturan Subtitle",
                        style = MaterialTheme.typography.titleLarge,
                        color = BeoskopTextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (subtitlesEnabled) "Aktif" else "Mati",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (subtitlesEnabled) BeoskopSky else BeoskopTextSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = subtitlesEnabled,
                            onCheckedChange = { subtitlesEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BeoskopTextPrimary,
                                checkedTrackColor = BeoskopBlue
                            )
                        )
                    }
                }

                // Load external .srt / .vtt manually
                Button(
                    onClick = {
                        manualSubtitlePicker.launch(arrayOf("*/*"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BeoskopBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih File Subtitle (.srt / .vtt)")
                }

                // External subtitles list (auto-detected + manually picked)
                if (loadState.autoSubtitles.isNotEmpty()) {
                    Text(
                        text = "Subtitle Eksternal",
                        style = MaterialTheme.typography.titleSmall,
                        color = BeoskopSky
                    )
                    loadState.autoSubtitles.forEach { sub ->
                        val isSelected = loadState.activeExternalSubtitle?.sourceUri == sub.uri
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) BeoskopBlue.copy(alpha = 0.22f) else BeoskopSurfaceElevated)
                                .clickable {
                                    subtitlesEnabled = true
                                    viewModel.selectExternalSubtitle(sub)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sub.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BeoskopTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = BeoskopSky)
                            }
                        }
                    }
                }

                // Embedded / active tracks in ExoPlayer
                if (textTracks.isNotEmpty()) {
                    Text(
                        text = "Trek Subtitle Tersedia (Tertanam & Aktif)",
                        style = MaterialTheme.typography.titleSmall,
                        color = BeoskopSky
                    )
                    textTracks.forEach { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (track.isSelected && subtitlesEnabled) BeoskopBlue.copy(alpha = 0.22f) else BeoskopSurfaceElevated)
                                .clickable {
                                    subtitlesEnabled = true
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(
                                            TrackSelectionOverride(
                                                track.group.mediaTrackGroup,
                                                listOf(track.trackIndex)
                                            )
                                        )
                                        .build()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = track.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BeoskopTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (track.isSelected && subtitlesEnabled) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = BeoskopSky)
                            }
                        }
                    }
                }

                // Subtitle delay / sync adjustment (for external SRT/VTT)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sinkronisasi / Delay Subtitle Eksternal",
                            style = MaterialTheme.typography.titleSmall,
                            color = BeoskopTextPrimary
                        )
                        Text(
                            text = Formatters.formatSubtitleDelay(loadState.subtitleDelayMs),
                            style = MaterialTheme.typography.labelLarge,
                            color = BeoskopSky
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.adjustSubtitleDelay(-500L) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("-0.5d", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { viewModel.adjustSubtitleDelay(-100L) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("-0.1d", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { viewModel.resetSubtitleDelay() },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("0", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { viewModel.adjustSubtitleDelay(100L) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("+0.1d", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { viewModel.adjustSubtitleDelay(500L) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("+0.5d", fontSize = 12.sp) }
                    }
                }

                // Live subtitle size slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ukuran Teks Subtitle", style = MaterialTheme.typography.titleSmall)
                        Text("${settings.subtitleTextSizeSp.toInt()} sp", color = BeoskopSky)
                    }
                    Slider(
                        value = settings.subtitleTextSizeSp,
                        onValueChange = { viewModel.setSubtitleTextSize(it) },
                        valueRange = 14f..32f,
                        colors = SliderDefaults.colors(
                            thumbColor = BeoskopSky,
                            activeTrackColor = BeoskopBlue
                        )
                    )
                }

                // Live subtitle style chips
                Column {
                    Text("Gaya Subtitle", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SubtitleStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.subtitleStyle == style,
                                onClick = { viewModel.setSubtitleStyle(style) },
                                label = { Text(style.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BeoskopBlue,
                                    selectedLabelColor = BeoskopTextPrimary,
                                    containerColor = BeoskopSurfaceElevated,
                                    labelColor = BeoskopTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
