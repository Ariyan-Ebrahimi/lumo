package com.lumo.video.playback

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.lumo.video.ContinueWidget
import com.lumo.video.data.AppSettings
import com.lumo.video.data.Eq
import com.lumo.video.data.Settings
import com.lumo.video.data.Video
import com.lumo.video.data.WatchStore
import com.lumo.video.data.cleanTitle
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.RendererDiscoverer
import org.videolan.libvlc.RendererItem
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout

data class QueueItem(val id: String, val uri: Uri, val title: String, val folder: String) {
    /** Library videos have numeric MediaStore ids; those get watch progress. */
    val libraryId: Long? get() = id.toLongOrNull()
}

data class Track(val id: Int, val name: String)

enum class Repeat(val label: String) { Off("Repeat off"), One("Repeat this video"), All("Repeat all") }

data class PlayerState(
    val items: List<QueueItem> = emptyList(),
    val index: Int = -1,
    val playing: Boolean = false,
    val ended: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val rate: Float = 1f,
    val repeat: Repeat = Repeat.Off,
    val error: String? = null,
    val audioTracks: List<Track> = emptyList(),
    val audioTrack: Int = -1,
    val spuTracks: List<Track> = emptyList(),
    val spuTrack: Int = -1,
    val audioDelayMs: Long = 0,
    val spuDelayMs: Long = 0,
    val abA: Long? = null,
    val abB: Long? = null,
    val audioOnly: Boolean = false,
    /** Where this video picked up from its last watch, for the "Start over" prompt. */
    val resumedFrom: Long? = null,
) {
    val current: QueueItem? get() = items.getOrNull(index)
    val hasNext: Boolean get() = index < items.size - 1
    val hasPrevious: Boolean get() = index > 0
}

/**
 * The one app-wide player, built on libVLC (VLC's own engine) so the player can offer VLC's
 * features. The UI attaches a [VLCVideoLayout]; [PlaybackService] exposes it as a media session
 * (notification, headset buttons) while the app is in the background.
 */
object Playback {

    private lateinit var app: Context
    private var libVlc: LibVLC? = null
    private var libVlcSubtitleSize = -1
    private lateinit var mp: MediaPlayer
    private var fd: ParcelFileDescriptor? = null
    private var layout: VLCVideoLayout? = null
    private var controller: ListenableFuture<MediaController>? = null
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var audio: AudioManager
    private var sessionId = 0
    private lateinit var sound: SoundEngine
    private var lastSave = 0L
    private var lastTick = 0L
    private var pendingSeek = 0L

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state

    /** Notified on every state change, for the media session wrapper. */
    var onChange: (() -> Unit)? = null

    /** True while the activity is shrunk to a picture-in-picture window. */
    val inPip = MutableStateFlow(false)

    /** Increments when a video is opened from another app, so the UI can switch to the player. */
    val openRequests = MutableStateFlow(0)

    fun init(context: Context) {
        app = context.applicationContext
        audio = app.getSystemService(AudioManager::class.java)
        // Our own session id, handed to VLC's audio output so Android effects (bass, surround) can attach.
        sessionId = audio.generateAudioSessionId()
        sound = SoundEngine(sessionId)
        mp = MediaPlayer(vlc())
        mp.setEventListener(::onEvent)
        MainScope().launch {
            AppSettings.state.collect { s ->
                sound.apply(s)
                applyEqualizer(s)
            }
        }
        ContextCompat.registerReceiver(app, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_EXPORTED)
    }

    /** LibVLC is rebuilt when the subtitle size changes, since that is a LibVLC-wide option. */
    private fun vlc(): LibVLC {
        val size = AppSettings.state.value.subtitleSize
        libVlc?.takeIf { libVlcSubtitleSize == size }?.let { return it }
        val options = arrayListOf(
            "--audio-time-stretch",
            "--audiotrack-session-id=$sessionId",
            "--freetype-rel-fontsize=${listOf(20, 16, 12)[size.coerceIn(0, 2)]}",
            "--freetype-bold",
            "--subsdec-encoding=",
        )
        libVlc?.release()
        libVlcSubtitleSize = size
        return LibVLC(app, options).also { libVlc = it }
    }

