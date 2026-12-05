package com.lumo.video.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.webkit.CookieManager
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class Source(val label: String) { Instagram("Instagram"), TikTok("TikTok"), YouTube("YouTube"), Other("Link") }

fun sourceOf(url: String): Source = when {
    "instagram.com" in url || "instagr.am" in url -> Source.Instagram
    "tiktok.com" in url -> Source.TikTok
    "youtube.com" in url || "youtu.be" in url -> Source.YouTube
    else -> Source.Other
}

/** Pulls the first http(s) link out of shared text ("Check this reel! https://…"). */
fun extractUrl(text: String): String? = Regex("""https?://\S+""").find(text)?.value?.trimEnd('.', ',', ')', '"')

data class DownloadJob(
    val id: String,
    val url: String,
    val source: Source,
    val title: String = "",
    val progress: Float = 0f,
    val status: Status = Status.Queued,
    val error: String? = null,
    val savedUris: List<Uri> = emptyList(),
) {
    enum class Status { Queued, Preparing, Downloading, Saving, Done, Failed }
}

/**
 * Instagram / TikTok downloads through yt-dlp running on the phone. Files land in Movies/Lumo, so
 * they show up in the library. Instagram mostly needs the user's own login cookies (see [saveInstagramLogin]).
 */
object Downloader {
    private lateinit var app: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initLock = Mutex()
    private var ready = false
    // One at a time: yt-dlp on a phone is heavy, and Instagram rate-limits bursts.
    private val runLock = Mutex()

    private val _jobs = MutableStateFlow<List<DownloadJob>>(emptyList())
    val jobs: StateFlow<List<DownloadJob>> = _jobs

    /** Increments when a link is shared into Lumo, so the UI can open the Downloader tab. */
    val shareRequests = MutableStateFlow(0)

    private val _instagramLoggedIn = MutableStateFlow(false)
    val instagramLoggedIn: StateFlow<Boolean> = _instagramLoggedIn

    private val cookieFile get() = File(app.filesDir, "instagram_cookies.txt")

    fun init(context: Context) {
        app = context.applicationContext
        _instagramLoggedIn.value = cookieFile.exists()
    }

    fun start(url: String) {
        val job = DownloadJob(UUID.randomUUID().toString(), url, sourceOf(url))
        _jobs.update { listOf(job) + it }
        scope.launch { runLock.withLock { run(job.id) } }
    }

    fun retry(id: String) {
        val job = _jobs.value.firstOrNull { it.id == id } ?: return
        update(id) { it.copy(status = DownloadJob.Status.Queued, error = null, progress = 0f) }
        scope.launch { runLock.withLock { run(job.id) } }
    }

    fun remove(id: String) = _jobs.update { list -> list.filterNot { it.id == id } }

    fun clearFinished() = _jobs.update { list -> list.filterNot { it.status == DownloadJob.Status.Done || it.status == DownloadJob.Status.Failed } }

    private suspend fun ensureReady() = initLock.withLock {
        if (ready) return@withLock
        YoutubeDL.getInstance().init(app)
        FFmpeg.getInstance().init(app)
        // Sites change often; a fresh yt-dlp is what keeps downloads working. Failing to update is fine.
        runCatching { YoutubeDL.getInstance().updateYoutubeDL(app, YoutubeDL.UpdateChannel._STABLE) }
        ready = true
    }

