package com.lumo.video.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.net.Uri
import android.provider.OpenableColumns
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.foundation.horizontalScroll
import com.lumo.video.data.AutoSubStatus
import com.lumo.video.data.AutoSubtitles
import com.lumo.video.data.SubLang
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.MusicNote
import com.lumo.video.data.AudioExport
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.lumo.video.MainActivity
import com.lumo.video.VideoThumb
import com.lumo.video.data.AppSettings
import com.lumo.video.data.BookmarkStore
import com.lumo.video.data.OpenSubtitles
import com.lumo.video.data.PlaylistStore
import com.lumo.video.data.SubtitleResult
import com.lumo.video.data.formatSize
import com.lumo.video.data.formatTime
import com.lumo.video.playback.Playback
import com.lumo.video.playback.PlayerState
import com.lumo.video.playback.Repeat
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.libvlc.MediaPlayer.ScaleType
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout

// A copy of VLC for Android's video player (3.7): same controls, menus, gestures and dialogs,
// drawn in Lumo's colours. Video, subtitles and audio come from libVLC itself.

private val scaleNames = linkedMapOf(
    ScaleType.SURFACE_BEST_FIT to "Best fit",
    ScaleType.SURFACE_FIT_SCREEN to "Fit screen",
    ScaleType.SURFACE_FILL to "Fill",
    ScaleType.SURFACE_16_9 to "16:9",
    ScaleType.SURFACE_4_3 to "4:3",
    ScaleType.SURFACE_16_10 to "16:10",
    ScaleType.SURFACE_2_1 to "2:1",
    ScaleType.SURFACE_221_1 to "2.21:1",
    ScaleType.SURFACE_235_1 to "2.35:1",
    ScaleType.SURFACE_239_1 to "2.39:1",
    ScaleType.SURFACE_5_4 to "5:4",
    ScaleType.SURFACE_ORIGINAL to "Center",
)

private enum class Level { Brightness, Volume }

/** Everything that opens over the video, one at a time, like VLC's overlays. */
private enum class Panel { AutoSub, Cast, Tracks, More, Aspect, Speed, Sleep, Jump, Equalizer, Bookmarks, Queue, AudioDelay, SpuDelay, Download, SavePlaylist, Controls, Info, Tips }

private const val SWIPE_SEEK_RANGE_MS = 90_000L