    // ---- Queue ----------------------------------------------------------------------------

    fun play(videos: List<Video>, index: Int) {
        val items = videos.map { QueueItem(it.id.toString(), it.uri, it.title, it.folder) }
        _state.update { it.copy(items = items, repeat = it.repeat) }
        openAt(index)
    }

    /** "Open with Lumo" from a file manager, gallery or chat app. */
    fun playUri(uri: Uri) {
        val name = runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment ?: "Video"
        // MediaStore links keep their id, so progress is shared with the library.
        val id = if (uri.authority == MediaStore.AUTHORITY) runCatching { ContentUris.parseId(uri) }.getOrNull() else null
        _state.update { it.copy(items = listOf(QueueItem(id?.toString() ?: uri.toString(), uri, cleanTitle(name), ""))) }
        // The player screen is about to show (this is called before the activity's onStart).
        appVisible = true
        openAt(0)
        openRequests.value++
    }

    fun playIndex(index: Int) = openAt(index)

    fun next() {
        if (state.value.hasNext) openAt(state.value.index + 1)
    }

    fun previous() {
        // Like VLC: restart the video unless it's in its first few seconds.
        if (state.value.positionMs > 5_000 || !state.value.hasPrevious) seekTo(0) else openAt(state.value.index - 1)
    }

    private fun openAt(index: Int) {
        saveProgress()
        val item = state.value.items.getOrNull(index) ?: return
        val settings = AppSettings.state.value
        if (libVlcSubtitleSize != settings.subtitleSize) {
            mp.release()
            mp = MediaPlayer(vlc())
            mp.setEventListener(::onEvent)
            applyEqualizer(settings)
            layout?.let { attach(it) }
        }
        val media = runCatching { openMedia(item.uri) }.getOrElse {
            _state.update { s -> s.copy(index = index, error = "Can't open this file") }
            return
        }
        media.setHWDecoderEnabled(settings.hwAccel, false)
        pendingSeek = item.libraryId?.let(WatchStore::resumePosition) ?: 0L
        // Switching videos while one is on screen: the old hardware decoder still owns the surface, so the
        // new one fails to start (black picture, sound only). Stop it and hand the new video a fresh surface.
        mp.stop()
        voutCount = 0
        if (voutRetriedFor != item.id) voutRetriedFor = null
        // A view from a screen that is already gone (e.g. Telegram reopened Lumo as a new screen) is no use.
        if (layout?.isAttachedToWindow == false) {
            mp.detachViews()
            layout = null
        }
        layout?.let {
            mp.detachViews()
            mp.attachViews(it, null, true, false)
        }
        mp.media = media
        media.release()
        _state.update {
            it.copy(
                index = index, ended = false, error = null, positionMs = pendingSeek, durationMs = 0,
                videoWidth = 0, videoHeight = 0, audioTracks = emptyList(), spuTracks = emptyList(),
                audioDelayMs = 0, spuDelayMs = 0, abA = null, abB = null, audioOnly = false, resumedFrom = pendingSeek.takeIf { it > 0 },
            )
        }
        mp.rate = state.value.rate
        // VLC needs its video view before playback starts, or the video output fails and stays black.
        // The player screen attaches right after opening; the timeout covers audio-only/background use.
        if (layout == null && appVisible) {
            waitingForView = true
            handler.postDelayed(viewTimeout, 1_500)
        } else {
            play()
        }
    }

    private var appVisible = true
    private var waitingForView = false
    private val viewTimeout = Runnable {
        if (waitingForView) {
            waitingForView = false
            play()
        }
    }

