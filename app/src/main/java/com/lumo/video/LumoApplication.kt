package com.lumo.video

import android.app.Application
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Size
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options
import com.lumo.video.data.AppSettings
import com.lumo.video.data.BookmarkStore
import com.lumo.video.data.Downloader
import com.lumo.video.data.AutoSubtitles
import com.lumo.video.data.VaultStore
import com.lumo.video.playback.Playback
import com.lumo.video.data.PlaylistStore
import com.lumo.video.data.WatchStore

class LumoApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        WatchStore.init(this)
        AppSettings.init(this)
        PlaylistStore.init(this)
        BookmarkStore.init(this)
        VaultStore.init(this)
        Playback.init(this)
        Downloader.init(this)
        AutoSubtitles.init(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            add(ThumbnailFetcher.Factory(this@LumoApplication))
            add(object : Keyer<VideoThumb> {
                override fun key(data: VideoThumb, options: Options) = data.uri.toString()
            })
        }
        .crossfade(true)
        .build()
}

/** Image model for a video's poster frame. */
data class VideoThumb(val uri: Uri)

/** Uses the system's cached video thumbnails, which is much faster than decoding a frame. */
private class ThumbnailFetcher(private val data: VideoThumb, private val context: Context) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val bitmap = context.contentResolver.loadThumbnail(data.uri, Size(640, 360), null)
        return DrawableResult(BitmapDrawable(context.resources, bitmap), isSampled = true, dataSource = DataSource.DISK)
    }

    class Factory(private val context: Context) : Fetcher.Factory<VideoThumb> {
        override fun create(data: VideoThumb, options: Options, imageLoader: ImageLoader) = ThumbnailFetcher(data, context)
    }
}
