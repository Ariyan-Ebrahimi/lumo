package com.lumo.video

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.graphics.drawable.Icon
import androidx.core.content.ContextCompat
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.util.Rational
import androidx.lifecycle.Lifecycle
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import com.lumo.video.data.VaultStore
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lumo.video.data.Downloader
import com.lumo.video.data.extractUrl
import com.lumo.video.playback.Playback
import com.lumo.video.ui.LumoRoot
import com.lumo.video.ui.LumoTheme

// FragmentActivity (a ComponentActivity) because the vault's fingerprint prompt needs it.
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent { LumoTheme { LumoRoot() } }
        ContextCompat.registerReceiver(this, pipToggle, IntentFilter(ACTION_PIP_TOGGLE), ContextCompat.RECEIVER_NOT_EXPORTED)
        // Telegram and others can relaunch a screen Android rebuilt from saved state with a NEW file, so only
        // skip the intent when it is the very one this screen already handled (e.g. after a rotation).
        handled = savedInstanceState?.getString(KEY_HANDLED)
        if (intentKey(intent) != handled) handleOpen(intent)
    }

    override fun onDestroy() {
        unregisterReceiver(pipToggle)
        super.onDestroy()
    }

    /** The floating window's play/pause button. */
    private val pipToggle = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Playback.toggle()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpen(intent)
    }

    private var handled: String? = null

    private fun intentKey(intent: Intent?): String? = intent?.let { "${it.action}|${it.dataString}|${it.getStringExtra(Intent.EXTRA_TEXT)}" }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_HANDLED, handled)
    }

    private fun handleOpen(intent: Intent?) {
        handled = intentKey(intent)
        val uri = intent?.data
        if (intent?.action == Intent.ACTION_VIEW && uri != null) Playback.playUri(uri)
        // "Share → Lumo" from Instagram / TikTok: download the shared link.
        if (intent?.action == Intent.ACTION_SEND) {
            val url = intent.getStringExtra(Intent.EXTRA_TEXT)?.let(::extractUrl)
            if (url != null) {
                Downloader.start(url)
                Downloader.shareRequests.value++
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Playback.onAppShown(this)
    }

    override fun onStop() {
        super.onStop()
        // In picture-in-picture the video is still on screen, so no background notification.
        if (!isChangingConfigurations && !isInPictureInPictureMode) Playback.onAppHidden(this)
        // The vault locks again whenever Lumo leaves the screen.
        if (!isChangingConfigurations) VaultStore.lock()
        if (!isChangingConfigurations) ContinueWidget.refresh(this)
    }

    private var pipEnabled = false
    private var pipParams: PictureInPictureParams = PictureInPictureParams.Builder().build()

    /**
     * Called by the player screen: Home shrinks the video into a floating window while it plays
     * ([enabled]); the window shows a play or pause button matching [playing].
     */
    fun setPip(enabled: Boolean, playing: Boolean, width: Int, height: Int) {
        val toggle = PendingIntent.getBroadcast(this, 0, Intent(ACTION_PIP_TOGGLE).setPackage(packageName), PendingIntent.FLAG_IMMUTABLE)
        val label = if (playing) "Pause" else "Play"
        val icon = Icon.createWithResource(this, if (playing) R.drawable.ic_pip_pause else R.drawable.ic_pip_play)
        val builder = PictureInPictureParams.Builder().setActions(listOf(RemoteAction(icon, label, label, toggle)))
        if (width > 0 && height > 0) {
            // Android rejects ratios outside 1:2.39 .. 2.39:1.
            val ratio = (width.toFloat() / height).coerceIn(1 / 2.39f, 2.39f)
            builder.setAspectRatio(Rational((ratio * 1000).toInt(), 1000))
        }
        if (Build.VERSION.SDK_INT >= 31) builder.setAutoEnterEnabled(enabled).setSeamlessResizeEnabled(true)
        pipParams = builder.build()
        pipEnabled = enabled
        setPictureInPictureParams(pipParams)
    }

    /** "Pop-up player" in the player's menu. */
    fun enterPip() {
        enterPictureInPictureMode(pipParams)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Android 12+ enters on its own via setAutoEnterEnabled.
        if (Build.VERSION.SDK_INT < 31 && pipEnabled) enterPictureInPictureMode(pipParams)
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        Playback.inPip.value = isInPictureInPictureMode
        // Leaving PiP while stopped means the window was swiped away, not expanded.
        if (!isInPictureInPictureMode && lifecycle.currentState == Lifecycle.State.CREATED) Playback.pause()
    }

    private companion object {
        const val ACTION_PIP_TOGGLE = "com.lumo.video.PIP_TOGGLE"
        const val KEY_HANDLED = "handledIntent"
    }
}