    /** libVLC can't read content:// links, so those go in as a file descriptor. */
    private fun openMedia(uri: Uri): Media {
        val old = fd
        val media = if (uri.scheme == "content") {
            val pfd = app.contentResolver.openFileDescriptor(uri, "r") ?: error("no file")
            fd = pfd
            Media(vlc(), pfd.fileDescriptor)
        } else {
            fd = null
            Media(vlc(), uri)
        }
        // Closing the previous descriptor only after the new one is open keeps VLC from reading a dead fd.
        handler.postDelayed({ runCatching { old?.close() } }, 2_000)
        return media
    }

    // ---- Transport ------------------------------------------------------------------------

    fun play() {
        if (!requestFocus()) return
        val s = state.value
        if (s.ended) {
            if (s.current == null) return
            openAt(s.index)
            return
        }
        mp.play()
    }

    fun pause() {
        if (mp.isPlaying) mp.pause()
    }

    fun toggle() = if (mp.isPlaying) pause() else play()

    fun seekTo(ms: Long) {
        val d = state.value.durationMs
        val target = if (d > 0) ms.coerceIn(0, d) else ms.coerceAtLeast(0)
        if (state.value.ended) openAt(state.value.index)
        mp.setTime(target, false)
        _state.update { it.copy(positionMs = target, ended = false) }
        onChange?.invoke()
    }

    fun dismissResume() = _state.update { it.copy(resumedFrom = null) }

    fun seekBy(deltaMs: Long) = seekTo(state.value.positionMs + deltaMs)

    /** VLC's own volume, 100..200%: the boost above the phone's maximum. Kept across videos. */
    var boostPercent = 100
        private set

    fun setBoost(percent: Int) {
        boostPercent = percent.coerceIn(100, 200)
        mp.volume = boostPercent
    }

    fun setRate(rate: Float) {
        mp.rate = rate
        _state.update { it.copy(rate = rate) }
    }

    fun cycleRepeat(): Repeat {
        val next = Repeat.entries[(state.value.repeat.ordinal + 1) % Repeat.entries.size]
        _state.update { it.copy(repeat = next) }
        return next
    }

    // ---- Tracks, delays, subtitles --------------------------------------------------------

    fun selectAudio(id: Int) {
        mp.setAudioTrack(id)
        refreshTracks()
    }

    fun selectSpu(id: Int) {
        mp.setSpuTrack(id)
        refreshTracks()
    }

    fun setAudioDelay(ms: Long) {
        mp.setAudioDelay(ms * 1000)
        _state.update { it.copy(audioDelayMs = ms) }
    }

    fun setSpuDelay(ms: Long) {
        mp.setSpuDelay(ms * 1000)
        _state.update { it.copy(spuDelayMs = ms) }
    }

    /** Adds and selects a subtitle file (a local file:// uri). */
    fun addSubtitle(uri: Uri) {
        mp.addSlave(IMedia.Slave.Type.Subtitle, uri, true)
        handler.postDelayed(::refreshTracks, 500)
    }

    /** VLC's "Play as audio": keep playing with the picture switched off. */
    fun setAudioOnly(on: Boolean) {
        setVideoEnabled(!on)
        _state.update { it.copy(audioOnly = on) }
    }

    private fun setVideoEnabled(on: Boolean) {
        mp.setVideoTrackEnabled(on)
        // Re-enabling the picture only redraws after a seek.
        if (on) mp.setTime(mp.time, false)
    }

    /** A-B repeat: first call sets A, second sets B (then it loops), third clears. */
    fun cycleAb(): String {
        val s = state.value
        return when {
            s.abA == null -> { _state.update { it.copy(abA = s.positionMs) }; "A point set" }
            s.abB == null && s.positionMs > s.abA -> { _state.update { it.copy(abB = s.positionMs) }; "A-B repeat on" }
            else -> { clearAb(); "A-B repeat off" }
        }
    }

    fun clearAb() = _state.update { it.copy(abA = null, abB = null) }

