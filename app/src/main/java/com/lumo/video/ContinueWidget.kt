package com.lumo.video

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.util.Size
import android.widget.RemoteViews
import com.lumo.video.data.VaultStore
import com.lumo.video.data.WatchStore
import com.lumo.video.data.cleanTitle
import com.lumo.video.data.formatTime
import kotlin.concurrent.thread

/** Home screen "Continue watching": the most recent unfinished video; a tap resumes it. */
class ContinueWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    companion object {
        /** Redraws every placed widget. Safe to call often; does the work off the main thread. */
        fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, ContinueWidget::class.java))
            if (ids.isEmpty()) return
            thread(name = "continue-widget") {
                val views = runCatching { render(app) }.getOrElse { emptyViews(app) }
                manager.updateAppWidget(ids, views)
            }
        }

        private fun render(context: Context): RemoteViews {
            val hidden = VaultStore.hidden.value
            val (id, progress) = WatchStore.progress.value.entries
                .filter { !it.value.finished && it.value.fraction > 0.01f && it.key !in hidden }
                .maxByOrNull { it.value.updatedAt }
                ?.let { it.key to it.value } ?: return emptyViews(context)
            val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
            val name = context.contentResolver.query(uri, arrayOf(MediaStore.Video.Media.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: return emptyViews(context)
            val views = RemoteViews(context.packageName, R.layout.widget_continue)
            views.setTextViewText(R.id.widget_title, cleanTitle(name))
            views.setTextViewText(R.id.widget_sub, "${formatTime(progress.durationMs - progress.positionMs)} left")
            views.setProgressBar(R.id.widget_progress, 1000, (progress.fraction * 1000).toInt(), false)
            runCatching { context.contentResolver.loadThumbnail(uri, Size(480, 270), null) }.getOrNull()
                ?.let { views.setImageViewBitmap(R.id.widget_thumb, it) }
            // Same path as "Open with Lumo", so it resumes where it was left.
            val open = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setDataAndType(uri, "video/*")
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 1, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            return views
        }

        private fun emptyViews(context: Context) = RemoteViews(context.packageName, R.layout.widget_continue).apply {
            setTextViewText(R.id.widget_label, "LUMO")
            setTextViewText(R.id.widget_title, "Nothing to continue")
            setTextViewText(R.id.widget_sub, "Start a video and it will wait for you here")
            setProgressBar(R.id.widget_progress, 1000, 0, false)
            setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 2, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        }
    }
}
