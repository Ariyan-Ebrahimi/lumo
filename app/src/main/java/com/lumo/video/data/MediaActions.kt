package com.lumo.video.data

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Delete / rename / share for library videos. Android asks the user before an app may change or remove
 * another app's media, so delete and rename may return an [IntentSender] to launch first.
 */
object MediaActions {

    /** Bumped after a change, so the library reloads. */
    val changes = MutableStateFlow(0)

    /** Returns a confirmation to launch, or null when the file is already gone. */
    fun delete(context: Context, uri: Uri): IntentSender? {
        if (Build.VERSION.SDK_INT >= 30) return MediaStore.createDeleteRequest(context.contentResolver, listOf(uri)).intentSender
        return try {
            context.contentResolver.delete(uri, null, null)
            changes.value++
            null
        } catch (e: RecoverableSecurityException) {
            e.userAction.actionIntent.intentSender
        }
    }

    /** Android 11+: permission to change another app's video, asked once before [rename]. */
    fun writeRequest(context: Context, uri: Uri): IntentSender? =
        if (Build.VERSION.SDK_INT >= 30) MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender else null

    /** Renames, keeping the file's extension. On Android 10 may return a confirmation to launch first. */
    fun rename(context: Context, uri: Uri, newTitle: String): IntentSender? {
        val oldName = displayName(context, uri)
        val ext = oldName.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
        val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, newTitle.trim() + ext) }
        return try {
            context.contentResolver.update(uri, values, null, null)
            changes.value++
            null
        } catch (e: RecoverableSecurityException) {
            e.userAction.actionIntent.intentSender
        }
    }

    fun displayName(context: Context, uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "video.mp4"

    fun share(context: Context, uri: Uri, title: String) {
        val send = Intent(Intent.ACTION_SEND).setType("video/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