    fun mediaTracks(): List<IMedia.Track> {
        val media = mp.media ?: return emptyList()
        val tracks = (0 until media.trackCount).mapNotNull { media.getTrack(it) }
        media.release()
        return tracks
    }

    // ---- Video surface, aspect ------------------------------------------------------------

    fun attach(view: VLCVideoLayout) {
        // A new player screen (e.g. a video opened from Telegram while one is showing) replaces the old view;
        // libVLC throws if views are attached twice.
        if (layout != null) mp.detachViews()
        layout = view
        mp.attachViews(view, null, true, false)
        if (waitingForView) {
            waitingForView = false
            handler.removeCallbacks(viewTimeout)
            play()
        } else if (!state.value.audioOnly) {
            val s = state.value
            // Started on a view that vanished, so there is no picture: restart on this one, same spot.
            if (s.current != null && !s.ended && voutCount == 0 && _castingTo.value == null && mp.videoTracksCount > 0) {
                val at = mp.time.coerceAtLeast(0)
                openAt(s.index)
                pendingSeek = at
            } else {
                setVideoEnabled(true)
            }
        }
    }

    fun detach(view: VLCVideoLayout) {
        if (layout !== view) return
        mp.detachViews()
        layout = null
    }

    fun setScale(type: MediaPlayer.ScaleType) {
        mp.videoScale = type
    }

    // ---- Cast to TV ------------------------------------------------------------------------

    private val _castDevices = MutableStateFlow<List<RendererItem>>(emptyList())
    val castDevices: StateFlow<List<RendererItem>> = _castDevices
    private val _castingTo = MutableStateFlow<String?>(null)
    val castingTo: StateFlow<String?> = _castingTo
    private val discoverers = mutableListOf<RendererDiscoverer>()
    private var multicast: WifiManager.MulticastLock? = null

    /** Looks for Chromecasts / smart TVs on the Wi-Fi while the cast panel is open. */
    fun startCastDiscovery() {
        if (discoverers.isNotEmpty()) return
        multicast = app.getSystemService(WifiManager::class.java)?.createMulticastLock("lumo-cast")?.apply { setReferenceCounted(false); acquire() }
        val lib = vlc()
        RendererDiscoverer.list(lib).forEach { description ->
            val discoverer = RendererDiscoverer(lib, description.name)
            discoverer.setEventListener { e ->
                when (e.type) {
                    RendererDiscoverer.Event.ItemAdded -> _castDevices.update { list -> if (list.any { it.name == e.item.name }) list else list + e.item }
                    RendererDiscoverer.Event.ItemDeleted -> _castDevices.update { list -> list.filterNot { it.name == e.item.name } }
                }
            }
            if (discoverer.start()) discoverers += discoverer else discoverer.release()
        }
    }

    fun stopCastDiscovery() {
        discoverers.forEach { it.stop(); it.release() }
        discoverers.clear()
        runCatching { multicast?.release() }
        multicast = null
    }

    /** Sends the current video to [device] (null = back to the phone), continuing from the same spot. */
    fun castTo(device: RendererItem?) {
        val s = state.value
        val at = mp.time.coerceAtLeast(0)
        mp.setRenderer(device)
        _castingTo.value = device?.displayName
        if (s.current != null) {
            openAt(s.index)
            pendingSeek = at
        }
    }

    // ---- Sleep timer ----------------------------------------------------------------------

    /** When the sleep timer pauses playback (epoch ms), or null when off. */
    val sleepAt = MutableStateFlow<Long?>(null)
    private var sleepDurationMs = 0L
    private var sleepWaitForEnd = false
    var sleepResetOnInteraction = false
        private set
    private var sleepPending = false
    private val sleepRunnable = Runnable {
        if (sleepWaitForEnd) {
            sleepPending = true
        } else {
            pause()
            cancelSleep()
        }
    }

