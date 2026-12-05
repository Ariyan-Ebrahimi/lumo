package com.lumo.video.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.lumo.video.MainActivity

/** Gives the shared player a media session: notification, lock-screen and headset controls. */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        session = MediaSession.Builder(this, VlcSessionPlayer()).setSessionActivity(open).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        Playback.pause()
        stopSelf()
    }

    override fun onDestroy() {
        // The engine is app-wide and outlives the service; only the session and its wrapper go.
        session?.player?.release()
        session?.release()
        session = null
        super.onDestroy()
    }
}