@Composable
fun PlayerScreen(onBack: () -> Unit, onBrowse: () -> Unit, onEqualizer: () -> Unit) {
    val s by Playback.state.collectAsState()
    val item = s.current
    if (item == null) {
        EmptyPlayer(onBrowse)
        return
    }
    val context = LocalContext.current
    val activity = LocalActivity.current ?: return
    val view = LocalView.current
    val settings by AppSettings.state.collectAsState()
    val sleepAt by Playback.sleepAt.collectAsState()
    val marks by BookmarkStore.marks.collectAsState()
    val inPip by Playback.inPip.collectAsState()
    val castingTo by Playback.castingTo.collectAsState()
    val autoStatus by AutoSubtitles.status.collectAsState()
    val autoCues by AutoSubtitles.cues.collectAsState()
    LaunchedEffect(s.positionMs) { AutoSubtitles.playheadMs = s.positionMs }
    // AI subtitles carry over to the next video with the same languages.
    LaunchedEffect(item.uri) { AutoSubtitles.follow(item.uri) }
    val castDevices by Playback.castDevices.collectAsState()
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val bookmarks = marks[item.id].orEmpty()
    val seekStepMs = settings.seekStepSec * 1000L

    var controls by remember { mutableStateOf(true) }
    var touchedAt by remember { mutableLongStateOf(0L) }
    var locked by remember { mutableStateOf(false) }
    // Kids lock: every touch and the back button are ignored until the lock is held for 2 seconds.
    var kidsLock by remember { mutableStateOf(false) }
    var kidsHint by remember { mutableStateOf(false) }
    var orientationLocked by rememberSaveable { mutableStateOf(false) }
    var scale by rememberSaveable { mutableStateOf(ScaleType.SURFACE_BEST_FIT) }
    var panel by remember { mutableStateOf<Panel?>(null) }
    var flash by remember { mutableStateOf<String?>(null) }
    var showRemaining by rememberSaveable { mutableStateOf(true) }
    var brightness by remember { mutableFloatStateOf(initialBrightness(activity)) }
    // Only a swipe overrides the screen brightness; until then the phone's own setting applies.
    var brightnessChanged by remember { mutableStateOf(false) }
    // 0..1 is the phone's media volume; 1..2 is VLC's boost on top of it (up to 200%, like VLC).
    var volume by remember {
        val system = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
        mutableFloatStateOf(if (system >= 1f) 1f + (Playback.boostPercent - 100) / 100f else system)
    }
    var level by remember { mutableStateOf<Level?>(null) }
    var seekTarget by remember { mutableStateOf<Long?>(null) }
    // Double-tap seeks add up while tapping quickly, like VLC: +10s, +20s, +30s…
    var tapSeekTotal by remember { mutableLongStateOf(0L) }
    var tapSeekAt by remember { mutableLongStateOf(0L) }

    fun poke() {
        controls = true
        touchedAt = System.currentTimeMillis()
        Playback.touchSleep()
    }

    fun open(p: Panel) {
        panel = p
        controls = false
        Playback.touchSleep()
    }

    fun changeBrightness(value: Float) {
        brightness = value.coerceIn(0.01f, 1f)
        brightnessChanged = true
        activity.window.attributes = activity.window.attributes.apply { screenBrightness = brightness }
        level = Level.Brightness
        touchedAt = System.currentTimeMillis()
    }

    fun changeVolume(value: Float) {
        volume = value.coerceIn(0f, 2f)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, (volume.coerceAtMost(1f) * maxVolume).roundToInt(), 0)
        Playback.setBoost(100 + ((volume - 1f).coerceAtLeast(0f) * 100).roundToInt())
        level = Level.Volume
        touchedAt = System.currentTimeMillis()
    }

    fun tapSeek(forward: Boolean) {
        val now = System.currentTimeMillis()
        val continuing = now - tapSeekAt < 1_200 && (tapSeekTotal > 0) == forward
        tapSeekTotal = (if (continuing) tapSeekTotal else 0L) + if (forward) seekStepMs else -seekStepMs
        tapSeekAt = now
        Playback.seekBy(if (forward) seekStepMs else -seekStepMs)
        flash = (if (tapSeekTotal > 0) "+" else "−") + "${abs(tapSeekTotal) / 1000}s"
        Playback.touchSleep()
    }

    fun setScale(type: ScaleType) {
        scale = type
        Playback.setScale(type)
        flash = scaleNames[type]
    }

    fun toggleOrientationLock() {
        orientationLocked = !orientationLocked
        activity.requestedOrientation = if (orientationLocked) ActivityInfo.SCREEN_ORIENTATION_LOCKED else ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        flash = if (orientationLocked) "Orientation locked" else "Orientation unlocked"
        poke()
    }

    fun leave() {
        Playback.pause()
        onBack()
    }

    BackHandler(onBack = ::leave)
    BackHandler(enabled = kidsLock) { kidsHint = true }
    LaunchedEffect(s.resumedFrom) {
        if (s.resumedFrom != null) {
            delay(7_000)
            Playback.dismissResume()
        }
    }
    LaunchedEffect(kidsHint) {
        if (kidsHint) {
            delay(2_500)
            kidsHint = false
        }
    }
    BackHandler(enabled = panel != null) {
        panel = if (panel in listOf(Panel.Speed, Panel.Jump, Panel.Bookmarks, Panel.Controls, Panel.Equalizer)) Panel.More else null
    }

    LaunchedEffect(controls, touchedAt, s.playing, panel) {
        if (controls && s.playing && panel == null) {
            delay(4_000)
            controls = false
        }
    }
    LaunchedEffect(level, touchedAt) {
        if (level != null) {
            delay(900)
            level = null
        }
    }
    LaunchedEffect(flash, tapSeekAt) {
        if (flash != null) {
            delay(900)
            flash = null
        }
    }
    LaunchedEffect(scale) { Playback.setScale(scale) }
    // System bars hide while watching and come back with the controls, as in VLC.
    LaunchedEffect(controls) {
        val bars = WindowCompat.getInsetsController(activity.window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (controls) bars.show(WindowInsetsCompat.Type.systemBars()) else bars.hide(WindowInsetsCompat.Type.systemBars())
    }
    LaunchedEffect(settings.displayUnderNotch) {
        activity.window.attributes = activity.window.attributes.apply {
            layoutInDisplayCutoutMode = if (settings.displayUnderNotch) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
        }
    }
    DisposableEffect(Unit) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        onDispose {
            WindowCompat.getInsetsController(activity.window, view).show(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity.window.attributes = activity.window.attributes.apply {
                screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            }
        }
    }
    // Leaving the app (Home, recents, pop-up window) gives the phone its own brightness back; it
    // returns when the player is in front again. A pop-up window's override would dim the whole screen.
    fun applyBrightness(on: Boolean) {
        activity.window.attributes = activity.window.attributes.apply {
            screenBrightness = if (on && brightnessChanged) brightness else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { applyBrightness(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!Playback.inPip.value) applyBrightness(true) }
    LaunchedEffect(inPip) { applyBrightness(!inPip) }
    DisposableEffect(s.playing) {
        view.keepScreenOn = s.playing
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(s.playing, s.videoWidth, s.videoHeight) {
        (activity as? MainActivity)?.setPip(s.playing, s.playing, s.videoWidth, s.videoHeight)
        onDispose { (activity as? MainActivity)?.setPip(false, false, 0, 0) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(locked, seekStepMs) {
                detectTapGestures(
                    onTap = {
                        when {
                            panel != null -> panel = null
                            controls -> controls = false
                            else -> poke()
                        }
                    },
                    onDoubleTap = { o ->
                        if (locked) return@detectTapGestures
                        val third = size.width / 3
                        when {
                            o.x < third -> tapSeek(false)
                            o.x > third * 2 -> tapSeek(true)
                            else -> { Playback.toggle(); poke() }
                        }
                    },
                )
            }
            .pointerInput(locked, settings.gestures) {
                if (locked || !settings.gestures) return@pointerInput
                var left = false
                detectVerticalDragGestures(onDragStart = { left = it.x < size.width / 2 }) { change, dy ->
                    change.consume()
                    val delta = -dy / (size.height * 0.7f)
                    if (left) changeBrightness(brightness + delta) else changeVolume(volume + delta)
                }
            }
            .pointerInput(locked, settings.gestures) {
                if (locked || !settings.gestures) return@pointerInput
                var start = 0L
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { start = Playback.state.value.positionMs; dx = 0f },
                    onDragEnd = { seekTarget?.let(Playback::seekTo); seekTarget = null },
                    onDragCancel = { seekTarget = null },
                ) { change, amount ->
                    change.consume()
                    dx += amount
                    val duration = Playback.state.value.durationMs
                    seekTarget = (start + (dx / size.width * SWIPE_SEEK_RANGE_MS).toLong()).coerceIn(0, duration.coerceAtLeast(0))
                }
            }
            .pointerInput(locked, settings.gestures) {
                // Pinch out fills the screen, pinch in goes back to best fit (VLC's pinch behaviour).
                if (locked || !settings.gestures) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var zoom = 1f
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) zoom *= event.calculateZoom()
                    } while (event.changes.any { it.pressed })
                    if (zoom > 1.15f && scale != ScaleType.SURFACE_FILL) setScale(ScaleType.SURFACE_FILL)
                    if (zoom < 0.87f && scale != ScaleType.SURFACE_BEST_FIT) setScale(ScaleType.SURFACE_BEST_FIT)
                }
            },
    ) {
        AndroidView(
            factory = { ctx -> VLCVideoLayout(ctx).also { layout -> layout.post { Playback.attach(layout) } } },
            onRelease = { Playback.detach(it) },
            modifier = Modifier.fillMaxSize().then(if (settings.displayUnderNotch) Modifier else Modifier.windowInsetsPadding(WindowInsets.displayCutout)),
        )
        // Same video surface in and out of picture-in-picture; only the overlays drop.
        if (inPip) return@Box

        if (autoStatus != AutoSubStatus.Off) {
            val cue = remember(autoCues, s.positionMs / 200) { AutoSubtitles.cueAt(s.positionMs) }
            val label = when (val st = autoStatus) {
                is AutoSubStatus.Downloading -> "Getting ${st.what}… ${(st.progress * 100).toInt()}%"
                is AutoSubStatus.Failed -> st.message
                else -> null
            }
            (cue?.text ?: label)?.let { text ->
                Text(
                    text,
                    color = if (cue == null) Muted else Color.White,
                    fontSize = if (cue == null) 13.sp else listOf(15, 19, 24)[settings.subtitleSize.coerceIn(0, 2)].sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(start = 24.dp, end = 24.dp, bottom = if (controls) 150.dp else 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }

        castingTo?.let { tv ->
            Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.CastConnected, null, tint = Gold, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(12.dp))
                Text("Playing on $tv", color = OnSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Use the controls here as a remote", color = Muted, fontSize = 13.sp)
            }
        }

        if (s.audioOnly) {
            Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(220.dp, 124.dp).clip(RoundedCornerShape(12.dp)).background(Container)) {
                    AsyncImage(VideoThumb(item.uri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(16.dp))
                Text("Playing as audio", color = OnSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { Playback.setAudioOnly(false) }) { Text("Show video", color = Gold) }
            }
        }

        s.error?.let {
            Text(
                it,
                color = OnSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(12.dp)).background(Container).padding(16.dp),
            )
        }

        val seekLabel = seekTarget?.let { target ->
            val delta = target - s.positionMs
            "${if (delta >= 0) "+" else "−"}${formatTime(abs(delta))}  (${formatTime(target)})"
        }
        (seekLabel ?: flash)?.let {
            Text(
                it,
                color = OnSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(Canvas.copy(alpha = 0.7f)).padding(horizontal = 22.dp, vertical = 10.dp),
            )
        }

        level?.let { which ->
            val (icon, value, label) = if (which == Level.Brightness) Triple(Icons.Filled.LightMode, brightness, "Brightness") else Triple(Icons.AutoMirrored.Filled.VolumeUp, volume, "Volume")
            LevelIndicator(icon, value, label, max = if (which == Level.Volume) 2f else 1f, modifier = Modifier.align(Alignment.CenterStart).safeDrawingPadding().padding(horizontal = 24.dp))
        }

        if (locked) {
            AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomStart).safeDrawingPadding().padding(16.dp)) {
                IconButton(onClick = { locked = false; poke() }, modifier = Modifier.size(56.dp).clip(CircleShape).background(Canvas.copy(alpha = 0.7f))) {
                    Icon(Icons.Filled.Lock, "Unlock", tint = Gold)
                }
            }
        }

        // "Resumed at 23:14 · Start over", for a few seconds after reopening a video.
        val resumed = s.resumedFrom
        AnimatedVisibility(
            resumed != null && !kidsLock,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 60.dp),
        ) {
            Row(
                Modifier.clip(CircleShape).background(Canvas.copy(alpha = 0.85f)).border(1.dp, Border, CircleShape).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Resumed at ${formatTime(resumed ?: 0)}", color = OnSurface, fontSize = 14.sp)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Start over",
                    color = OnGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.clip(CircleShape).background(Gold).softClick { Playback.seekTo(0); Playback.dismissResume(); poke() }.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        // A-B repeat status, shown while a point is set.
        val abA = s.abA
        if (abA != null && controls && !locked) {
            Row(
                Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 64.dp).clip(CircleShape).background(Canvas.copy(alpha = 0.75f)).padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val b = s.abB
                Text(if (b == null) "A: ${formatTime(abA)} · choose A-B repeat again to set B" else "A-B repeat  ${formatTime(abA)} – ${formatTime(b)}", color = OnSurface, fontSize = 13.sp)
                IconButton(onClick = { Playback.clearAb() }) { Icon(Icons.Filled.Close, "Clear A-B repeat", tint = OnSurface) }
            }
        }

        AnimatedVisibility(controls && !locked, enter = fadeIn(), exit = fadeOut()) {
            Controls(
                s = s,
                landscape = landscape,
                bookmarks = bookmarks,
                showRemaining = showRemaining,
                orientationLocked = orientationLocked,
                showSeekButtons = settings.showSeekButtons,
                showPrevNext = settings.showPrevNext,
                seekStepSec = settings.seekStepSec,
                onToggleRemaining = { showRemaining = !showRemaining; poke() },
                onScrub = ::poke,
                onTracks = { open(Panel.Tracks) },
                onOrientation = ::toggleOrientationLock,
                onAspect = {
                    val main = ScaleType.getMainScaleTypes().toList()
                    setScale(main[(main.indexOf(scale) + 1) % main.size])
                    poke()
                },
                onAspectLong = { open(Panel.Aspect) },
                onMore = { open(Panel.More) },
                onQueue = { open(Panel.Queue) },
                onPoke = ::poke,
                onSeekStep = { tapSeek(it) },
                // Dragging the bar shows the big "+1:20 (12:45)" readout in the middle too, like VLC.
                onSeekPreview = { seekTarget = it },
                casting = castingTo != null,
                onCast = { open(Panel.Cast) },
            )
        }

        // ---- Panels ----------------------------------------------------------------------

        SidePanel(panel == Panel.More) {
            val repeatIcon = if (s.repeat == Repeat.One) Icons.Filled.RepeatOne else Icons.Filled.Repeat
            MenuRow(Icons.Filled.Lock, "Lock") { locked = true; panel = null; poke() }
            MenuRow(Icons.Filled.ChildCare, "Kids lock", "Blocks every touch · hold to unlock") { kidsLock = true; kidsHint = true; panel = null; controls = false }
            MenuRow(Icons.Filled.Bedtime, "Sleep timer", sleepAt?.let { "${((it - System.currentTimeMillis()) / 60_000 + 1).coerceAtLeast(1)} min left" }, active = sleepAt != null) { panel = Panel.Sleep }
            MenuRow(Icons.Filled.Speed, "Playback speed", "%.2fx".format(Locale.US, s.rate), active = s.rate != 1f) { panel = Panel.Speed }
            MenuRow(Icons.Filled.Timer, "Jump to Time") { panel = Panel.Jump }
            MenuRow(Icons.Filled.Tune, "Equalizer", active = settings.eqEnabled) { panel = Panel.Equalizer }
            MenuRow(Icons.Filled.NightsStay, "Night mode", if (settings.nightMode) "On · quieter booms, clearer voices" else "Off", active = settings.nightMode) {
                AppSettings.update { it.copy(nightMode = !it.nightMode) }
                flash = if (settings.nightMode) "Night mode off" else "Night mode on"
            }
            MenuRow(Icons.Filled.Headphones, if (s.audioOnly) "Play as video" else "Play as audio", active = s.audioOnly) { Playback.setAudioOnly(!s.audioOnly); panel = null }
            MenuRow(Icons.Filled.MusicNote, "Save as audio", "To Music/Lumo") { panel = null; AudioExport.start(context, item.uri, item.title) }
            MenuRow(Icons.Filled.PictureInPictureAlt, "Pop-Up player") { panel = null; (activity as? MainActivity)?.enterPip() }
            MenuRow(repeatIcon, "Repeat mode", s.repeat.label, active = s.repeat != Repeat.Off) { flash = Playback.cycleRepeat().label }
            MenuRow(Icons.Filled.Info, "Video information") { panel = Panel.Info }
            MenuRow(Icons.Filled.BookmarkBorder, "Bookmarks", if (bookmarks.isEmpty()) null else "${bookmarks.size}") { panel = Panel.Bookmarks }
            MenuRow(Icons.Filled.SwapHoriz, "A-B repeat", active = s.abA != null) { flash = Playback.cycleAb(); panel = null; poke() }
            MenuRow(Icons.AutoMirrored.Filled.PlaylistAdd, "Save Playlist") { panel = Panel.SavePlaylist }
            MenuRow(Icons.Filled.SettingsSuggest, "Control settings") { panel = Panel.Controls }
            MenuRow(Icons.Outlined.Lightbulb, "Video player tips") { panel = Panel.Tips }
        }

        SidePanel(panel == Panel.Cast) {
            DisposableEffect(Unit) {
                Playback.startCastDiscovery()
                onDispose { Playback.stopCastDiscovery() }
            }
            PanelHeader("Cast to TV") { panel = null }
            castingTo?.let { tv ->
                MenuRow(Icons.Filled.CastConnected, "Playing on $tv", "Tap to play on this phone again", active = true) { Playback.castTo(null); panel = null }
            }
            if (castDevices.isEmpty()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Gold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Text("Looking for TVs on your Wi-Fi…", color = Muted, modifier = Modifier.padding(start = 14.dp))
                }
                Text(
                    "Your TV or Chromecast must be on the same Wi-Fi as this phone.",
                    color = Muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            castDevices.forEach { device ->
                MenuRow(Icons.Filled.Tv, device.displayName, device.type, active = device.displayName == castingTo) {
                    Playback.castTo(device)
                    panel = null
                    flash = "Casting to ${device.displayName}"
                }
            }
        }

        SidePanel(panel == Panel.Aspect) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { panel = null }) { Icon(Icons.Filled.Close, "Close", tint = OnSurface) }
            }
            SectionLabel("Notch")
            CheckRow("Display video under notch", settings.displayUnderNotch) { on -> AppSettings.update { it.copy(displayUnderNotch = on) } }
            SectionLabel("Aspect ratio")
            scaleNames.forEach { (type, name) -> OptionRow(name, scale == type) { setScale(type) } }
        }

        SidePanel(panel == Panel.Speed) {
            PanelHeader("Playback speed") { panel = Panel.More }
            SpeedControls(s.rate)
        }

        SidePanel(panel == Panel.Bookmarks) {
            PanelHeader("Bookmarks") { panel = Panel.More }
            Row(
                Modifier.fillMaxWidth().clickable { BookmarkStore.add(item.id, s.positionMs); flash = "Bookmark added" }.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Add, null, tint = Gold)
                Text("Add bookmark at ${formatTime(s.positionMs)}", color = Gold, modifier = Modifier.padding(start = 16.dp))
            }
            if (bookmarks.isEmpty()) Text("No bookmarks yet", color = Muted, modifier = Modifier.padding(20.dp))
            bookmarks.forEachIndexed { i, ms ->
                Row(Modifier.fillMaxWidth().clickable { Playback.seekTo(ms); panel = null; poke() }.padding(start = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Bookmark, null, tint = OnSurface, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text("Bookmark ${i + 1}", color = OnSurface)
                        Text(formatTime(ms), color = Muted, fontSize = 12.sp)
                    }
                    IconButton(onClick = { BookmarkStore.remove(item.id, ms) }) { Icon(Icons.Filled.Delete, "Delete bookmark", tint = Muted) }
                }
            }
        }

        SidePanel(panel == Panel.Controls) {
            PanelHeader("Control settings") { panel = Panel.More }
            CheckRow("Show seek buttons", settings.showSeekButtons) { on -> AppSettings.update { it.copy(showSeekButtons = on) } }
            CheckRow("Show previous and next buttons", settings.showPrevNext) { on -> AppSettings.update { it.copy(showPrevNext = on) } }
            CheckRow("Gestures (swipe, double tap, pinch)", settings.gestures) { on -> AppSettings.update { it.copy(gestures = on) } }
            SectionLabel("Seek step")
            listOf(5, 10, 15, 20, 30, 60).forEach { sec -> OptionRow("$sec seconds", settings.seekStepSec == sec) { AppSettings.update { it.copy(seekStepSec = sec) } } }
        }

        SidePanel(panel == Panel.Equalizer, wide = true) {
            PanelHeader("Equalizer") { panel = Panel.More }
            Box(Modifier.padding(horizontal = 12.dp)) { EqualizerControls(settings, compact = true) }
        }

        SidePanel(panel == Panel.Queue) {
            PanelHeader("Playlist (${s.items.size})") { panel = null }
            s.items.forEachIndexed { i, q ->
                Row(
                    Modifier.fillMaxWidth().clickable { Playback.playIndex(i); panel = null }.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(88.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(6.dp)).background(Canvas)) {
                        AsyncImage(VideoThumb(q.uri), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Text(
                        q.title,
                        color = if (i == s.index) Gold else OnSurface,
                        fontWeight = if (i == s.index) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                }
            }
        }

        BottomPanel(panel == Panel.Tracks, landscape) {
            TracksPanel(s, landscape, onDelay = { open(it) }, onDownload = { open(Panel.Download) }, onAutoSubs = { open(Panel.AutoSub) }, onClose = { panel = null })
        }

        // Audio / subtitle delay: a small bar at the top, like VLC's delay overlay.
        AnimatedVisibility(panel == Panel.AudioDelay || panel == Panel.SpuDelay, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            val audioDelay = panel == Panel.AudioDelay
            val value = if (audioDelay) s.audioDelayMs else s.spuDelayMs
            fun set(v: Long) = if (audioDelay) Playback.setAudioDelay(v) else Playback.setSpuDelay(v)
            Row(
                Modifier.safeDrawingPadding().padding(top = 16.dp).clip(RoundedCornerShape(12.dp)).background(Canvas.copy(alpha = 0.9f)).pointerInput(Unit) { detectTapGestures { } }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { set(value - 50) }) { Icon(Icons.Filled.Remove, "Less", tint = OnSurface) }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 150.dp)) {
                    Text(if (audioDelay) "Audio delay" else "Subtitle delay", color = Muted, fontSize = 12.sp)
                    Text("${if (value > 0) "+" else ""}$value ms", color = OnSurface, fontSize = 20.sp, style = TimecodeStyle)
                }
                IconButton(onClick = { set(value + 50) }) { Icon(Icons.Filled.Add, "More", tint = OnSurface) }
                IconButton(onClick = { set(0) }) { Icon(Icons.Filled.RestartAlt, "Reset", tint = Muted) }
                IconButton(onClick = { panel = null }) { Icon(Icons.Filled.Check, "Done", tint = Gold) }
            }
        }

        if (panel == Panel.Tips) {
            Column(
                Modifier.fillMaxSize().background(Canvas.copy(alpha = 0.92f)).clickable { panel = null }.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Video player tips", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(20.dp))
                listOf(
                    "Tap" to "Show or hide the controls",
                    "Double tap left / right" to "Skip back / forward ${settings.seekStepSec}s (keep tapping to add up)",
                    "Double tap middle" to "Play / pause",
                    "Swipe up or down, left side" to "Brightness",
                    "Swipe up or down, right side" to "Volume",
                    "Swipe left or right" to "Seek",
                    "Pinch" to "Fill the screen / back to best fit",
                    "Long press the aspect button" to "All aspect ratios",
                    "Tap the remaining time" to "Show the total length",
                ).forEach { (gesture, what) ->
                    Text(gesture, color = OnSurface, fontWeight = FontWeight.SemiBold)
                    Text(what, color = Muted, modifier = Modifier.padding(bottom = 12.dp))
                }
                Text("Tap anywhere to close", color = Gold, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }

    if (kidsLock) KidsLockOverlay(kidsHint, onTouch = { kidsHint = true }) { kidsLock = false; kidsHint = false; poke() }

    when (panel) {
        Panel.Sleep -> SleepDialog(sleepAt != null, onDismiss = { panel = null })
        Panel.Jump -> JumpDialog(s.durationMs, onDismiss = { panel = null })
        Panel.Info -> InfoDialog(s, context) { panel = null }
        Panel.SavePlaylist -> SavePlaylistDialog(s) { name -> panel = null; if (name != null) flash = "Saved to $name" }
        Panel.Download -> DownloadSubtitlesDialog(item.title) { panel = null }
        Panel.AutoSub -> AutoSubDialog(item.uri) { panel = null }
        else -> Unit
    }
}

/** Covers the whole player and swallows every touch; holding the lock for 2 seconds lifts it. */
@Composable
private fun KidsLockOverlay(showHint: Boolean, onTouch: () -> Unit, onUnlock: () -> Unit) {
    var holding by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(if (holding) 1f else 0f, animationSpec = tween(if (holding) 2_000 else 200), label = "unlock") { if (it >= 1f && holding) onUnlock() }
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false).consume()
                onTouch()
                do {
                    val e = awaitPointerEvent()
                    e.changes.forEach { it.consume() }
                } while (e.changes.any { it.pressed })
            }
        },
    ) {
        AnimatedVisibility(showHint || holding, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 40.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(72.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false).consume()
                                holding = true
                                do {
                                    val e = awaitPointerEvent()
                                    e.changes.forEach { it.consume() }
                                } while (e.changes.any { it.pressed })
                                holding = false
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Canvas.copy(alpha = 0.8f))
                        drawArc(Gold, -90f, 360f * progress, false, style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Icon(Icons.Filled.ChildCare, "Hold to unlock", tint = Gold, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text("Kids lock on · hold to unlock", color = OnSurface, fontSize = 14.sp, modifier = Modifier.clip(CircleShape).background(Canvas.copy(alpha = 0.7f)).padding(horizontal = 14.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun Controls(
    s: PlayerState,
    landscape: Boolean,
    bookmarks: List<Long>,
    showRemaining: Boolean,
    orientationLocked: Boolean,
    showSeekButtons: Boolean,
    showPrevNext: Boolean,
    seekStepSec: Int,
    onToggleRemaining: () -> Unit,
    onScrub: () -> Unit,
    onTracks: () -> Unit,
    onOrientation: () -> Unit,
    onAspect: () -> Unit,
    onAspectLong: () -> Unit,
    onMore: () -> Unit,
    onQueue: () -> Unit,
    onPoke: () -> Unit,
    onSeekStep: (forward: Boolean) -> Unit,
    onSeekPreview: (Long?) -> Unit,
    casting: Boolean,
    onCast: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to Canvas.copy(alpha = 0.7f), 0.14f to Color.Transparent, 0.75f to Color.Transparent, 1f to Canvas.copy(alpha = 0.85f)))
            .safeDrawingPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(if (s.items.size > 1) 96.dp else 48.dp))
            Text(
                s.current?.title.orEmpty(),
                color = OnSurface,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (s.items.size > 1) {
                IconButton(onClick = onQueue) { Icon(Icons.AutoMirrored.Filled.QueueMusic, "Playlist", tint = OnSurface) }
            }
            IconButton(onClick = onCast) { Icon(if (casting) Icons.Filled.CastConnected else Icons.Filled.Cast, "Cast to TV", tint = if (casting) Gold else OnSurface) }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(s.positionMs), style = TimecodeStyle, color = OnSurface, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    if (showRemaining) "- ${formatTime(s.durationMs - s.positionMs)}" else formatTime(s.durationMs),
                    style = TimecodeStyle,
                    color = OnSurface,
                    fontSize = 15.sp,
                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onToggleRemaining).padding(4.dp),
                )
            }
            SeekBar(s.positionMs, s.durationMs, bookmarks, s.abA, s.abB, s.current?.uri, onScrub = onScrub, onPreview = onSeekPreview) { Playback.seekTo(it); onPoke() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onTracks) { Icon(Icons.Filled.Subtitles, "Tracks", tint = OnSurface) }
                IconButton(onClick = onOrientation) {
                    Icon(
                        if (orientationLocked) Icons.Filled.ScreenLockRotation else Icons.Filled.ScreenRotation,
                        "Lock or unlock orientation",
                        tint = if (orientationLocked) Gold else OnSurface,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (showPrevNext && s.items.size > 1) {
                    IconButton(onClick = { Playback.previous(); onPoke() }) { Icon(Icons.Filled.SkipPrevious, "Previous", tint = OnSurface, modifier = Modifier.size(30.dp)) }
                }
                if (showSeekButtons) {
                    IconButton(onClick = { onSeekStep(false) }) { Icon(Icons.Filled.Replay10, "Back $seekStepSec seconds", tint = OnSurface, modifier = Modifier.size(28.dp)) }
                }
                Box(
                    Modifier
                        .padding(horizontal = if (landscape) 16.dp else 8.dp)
                        .size(58.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, OnSurface, CircleShape)
                        .clickable { Playback.toggle(); onPoke() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (s.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (s.playing) "Pause" else "Play", tint = OnSurface, modifier = Modifier.size(32.dp))
                }
                if (showSeekButtons) {
                    IconButton(onClick = { onSeekStep(true) }) { Icon(Icons.Filled.Forward10, "Forward $seekStepSec seconds", tint = OnSurface, modifier = Modifier.size(28.dp)) }
                }
                if (showPrevNext && s.items.size > 1) {
                    IconButton(onClick = { Playback.next(); onPoke() }, enabled = s.hasNext) {
                        Icon(Icons.Filled.SkipNext, "Next", tint = if (s.hasNext) OnSurface else Muted, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                AspectButton(onAspect, onAspectLong)
                IconButton(onClick = onMore) { Icon(Icons.Filled.MoreHoriz, "Advanced options", tint = OnSurface) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AspectButton(onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).combinedClickable(onClick = onClick, onLongClick = onLongClick), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.AspectRatio, "Aspect ratio", tint = OnSurface)
    }
}

@Composable
private fun SidePanel(visible: Boolean, wide: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(visible, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut()) {
            Column(
                Modifier
                    .fillMaxHeight()
                    .width(if (wide) 420.dp else 320.dp)
                    .background(Canvas.copy(alpha = 0.94f))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun BottomPanel(visible: Boolean, landscape: Boolean, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            Box(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .heightIn(max = if (landscape) 320.dp else 520.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(Canvas.copy(alpha = 0.94f))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) { content() }
        }
    }
}

@Composable
private fun TracksPanel(s: PlayerState, landscape: Boolean, onDelay: (Panel) -> Unit, onDownload: () -> Unit, onAutoSubs: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var audioOpen by remember { mutableStateOf(false) }
    var spuOpen by remember { mutableStateOf(false) }
    val pickSubtitle = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val file = withContext(Dispatchers.IO) { runCatching { copyToCache(context, uri) }.getOrNull() }
            if (file != null) Playback.addSubtitle(Uri.fromFile(file)) else Toast.makeText(context, "Couldn't read that file", Toast.LENGTH_SHORT).show()
        }
        onClose()
    }

    @Composable
    fun AudioColumn(modifier: Modifier) = Column(modifier) {
        DropdownHeader("Audio", audioOpen) { audioOpen = !audioOpen }
        if (audioOpen) ToolRow(Icons.Filled.Timer, "Audio delay") { onDelay(Panel.AudioDelay) }
        // libVLC lists "Disable" as track id -1.
        s.audioTracks.forEach { t -> OptionRow(if (t.id == -1) "Disable track" else t.name, s.audioTrack == t.id) { Playback.selectAudio(t.id) } }
        if (s.audioTracks.isEmpty()) Text("No track", color = Muted, modifier = Modifier.padding(12.dp))
    }

    @Composable
    fun SubtitleColumn(modifier: Modifier) = Column(modifier) {
        DropdownHeader("Subtitles", spuOpen) { spuOpen = !spuOpen }
        ToolRow(Icons.Filled.AutoAwesome, "Auto subtitles (AI)", onClick = onAutoSubs)
        if (spuOpen) {
            ToolRow(Icons.Filled.Timer, "Subtitle delay") { onDelay(Panel.SpuDelay) }
            ToolRow(Icons.Filled.UploadFile, "Select subtitle file") { pickSubtitle.launch(arrayOf("*/*")) }
            ToolRow(Icons.Filled.Download, "Download subtitles", onClick = onDownload)
        }
        s.spuTracks.forEach { t -> OptionRow(if (t.id == -1) "Disable track" else t.name, s.spuTrack == t.id) { Playback.selectSpu(t.id) } }
        if (s.spuTracks.isEmpty()) Text("No track", color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(12.dp))
    }

    if (landscape) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            AudioColumn(Modifier.weight(1f))
            SubtitleColumn(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AudioColumn(Modifier.fillMaxWidth())
            SubtitleColumn(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DropdownHeader(title: String, open: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = OnSurface, fontSize = 20.sp, modifier = Modifier.weight(1f))
        Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, if (open) "Hide options" else "Show options", tint = OnSurface)
    }
}

@Composable
private fun ToolRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = OnSurface, modifier = Modifier.size(24.dp))
        Text(label, color = OnSurface, fontSize = 16.sp, modifier = Modifier.padding(start = 20.dp))
    }
}

@Composable
private fun SpeedControls(rate: Float) {
    fun step(r: Float) = Playback.setRate(((r * 100).roundToInt() / 100f).coerceIn(0.25f, 4f))
    Column(Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("%.2fx".format(Locale.US, rate), color = OnSurface, fontSize = 34.sp, style = TimecodeStyle)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { step(rate - 0.05f) }, enabled = rate > 0.25f) { Icon(Icons.Filled.Remove, "Slower", tint = OnSurface) }
            Slider(
                value = rate,
                onValueChange = { Playback.setRate((it * 20).roundToInt() / 20f) },
                valueRange = 0.25f..4f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold, inactiveTrackColor = ContainerHigh),
            )
            IconButton(onClick = { step(rate + 0.05f) }, enabled = rate < 4f) { Icon(Icons.Filled.Add, "Faster", tint = OnSurface) }
        }
        TextButton(onClick = { Playback.setRate(1f) }) { Text("Reset to 1.00x", color = Gold) }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.5f, 1f, 1.5f, 2f).forEach { r ->
                Text(
                    "${r}x",
                    color = if (r == rate) OnGold else OnSurface,
                    modifier = Modifier.clip(CircleShape).background(if (r == rate) Gold else ContainerHigh).clickable { Playback.setRate(r) }.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** VLC's number pad: digits fill from the right, like a microwave timer. */
@Composable
private fun Keypad(digits: String, maxDigits: Int, extra: List<Pair<String, String>>, onDigits: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = { onDigits(digits.dropLast(1)) }) { Icon(Icons.AutoMirrored.Filled.Backspace, "Delete", tint = OnSurface) }
        }
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(extra[0].first, "0", extra[1].first))
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { key ->
                    Text(
                        key,
                        color = OnSurface,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable {
                            val add = extra.firstOrNull { it.first == key }?.second ?: key
                            onDigits((digits + add).takeLast(maxDigits).trimStart('0'))
                        }.padding(vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepDialog(active: Boolean, onDismiss: () -> Unit) {
    var digits by remember { mutableStateOf("") }
    var waitForEnd by remember { mutableStateOf(false) }
    var resetOnTouch by remember { mutableStateOf(Playback.sleepResetOnInteraction) }
    val padded = digits.padStart(4, '0')
    val hours = padded.dropLast(2).toInt()
    val minutes = padded.takeLast(2).toInt()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        title = { Text("Sleep in") },
        text = {
            Column {
                Text("${hours}h ${"%02d".format(minutes)}m", color = if (digits.isEmpty()) Muted else Gold, fontSize = 30.sp, style = TimecodeStyle, modifier = Modifier.align(Alignment.CenterHorizontally))
                Keypad(digits, 4, listOf(":00" to "00", ":30" to "30")) { digits = it }
                CheckRow("Wait for current media item to finish first", waitForEnd) { waitForEnd = it }
                CheckRow("Reset on any interaction", resetOnTouch) { resetOnTouch = it }
            }
        },
        confirmButton = {
            TextButton(enabled = hours * 60 + minutes > 0, onClick = {
                Playback.setSleepTimer((hours * 60L + minutes) * 60_000L, waitForEnd, resetOnTouch)
                onDismiss()
            }) { Text("OK", color = Gold) }
        },
        dismissButton = {
            if (active) TextButton(onClick = { Playback.cancelSleep(); onDismiss() }) { Text("Remove current", color = Gold) }
        },
    )
}

@Composable
private fun JumpDialog(durationMs: Long, onDismiss: () -> Unit) {
    var digits by remember { mutableStateOf("") }
    val padded = digits.padStart(6, '0')
    val h = padded.substring(0, 2).toInt()
    val m = padded.substring(2, 4).toInt()
    val sec = padded.substring(4, 6).toInt()
    val target = ((h * 3600L) + m * 60L + sec) * 1000L
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        title = { Text("Jump to Time") },
        text = {
            Column {
                Text("%d:%02d:%02d".format(h, m, sec), color = if (target <= durationMs) Gold else ErrorColor, fontSize = 30.sp, style = TimecodeStyle, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("of ${formatTime(durationMs)}", color = Muted, modifier = Modifier.align(Alignment.CenterHorizontally))
                Keypad(digits, 6, listOf("00" to "00", "30" to "30")) { digits = it }
            }
        },
        confirmButton = {
            TextButton(enabled = digits.isNotEmpty() && target <= durationMs, onClick = { Playback.seekTo(target); onDismiss() }) { Text("OK", color = Gold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) } },
    )
}

private val ErrorColor = Color(0xFFFFB4AB)

/** Pick the spoken language and the language to show, then start / stop AI subtitles. */
@Composable
private fun AutoSubDialog(uri: Uri, onDismiss: () -> Unit) {
    val settings by AppSettings.state.collectAsState()
    val status by AutoSubtitles.status.collectAsState()
    val spoken = SubLang.entries.firstOrNull { it.code == settings.autoSubSpoken } ?: SubLang.English
    val show = SubLang.entries.firstOrNull { it.code == settings.autoSubShow } ?: spoken
    val running = status != AutoSubStatus.Off
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        shape = RoundedCornerShape(28.dp),
        icon = { Icon(Icons.Filled.AutoAwesome, null, tint = Gold) },
        title = { Text("Auto subtitles") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Lumo listens to the video and writes subtitles on your phone, no internet needed after the first download.", color = Muted, fontSize = 13.sp)
                Text("Spoken in the video", color = OnSurface, fontWeight = FontWeight.SemiBold)
                LangChips(spoken) { l -> AppSettings.update { it.copy(autoSubSpoken = l.code) } }
                Text("Show subtitles in", color = OnSurface, fontWeight = FontWeight.SemiBold)
                LangChips(show) { l -> AppSettings.update { it.copy(autoSubShow = l.code) } }
                // Always laid out, so the dialog does not jump under the finger when the choice changes.
                Text("Translated on your phone with Google ML Kit (one-time ~30 MB download).", color = if (show != spoken) Muted else Color.Transparent, fontSize = 12.sp)
                Text("First use downloads the ${spoken.label.substringAfter("(").removeSuffix(")")} speech model (35–55 MB).", color = Muted, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { AutoSubtitles.start(uri, spoken, show); onDismiss() }) {
                Text(if (running) "Restart" else "Start", color = Gold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (running) TextButton(onClick = { AutoSubtitles.stop(); onDismiss() }) { Text("Turn off", color = DangerColor) }
            else TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) }
        },
    )
}

@Composable
private fun LangChips(selected: SubLang, onPick: (SubLang) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SubLang.entries.forEach { l -> LumoChip(l.label, l == selected, { onPick(l) }, filled = true) }
    }
}