    fun setSleepTimer(durationMs: Long, waitForEnd: Boolean, resetOnInteraction: Boolean) {
        handler.removeCallbacks(sleepRunnable)
        sleepDurationMs = durationMs
        sleepWaitForEnd = waitForEnd
        sleepResetOnInteraction = resetOnInteraction
        sleepPending = false
        handler.postDelayed(sleepRunnable, durationMs)
        sleepAt.value = System.currentTimeMillis() + durationMs
    }

    fun cancelSleep() {
        handler.removeCallbacks(sleepRunnable)
        sleepPending = false
        sleepAt.value = null
    }

    /** "Reset on any interaction": touching the player restarts the countdown. */
    fun touchSleep() {
        if (sleepAt.value != null && sleepResetOnInteraction && !sleepPending) setSleepTimer(sleepDurationMs, sleepWaitForEnd, true)
    }

    // ---- Background / foreground ----------------------------------------------------------

    /**
     * Leaving the app: with background play on and a video playing, bind the session service so the
     * audio keeps going with a notification. Android still allows that for a few seconds after onStop.
     */
    fun onAppHidden(context: Context) {
        appVisible = false
        if (!AppSettings.state.value.backgroundPlay) {
            pause()
            return
        }
        if (mp.isPlaying) {
            if (layout != null) mp.setVideoTrackEnabled(false)
            if (controller == null) {
                controller = MediaController.Builder(context, SessionToken(context, ComponentName(context, PlaybackService::class.java))).buildAsync()
            }
        }
    }

    /** Back in the app: picture back on, and no media notification while watching here. */
    fun onAppShown(context: Context) {
        appVisible = true
        if (layout != null && !state.value.audioOnly) setVideoEnabled(true)
        val c = controller ?: return
        MediaController.releaseFuture(c)
        controller = null
        context.stopService(Intent(context, PlaybackService::class.java))
    }

    // ---- Events ---------------------------------------------------------------------------

    private fun onEvent(e: MediaPlayer.Event) {
        when (e.type) {
            MediaPlayer.Event.Playing -> {
                handler.removeCallbacks(voutWatchdog)
                handler.postDelayed(voutWatchdog, 1_500)
                if (pendingSeek > 0) {
                    mp.setTime(pendingSeek, false)
                    pendingSeek = 0
                }
                _state.update { it.copy(playing = true, ended = false) }
                lastTick = System.currentTimeMillis()
            }
            MediaPlayer.Event.Paused -> {
                _state.update { it.copy(playing = false) }
                saveProgress()
                ContinueWidget.refresh(app)
            }
            MediaPlayer.Event.Stopped -> _state.update { it.copy(playing = false) }
            MediaPlayer.Event.EndReached -> onEnd()
            MediaPlayer.Event.EncounteredError -> _state.update { it.copy(playing = false, error = "Can't play this video") }
            MediaPlayer.Event.LengthChanged -> _state.update { it.copy(durationMs = e.lengthChanged) }
            MediaPlayer.Event.TimeChanged -> onTime(e.timeChanged)
            MediaPlayer.Event.Vout -> {
                voutCount = e.voutCount
                refreshTracks()
            }
            MediaPlayer.Event.ESAdded, MediaPlayer.Event.ESSelected -> refreshTracks()
            // VLC drops every track as a video finishes; keep the last list so the panel stays right.
            MediaPlayer.Event.ESDeleted -> if (mp.isPlaying) refreshTracks()
            else -> return
        }
        onChange?.invoke()
    }

    private fun onTime(ms: Long) {
        val s = state.value
        // A-B repeat loops back to A once playback passes B.
        if (s.abA != null && s.abB != null && ms >= s.abB) {
            mp.setTime(s.abA, false)
            return
        }
        _state.update { it.copy(positionMs = ms) }
        val now = System.currentTimeMillis()
        if (s.playing) {
            WatchStore.addWatchTime((now - lastTick).coerceIn(0, 2_000))
        }
        lastTick = now
        if (now - lastSave > 3_000) saveProgress()
    }

