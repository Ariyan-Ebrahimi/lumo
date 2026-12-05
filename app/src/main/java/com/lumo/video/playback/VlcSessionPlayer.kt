package com.lumo.video.playback

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/** Presents the libVLC [Playback] engine as a Media3 player, so the media session can drive it. */
class VlcSessionPlayer : SimpleBasePlayer(Looper.getMainLooper()) {

    init {
        Playback.onChange = { invalidateState() }
    }

    override fun getState(): State {
        val s = Playback.state.value
        val playlist = s.items.mapIndexed { i, item ->
            MediaItemData.Builder(item.id)
                .setMediaItem(
                    MediaItem.Builder()
                        .setMediaId(item.id)
                        .setUri(item.uri)
                        .setMediaMetadata(MediaMetadata.Builder().setTitle(item.title).setArtist(item.folder).build())
                        .build(),
                )
                .setDurationUs(if (i == s.index && s.durationMs > 0) s.durationMs * 1000 else C.TIME_UNSET)
                .build()
        }
        return State.Builder()
            .setAvailableCommands(
                Player.Commands.Builder().addAll(
                    COMMAND_PLAY_PAUSE, COMMAND_STOP, COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_NEXT, COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_PREVIOUS, COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    COMMAND_SEEK_TO_MEDIA_ITEM, COMMAND_GET_CURRENT_MEDIA_ITEM, COMMAND_GET_TIMELINE, COMMAND_GET_METADATA,
                ).build(),
            )
            .setPlaylist(playlist)
            .setCurrentMediaItemIndex(s.index.coerceIn(0, (playlist.size - 1).coerceAtLeast(0)))
            .setPlayWhenReady(s.playing, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(
                when {
                    playlist.isEmpty() -> STATE_IDLE
                    s.ended -> STATE_ENDED
                    else -> STATE_READY
                },
            )
            .setContentPositionMs { Playback.state.value.positionMs }
            .build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (playWhenReady) Playback.play() else Playback.pause()
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val s = Playback.state.value
        when {
            mediaItemIndex != s.index && mediaItemIndex in s.items.indices -> Playback.playIndex(mediaItemIndex)
            positionMs != C.TIME_UNSET -> Playback.seekTo(positionMs)
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        Playback.pause()
        return Futures.immediateVoidFuture()
    }

    override fun handleRelease(): ListenableFuture<*> {
        Playback.onChange = null
        return Futures.immediateVoidFuture()
    }
}
