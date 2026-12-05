package com.lumo.video.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

data class Progress(val positionMs: Long, val durationMs: Long, val updatedAt: Long) {
    val fraction: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    /** 95% in, or under 3 s left (short clips never reach 95% before the last tick). */
    val finished: Boolean get() = fraction >= 0.95f || (durationMs > 0 && durationMs - positionMs < 3_000)
}

/** Where each video was left off, plus total watch time. Saved by the player, read by the library. */
object WatchStore {
    private lateinit var prefs: SharedPreferences
    private val _progress = MutableStateFlow<Map<Long, Progress>>(emptyMap())
    val progress: StateFlow<Map<Long, Progress>> = _progress
    private val _watchTimeMs = MutableStateFlow(0L)
    val watchTimeMs: StateFlow<Long> = _watchTimeMs

    fun init(context: Context) {
        prefs = context.getSharedPreferences("watch", Context.MODE_PRIVATE)
        _watchTimeMs.value = prefs.getLong("watchTime", 0L)
        _progress.value = runCatching {
            val o = JSONObject(prefs.getString("progress", "{}")!!)
            o.keys().asSequence().associate { key ->
                val a = o.getJSONArray(key)
                key.toLong() to Progress(a.getLong(0), a.getLong(1), a.getLong(2))
            }
        }.getOrDefault(emptyMap())
    }

    fun update(id: Long, positionMs: Long, durationMs: Long) {
        _progress.update { it + (id to Progress(positionMs, durationMs, System.currentTimeMillis())) }
        val o = JSONObject()
        _progress.value.forEach { (k, p) -> o.put(k.toString(), JSONArray(listOf(p.positionMs, p.durationMs, p.updatedAt))) }
        prefs.edit().putString("progress", o.toString()).apply()
    }

    fun addWatchTime(ms: Long) {
        _watchTimeMs.update { it + ms }
        prefs.edit().putLong("watchTime", _watchTimeMs.value).apply()
    }

    /** Where to start: the saved spot, unless it was barely started or already finished. */
    fun resumePosition(id: Long): Long =
        _progress.value[id]?.takeIf { !it.finished && it.positionMs > 5_000 }?.positionMs ?: 0L
}

data class Settings(
    val eqEnabled: Boolean = false,
    /** Index into VLC's built-in presets, or [Eq.CUSTOM]. */
    val eqPreset: Int = 0,
    val preamp: Float = 12f,
    /** dB for VLC's ten bands ([Eq.LABELS]). */
    val bands: List<Float> = List(Eq.BANDS) { 0f },
    /** 0..1 */
    val bassBoost: Float = 0f,
    val vocalClarity: Boolean = false,
    val surround: Boolean = false,
    /** Night mode: squeezes loud explosions and lifts quiet dialogue. */
    val nightMode: Boolean = false,
    val backgroundPlay: Boolean = true,
    /** 0 small, 1 medium, 2 large */
    val subtitleSize: Int = 1,
    val hwAccel: Boolean = true,
    val gestures: Boolean = true,
    // VLC's "Control settings"
    val showSeekButtons: Boolean = false,
    val showPrevNext: Boolean = true,
    val seekStepSec: Int = 10,
    val displayUnderNotch: Boolean = true,
    /** OpenSubtitles.com API key for "Download subtitles". */
    val openSubtitlesKey: String = "",
    val subtitleLanguage: String = "en",
    /** AI subtitles: language spoken in the video, and the language to show. */
    val autoSubSpoken: String = "en",
    val autoSubShow: String = "en",
)

/** VLC's equalizer layout: ten bands, ±20 dB, with a preamp. Presets come from libVLC itself. */
object Eq {
    const val BANDS = 10
    const val CUSTOM = -1
    const val MAX_DB = 20f
    val LABELS = listOf("60", "170", "310", "600", "1K", "3K", "6K", "12K", "14K", "16K")
}

object AppSettings {
    private lateinit var prefs: SharedPreferences
    private val _state = MutableStateFlow(Settings())
    val state: StateFlow<Settings> = _state

    fun init(context: Context) {
        prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        _state.value = runCatching { fromJson(JSONObject(prefs.getString("settings", null)!!)) }.getOrDefault(Settings())
    }

    fun update(transform: (Settings) -> Settings) {
        _state.update(transform)
        prefs.edit().putString("settings", toJson(_state.value).toString()).apply()
    }

    private fun toJson(s: Settings) = JSONObject()
        .put("eqEnabled", s.eqEnabled)
        .put("eqPreset", s.eqPreset)
        .put("preamp", s.preamp.toDouble())
        .put("bands10", JSONArray(s.bands.map { it.toDouble() }))
        .put("bassBoost", s.bassBoost.toDouble())
        .put("vocalClarity", s.vocalClarity)
        .put("surround", s.surround)
        .put("nightMode", s.nightMode)
        .put("backgroundPlay", s.backgroundPlay)
        .put("subtitleSize", s.subtitleSize)
        .put("hwAccel", s.hwAccel)
        .put("gestures", s.gestures)
        .put("showSeekButtons", s.showSeekButtons)
        .put("showPrevNext", s.showPrevNext)
        .put("seekStepSec", s.seekStepSec)
        .put("displayUnderNotch", s.displayUnderNotch)
        .put("openSubtitlesKey", s.openSubtitlesKey)
        .put("subtitleLanguage", s.subtitleLanguage)
        .put("autoSubSpoken", s.autoSubSpoken)
        .put("autoSubShow", s.autoSubShow)