    private fun onEnd() {
        val s = state.value
        s.current?.libraryId?.let { if (s.durationMs > 0) WatchStore.update(it, s.durationMs, s.durationMs) }
        if (sleepPending) {
            cancelSleep()
            _state.update { it.copy(playing = false, ended = true, positionMs = it.durationMs) }
            return
        }
        when {
            s.repeat == Repeat.One -> handler.post { openAt(s.index) }
            s.hasNext -> handler.post { openAt(s.index + 1) }
            s.repeat == Repeat.All && s.items.isNotEmpty() -> handler.post { openAt(0) }
            else -> _state.update { it.copy(playing = false, ended = true, positionMs = it.durationMs) }
        }
    }

    private var voutCount = 0
    private var voutRetriedFor: String? = null

    /**
     * The phone's hardware decoder sometimes fails to take the screen when videos are switched or the
     * screen rotates mid-start (sound plays, picture stays black). If there is a picture track but no
     * picture shortly after starting, reopen once at the same spot.
     */
    private val voutWatchdog = Runnable {
        val s = state.value
        val id = s.current?.id ?: return@Runnable
        if (voutCount == 0 && _castingTo.value == null && layout != null && appVisible && !s.audioOnly && mp.videoTracksCount > 0 && voutRetriedFor != id) {
            voutRetriedFor = id
            val at = mp.time
            openAt(s.index)
            pendingSeek = at
        }
    }

    private fun refreshTracks() {
        val video = runCatching { mp.currentVideoTrack }.getOrNull()
        val (w, h) = video?.let {
            // Rotated phone clips report their stored size; swap so portrait reads as portrait.
            val rotated = it.orientation in 4..7 // libVLC: LeftTop, LeftBottom, RightTop, RightBottom
            if (rotated) it.height to it.width else it.width to it.height
        } ?: (state.value.videoWidth to state.value.videoHeight)
        _state.update {
            it.copy(
                videoWidth = w,
                videoHeight = h,
                audioTracks = mp.audioTracks.orEmpty().map { t -> Track(t.id, t.name) },
                audioTrack = mp.audioTrack,
                spuTracks = mp.spuTracks.orEmpty().map { t -> Track(t.id, t.name) },
                spuTrack = mp.spuTrack,
            )
        }
    }

    private fun saveProgress() {
        lastSave = System.currentTimeMillis()
        val s = state.value
        val id = s.current?.libraryId ?: return
        if (s.durationMs > 0 && !s.ended) WatchStore.update(id, s.positionMs, s.durationMs)
    }

    // ---- Audio ----------------------------------------------------------------------------

    private fun applyEqualizer(s: Settings) {
        if (!s.eqEnabled && !s.vocalClarity) {
            mp.setEqualizer(null)
            return
        }
        val eq = MediaPlayer.Equalizer.create()
        eq.setPreAmp(if (s.eqEnabled) s.preamp else 0f)
        for (i in 0 until Eq.BANDS) {
            val base = if (s.eqEnabled) s.bands.getOrElse(i) { 0f } else 0f
            eq.setAmp(i, base + if (s.vocalClarity) VOCAL_LIFT[i] else 0f)
        }
        mp.setEqualizer(eq)
    }

    private val focusRequest by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
            .setOnAudioFocusChangeListener { change ->
                when (change) {
                    AudioManager.AUDIOFOCUS_LOSS -> pause()
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> { if (mp.isPlaying) { resumeOnFocus = true; mp.pause() } }
                    AudioManager.AUDIOFOCUS_GAIN -> if (resumeOnFocus) { resumeOnFocus = false; mp.play() }
                }
            }
            .build()
    }
    private var resumeOnFocus = false

    private fun requestFocus() = audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED

    /** Headphones unplugged: pause, like every player. */
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = pause()
    }

    /** Lifts speech frequencies (roughly 600 Hz - 6 kHz). */
    private val VOCAL_LIFT = listOf(-2f, -1f, 0f, 2f, 3f, 4f, 3f, 1f, 0f, -1f)
}
