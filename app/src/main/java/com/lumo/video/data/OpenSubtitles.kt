package com.lumo.video.data

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

/** One search hit from OpenSubtitles.com. */
data class SubtitleResult(val fileId: Long, val name: String, val language: String, val downloads: Int)

/**
 * Minimal OpenSubtitles.com REST client (api/v1) for VLC-style "Download subtitles".
 * Blocking; call from a background thread. Needs the user's own free API key.
 */
class OpenSubtitles(private val apiKey: String) {

    fun search(query: String, language: String): List<SubtitleResult> {
        val url = "$BASE/subtitles?query=${enc(query)}&languages=${enc(language)}"
        val json = JSONObject(request(url, "GET", null))
        val data = json.optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { i ->
            val attrs = data.getJSONObject(i).getJSONObject("attributes")
            val file = attrs.optJSONArray("files")?.optJSONObject(0) ?: return@mapNotNull null
            SubtitleResult(
                fileId = file.getLong("file_id"),
                name = attrs.optString("release").ifBlank { file.optString("file_name") },
                language = attrs.optString("language"),
                downloads = attrs.optInt("download_count"),
            )
        }
    }

    /** Downloads the subtitle into [dir] and returns the file. */
    fun download(result: SubtitleResult, dir: File): File {
        val json = JSONObject(request("$BASE/download", "POST", JSONObject().put("file_id", result.fileId).toString()))
        val link = json.getString("link")
        val name = json.optString("file_name").ifBlank { "${result.fileId}.srt" }.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        dir.mkdirs()
        val out = File(dir, name)
        (URL(link).openConnection() as HttpURLConnection).inputStream.use { input -> out.outputStream().use { input.copyTo(it) } }
        return out
    }

    private fun request(url: String, method: String, body: String?): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15_000
        c.readTimeout = 20_000
        c.setRequestProperty("Api-Key", apiKey)
        c.setRequestProperty("User-Agent", "Lumo v2.0")
        c.setRequestProperty("Accept", "application/json")
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = c.responseCode
        val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            val message = runCatching { JSONObject(text).optString("message") }.getOrNull().orEmpty()
            error(message.ifBlank { "OpenSubtitles error $code" })
        }
        return text
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private companion object {
        const val BASE = "https://api.opensubtitles.com/api/v1"
    }
}