    private suspend fun run(id: String) {
        val job = _jobs.value.firstOrNull { it.id == id } ?: return
        val work = File(app.cacheDir, "dl/$id").apply { deleteRecursively(); mkdirs() }
        try {
            update(id) { it.copy(status = DownloadJob.Status.Preparing) }
            ensureReady()
            val request = YoutubeDLRequest(job.url).apply {
                addOption("-o", "${work.absolutePath}/%(title).80B [%(id)s].%(ext)s")
                // Best mp4-friendly video+audio, merged to mp4 so every player (and the library) can read it.
                // YouTube offers up to 8K; 1080p keeps phone downloads quick and files reasonable.
                val cap = if (job.source == Source.YouTube) "[height<=1080]" else ""
                addOption("-f", "bv*$cap[ext=mp4]+ba[ext=m4a]/bv*$cap+ba/b$cap/b")
                addOption("--no-playlist")
                addOption("--merge-output-format", "mp4")
                addOption("--no-mtime")
                addOption("--restrict-filenames")
                if (job.source == Source.Instagram && cookieFile.exists()) addOption("--cookies", cookieFile.absolutePath)
            }
            update(id) { it.copy(status = DownloadJob.Status.Downloading) }
            YoutubeDL.getInstance().execute(request, id) { progress, _, line ->
                val title = Regex("""Destination: .*/(.+?) \[""").find(line)?.groupValues?.get(1)?.replace('_', ' ')
                update(id) { it.copy(progress = (progress / 100f).coerceIn(0f, 1f), title = title ?: it.title) }
            }
            update(id) { it.copy(status = DownloadJob.Status.Saving, progress = 1f) }
            val files = work.listFiles().orEmpty().filter { it.isFile && it.extension.lowercase() in setOf("mp4", "mkv", "webm", "mov", "jpg", "jpeg", "png", "webp") }
            if (files.isEmpty()) error("Nothing to download at this link")
            val saved = files.map(::saveToGallery)
            val name = files.first().nameWithoutExtension.substringBeforeLast(" [").replace('_', ' ')
            update(id) { it.copy(status = DownloadJob.Status.Done, savedUris = saved, title = it.title.ifBlank { name }) }
        } catch (e: Throwable) {
            // Throwable, not Exception: a broken yt-dlp setup throws Errors, which must not crash the app.
            update(id) { it.copy(status = DownloadJob.Status.Failed, error = friendlyError(job.source, e.message.orEmpty())) }
        } finally {
            work.deleteRecursively()
        }
    }

    /** Copies into Movies/Lumo (videos) or Pictures/Lumo (photo posts) through MediaStore. */
    private fun saveToGallery(file: File): Uri {
        val video = file.extension.lowercase() in setOf("mp4", "mkv", "webm", "mov")
        val collection = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeOf(file))
            put(MediaStore.MediaColumns.RELATIVE_PATH, if (video) "Movies/Lumo" else "Pictures/Lumo")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = app.contentResolver
        val uri = resolver.insert(collection, values) ?: error("Couldn't save to the gallery")
        try {
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    private fun mimeOf(file: File) = when (file.extension.lowercase()) {
        "mp4" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    private fun friendlyError(source: Source, raw: String): String = when {
        source == Source.Instagram && (
            "login" in raw.lowercase() || "rate-limit" in raw.lowercase() || "cookies" in raw.lowercase() || "empty media response" in raw.lowercase()
            ) -> "Instagram wants you to sign in. Tap \"Sign in to Instagram\" and try again."
        "Unsupported URL" in raw -> "This link isn't supported. Use an Instagram, TikTok or YouTube link."
        "Private" in raw || "private" in raw -> "This post is private."
        "Unable to resolve host" in raw || "Failed to resolve" in raw || "Network is unreachable" in raw -> "No internet connection."
        else -> raw.lineSequence().lastOrNull { it.startsWith("ERROR") }?.removePrefix("ERROR: ")?.take(160) ?: "Download failed"
    }

    private fun update(id: String, transform: (DownloadJob) -> DownloadJob) =
        _jobs.update { list -> list.map { if (it.id == id) transform(it) else it } }

    // ---- Instagram login --------------------------------------------------------------------

    /**
     * Called after the user signs in inside the in-app browser: writes the session cookies in the
     * Netscape format yt-dlp reads. Returns false if there is no session yet.
     */
    fun saveInstagramLogin(): Boolean {
        val raw = CookieManager.getInstance().getCookie("https://www.instagram.com").orEmpty()
        if ("sessionid=" !in raw) return false
        val lines = raw.split(";").mapNotNull { part ->
            val (name, value) = part.trim().split("=", limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
            ".instagram.com\tTRUE\t/\tTRUE\t0\t$name\t$value"
        }
        cookieFile.writeText("# Netscape HTTP Cookie File\n" + lines.joinToString("\n") + "\n")
        _instagramLoggedIn.value = true
        return true
    }

    fun signOutInstagram() {
        cookieFile.delete()
        CookieManager.getInstance().removeAllCookies(null)
        _instagramLoggedIn.value = false
    }
}
