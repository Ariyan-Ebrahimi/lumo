package com.lumo.video.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class Video(
    val id: Long,
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedMs: Long,
    val folder: String,
    val width: Int,
    val height: Int,
) {
    val category: Category = categorize(title, folder, durationMs)
}

object VideoRepository {

    /** Every video MediaStore knows about (internal storage and SD cards), newest first. */
    fun load(context: Context): List<Video> {
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
        )
        val videos = mutableListOf<Video>()
        context.contentResolver.query(collection, projection, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                videos += Video(
                    id = id,
                    uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                    title = cleanTitle(c.getString(1) ?: "Video"),
                    durationMs = c.getLong(2),
                    sizeBytes = c.getLong(3),
                    dateAddedMs = c.getLong(4) * 1000,
                    folder = c.getString(5) ?: "Other",
                    width = c.getInt(6),
                    height = c.getInt(7),
                )
            }
        }
        return videos
    }
}