@Composable
private fun SavePlaylistDialog(s: PlayerState, onDone: (String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    val ids = s.items.mapNotNull { it.libraryId }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        containerColor = Container,
        title = { Text("Save Playlist") },
        text = {
            Column {
                Text("${ids.size} videos", color = Muted)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, focusedLabelColor = Gold, cursorColor = Gold),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && ids.isNotEmpty(), onClick = {
                ids.forEach { PlaylistStore.add(name.trim(), it) }
                onDone(name.trim())
            }) { Text("Save", color = Gold) }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel", color = Muted) } },
    )
}

@Composable
private fun DownloadSubtitlesDialog(title: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by AppSettings.state.collectAsState()
    var key by remember { mutableStateOf(settings.openSubtitlesKey) }
    var query by remember { mutableStateOf(title) }
    var language by remember { mutableStateOf(settings.subtitleLanguage) }
    var results by remember { mutableStateOf<List<SubtitleResult>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val fieldColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, focusedLabelColor = Gold, cursorColor = Gold)

    fun search() {
        AppSettings.update { it.copy(openSubtitlesKey = key.trim(), subtitleLanguage = language.trim()) }
        busy = true
        message = null
        scope.launch {
            val found = withContext(Dispatchers.IO) { runCatching { OpenSubtitles(key.trim()).search(query.trim(), language.trim()) } }
            busy = false
            found.onSuccess { results = it; if (it.isEmpty()) message = "No subtitles found" }.onFailure { message = it.message ?: "Search failed" }
        }
    }

    fun download(r: SubtitleResult) {
        busy = true
        scope.launch {
            val file = withContext(Dispatchers.IO) { runCatching { OpenSubtitles(key.trim()).download(r, File(context.cacheDir, "subs")) } }
            busy = false
            file.onSuccess {
                Playback.addSubtitle(Uri.fromFile(it))
                Toast.makeText(context, "Subtitles added", Toast.LENGTH_SHORT).show()
                onDismiss()
            }.onFailure { message = it.message ?: "Download failed" }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        title = { Text("Download subtitles") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (settings.openSubtitlesKey.isBlank()) {
                    Text("Paste your free OpenSubtitles.com API key (opensubtitles.com → Consumers).", color = Muted, fontSize = 13.sp)
                    OutlinedTextField(key, { key = it }, label = { Text("API key") }, singleLine = true, colors = fieldColors)
                }
                OutlinedTextField(query, { query = it }, label = { Text("Name") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(language, { language = it }, label = { Text("Language code (en, fa, tr…)") }, singleLine = true, colors = fieldColors)
                if (busy) CircularProgressIndicator(color = Gold, modifier = Modifier.align(Alignment.CenterHorizontally))
                message?.let { Text(it, color = ErrorColor) }
                results?.let { list ->
                    LazyColumn(Modifier.heightIn(max = 260.dp)) {
                        items(list) { r ->
                            Column(Modifier.fillMaxWidth().clickable(enabled = !busy) { download(r) }.padding(vertical = 8.dp)) {
                                Text(r.name, color = OnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${r.language} · ${r.downloads} downloads", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && key.isNotBlank() && query.isNotBlank(), onClick = ::search) { Text("Search", color = Gold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = Muted) } },
    )
}

@Composable
private fun InfoDialog(s: PlayerState, context: Context, onDismiss: () -> Unit) {
    val item = s.current ?: return
    val tracks = remember(item.id) { Playback.mediaTracks() }
    val size = remember(item.id) {
        runCatching { context.contentResolver.query(item.uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null } }.getOrNull()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        title = { Text("Video information") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                InfoRow("Title", item.title)
                if (item.folder.isNotBlank()) InfoRow("Folder", item.folder)
                InfoRow("Length", formatTime(s.durationMs))
                size?.let { InfoRow("File size", formatSize(it)) }
                tracks.forEach { t ->
                    Spacer(Modifier.height(8.dp))
                    when (t) {
                        is IMedia.VideoTrack -> {
                            Text("Video", color = Gold, fontWeight = FontWeight.Bold)
                            InfoRow("Codec", t.codec ?: "?")
                            InfoRow("Resolution", "${t.width} × ${t.height}")
                            if (t.frameRateDen > 0) InfoRow("Frame rate", "%.2f fps".format(Locale.US, t.frameRateNum.toFloat() / t.frameRateDen))
                            if (t.bitrate > 0) InfoRow("Bitrate", "${t.bitrate / 1000} kb/s")
                        }
                        is IMedia.AudioTrack -> {
                            Text("Audio", color = Gold, fontWeight = FontWeight.Bold)
                            InfoRow("Codec", t.codec ?: "?")
                            InfoRow("Channels", "${t.channels}")
                            InfoRow("Sample rate", "${t.rate} Hz")
                            t.language?.takeIf { it.isNotBlank() }?.let { InfoRow("Language", it) }
                        }
                        else -> {
                            Text("Subtitles", color = Gold, fontWeight = FontWeight.Bold)
                            InfoRow("Codec", t.codec ?: "?")
                            t.language?.takeIf { it.isNotBlank() }?.let { InfoRow("Language", it) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Gold) } },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row {
        Text(label, color = Muted, modifier = Modifier.width(100.dp))
        Text(value, color = OnSurface)
    }
}

@Composable
private fun PanelHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = 16.dp, bottom = 4.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = OnSurface) }
        Text(title, color = OnSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp))
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, value: String? = null, active: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (active) Gold else OnSurface, modifier = Modifier.size(26.dp))
        Column(Modifier.padding(start = 20.dp)) {
            Text(label, color = OnSurface, fontSize = 17.sp)
            if (value != null) Text(value, color = if (active) Gold else Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(36.dp)) { if (selected) Icon(Icons.Filled.Check, null, tint = Gold) }
        Text(label, color = if (selected) OnSurface else OnSurface.copy(alpha = 0.75f), fontSize = 16.sp)
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onChange, colors = CheckboxDefaults.colors(checkedColor = Gold, checkmarkColor = OnGold, uncheckedColor = Muted))
        Text(label, color = OnSurface, fontSize = 15.sp)
    }
}

/** Brightness / volume, VLC style: a thin bar near the edge with the percentage. */
@Composable
private fun LevelIndicator(icon: ImageVector, value: Float, label: String, max: Float = 1f, modifier: Modifier) {
    val trackHeight = 200.dp
    val boosted = value > 1f
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${(value * 100).roundToInt()}%", color = if (boosted) ErrorColor else OnSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(5.dp).height(trackHeight).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.fillMaxWidth().height(trackHeight * (value / max).coerceIn(0f, 1f)).clip(CircleShape).background(if (boosted) Brush.verticalGradient(listOf(ErrorColor, Gold)) else Brush.verticalGradient(listOf(Gold, Gold))))
                // The 100% line on a 200% bar: past it, VLC is boosting.
                if (max > 1f) Box(Modifier.align(Alignment.Center).width(13.dp).height(2.dp).background(OnSurface))
            }
            Text(label, color = OnSurface, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
        }
        Spacer(Modifier.height(10.dp))
        Icon(icon, label, tint = OnSurface, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun SeekBar(position: Long, duration: Long, bookmarks: List<Long>, abA: Long?, abB: Long?, uri: Uri?, onScrub: () -> Unit, onPreview: (Long?) -> Unit, onSeek: (Long) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val context = LocalContext.current
    // Seek preview: frames come from Android's own decoder, one at a time, in 2-second steps.
    val retriever = remember(uri) { uri?.let { u -> MediaMetadataRetriever().also { r -> runCatching { r.setDataSource(context, u) } } } }
    DisposableEffect(retriever) { onDispose { runCatching { retriever?.release() } } }
    val frameLock = remember(retriever) { Mutex() }
    var frame by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    val bucket = drag?.let { (it * duration / 2_000).toLong() }
    LaunchedEffect(bucket) {
        if (bucket == null || retriever == null) return@LaunchedEffect
        delay(60) // let quick drags skip frames instead of queueing them
        val bitmap = withContext(Dispatchers.IO) {
            frameLock.withLock { runCatching { retriever.getScaledFrameAtTime(bucket * 2_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 180) }.getOrNull() }
        }
        if (bitmap != null) frame = bitmap.asImageBitmap()
    }
    val fraction = drag ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    LaunchedEffect(drag) { onPreview(drag?.let { (it * duration).toLong() }) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Time bubble riding above the thumb while dragging.
        drag?.let { f ->
            val shot = frame
            val bubbleWidth = if (shot != null) 160.dp else 76.dp
            val x = (14.dp + (maxWidth - 28.dp) * f - bubbleWidth / 2).coerceIn(0.dp, maxWidth - bubbleWidth)
            Column(
                Modifier
                    .offset(x = x)
                    // Zero layout height: the bubble floats above the bar instead of pushing the controls up.
                    .layout { m, c ->
                        val p = m.measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
                        layout(p.width, 0) { p.place(0, -p.height + 4.dp.roundToPx()) }
                    }
                    .width(bubbleWidth).clip(RoundedCornerShape(12.dp)).background(Gold).padding(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (shot != null) {
                    androidx.compose.foundation.Image(
                        shot, null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(9.dp)).background(Canvas),
                    )
                }
                Text(
                    formatTime((f * duration).toLong()),
                    color = OnGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    style = TimecodeStyle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(duration) { detectTapGestures { onSeek((it.x / size.width * duration).toLong()) } }
            .pointerInput(duration) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f); onScrub() },
                    onDragEnd = { drag?.let { onSeek((it * duration).toLong()) }; drag = null },
                    onDragCancel = { drag = null },
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / size.width).coerceIn(0f, 1f)
                    onScrub()
                }
            },
    ) {
        val y = size.height / 2
        val pad = 14.dp.toPx()
        val w = size.width - pad * 2
        val stroke = 3.dp.toPx()
        fun xOf(ms: Long) = pad + w * (ms.toFloat() / duration).coerceIn(0f, 1f)
        drawLine(Color.White.copy(alpha = 0.3f), Offset(pad, y), Offset(pad + w, y), stroke, StrokeCap.Round)
        if (abA != null && duration > 0) drawLine(Gold.copy(alpha = 0.45f), Offset(xOf(abA), y), Offset(abB?.let(::xOf) ?: xOf(abA), y), stroke * 3, StrokeCap.Round)
        drawLine(Gold, Offset(pad, y), Offset(pad + w * fraction, y), stroke, StrokeCap.Round)
        if (duration > 0) bookmarks.forEach { drawCircle(OnSurface, 3.dp.toPx(), Offset(xOf(it), y)) }
        drawCircle(if (drag != null) GoldLight else Gold, (if (drag != null) 10.dp else 8.dp).toPx(), Offset(pad + w * fraction, y))
    }
    }
}

@Composable
private fun EmptyPlayer(onBrowse: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Surface).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.PlayCircle, null, tint = Gold, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(16.dp))
        Text("Nothing playing", color = OnSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Pick a video from your library to start.", color = Muted)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBrowse, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = OnGold)) {
            Text("Browse videos", fontWeight = FontWeight.Bold)
        }
    }
}

private fun initialBrightness(activity: Activity): Float {
    val window = activity.window.attributes.screenBrightness
    if (window >= 0) return window
    // MIUI and others use ranges above 255; clamp so the bar still starts somewhere sensible.
    val system = android.provider.Settings.System.getInt(activity.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128)
    return (system / 255f).coerceIn(0.05f, 1f)
}

/** libVLC reads subtitle files by path, so a picked document is copied into the cache first. */
private fun copyToCache(context: Context, uri: Uri): File {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "subtitle.srt"
    val dir = File(context.cacheDir, "subs").apply { mkdirs() }
    val out = File(dir, name.replace(Regex("[^A-Za-z0-9._ -]"), "_"))
    context.contentResolver.openInputStream(uri)!!.use { input -> out.outputStream().use { input.copyTo(it) } }
    return out
}