    private fun fromJson(o: JSONObject): Settings {
        val d = Settings()
        // Older builds saved five bands under "bands"; those start fresh at flat.
        val bands = o.optJSONArray("bands10")
        return Settings(
            eqEnabled = o.optBoolean("eqEnabled", d.eqEnabled),
            eqPreset = o.optInt("eqPreset", d.eqPreset),
            preamp = o.optDouble("preamp", d.preamp.toDouble()).toFloat(),
            bands = if (bands != null && bands.length() == Eq.BANDS) List(Eq.BANDS) { bands.getDouble(it).toFloat() } else d.bands,
            bassBoost = o.optDouble("bassBoost", 0.0).toFloat(),
            vocalClarity = o.optBoolean("vocalClarity", d.vocalClarity),
            surround = o.optBoolean("surround", d.surround),
            nightMode = o.optBoolean("nightMode", d.nightMode),
            backgroundPlay = o.optBoolean("backgroundPlay", d.backgroundPlay),
            subtitleSize = o.optInt("subtitleSize", d.subtitleSize),
            hwAccel = o.optBoolean("hwAccel", d.hwAccel),
            gestures = o.optBoolean("gestures", d.gestures),
            showSeekButtons = o.optBoolean("showSeekButtons", d.showSeekButtons),
            showPrevNext = o.optBoolean("showPrevNext", d.showPrevNext),
            seekStepSec = o.optInt("seekStepSec", d.seekStepSec),
            displayUnderNotch = o.optBoolean("displayUnderNotch", d.displayUnderNotch),
            openSubtitlesKey = o.optString("openSubtitlesKey", d.openSubtitlesKey),
            subtitleLanguage = o.optString("subtitleLanguage", d.subtitleLanguage),
            autoSubSpoken = o.optString("autoSubSpoken", d.autoSubSpoken),
            autoSubShow = o.optString("autoSubShow", d.autoSubShow),
        )
    }
}

/** Bookmarked positions per video (keyed by queue item id), like VLC's Bookmarks. */
object BookmarkStore {
    private lateinit var prefs: SharedPreferences
    private val _marks = MutableStateFlow<Map<String, List<Long>>>(emptyMap())
    val marks: StateFlow<Map<String, List<Long>>> = _marks

    fun init(context: Context) {
        prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
        _marks.value = runCatching {
            val o = JSONObject(prefs.getString("bookmarks", "{}")!!)
            o.keys().asSequence().associateWith { k -> val a = o.getJSONArray(k); List(a.length()) { a.getLong(it) } }
        }.getOrDefault(emptyMap())
    }

    fun add(id: String, positionMs: Long) = edit { it + (id to ((it[id].orEmpty() + positionMs).distinct().sorted())) }
    fun remove(id: String, positionMs: Long) = edit { it + (id to (it[id].orEmpty() - positionMs)) }

    private fun edit(transform: (Map<String, List<Long>>) -> Map<String, List<Long>>) {
        _marks.update(transform)
        val o = JSONObject()
        _marks.value.forEach { (k, v) -> o.put(k, JSONArray(v)) }
        prefs.edit().putString("bookmarks", o.toString()).apply()
    }
}

/** Named lists of video ids, in insertion order. */
object PlaylistStore {
    private lateinit var prefs: SharedPreferences
    private val _playlists = MutableStateFlow<Map<String, List<Long>>>(emptyMap())
    val playlists: StateFlow<Map<String, List<Long>>> = _playlists

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playlists", Context.MODE_PRIVATE)
        _playlists.value = runCatching {
            val o = JSONObject(prefs.getString("playlists", "{}")!!)
            val map = linkedMapOf<String, List<Long>>()
            o.keys().forEach { name -> val a = o.getJSONArray(name); map[name] = List(a.length()) { a.getLong(it) } }
            map
        }.getOrDefault(emptyMap())
    }

    fun add(name: String, id: Long) = edit { it + (name to ((it[name] ?: emptyList()) - id + id)) }
    fun remove(name: String, id: Long) = edit { it + (name to (it[name] ?: emptyList()) - id) }
    fun delete(name: String) = edit { it - name }

    private fun edit(transform: (Map<String, List<Long>>) -> Map<String, List<Long>>) {
        _playlists.update(transform)
        val o = JSONObject()
        _playlists.value.forEach { (k, v) -> o.put(k, JSONArray(v)) }
        prefs.edit().putString("playlists", o.toString()).apply()
    }
}
