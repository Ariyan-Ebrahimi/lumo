package com.lumo.video.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer

data class SubCue(val startMs: Long, val endMs: Long, val text: String)

enum class SubLang(val code: String, val label: String, val model: String) {
    English("en", "English", "vosk-model-small-en-us-0.15"),
    Persian("fa", "فارسی (Persian)", "vosk-model-small-fa-0.42"),
    Turkish("tr", "Türkçe (Turkish)", "vosk-model-small-tr-0.3"),
}

sealed interface AutoSubStatus {
    data object Off : AutoSubStatus
    data class Downloading(val what: String, val progress: Float) : AutoSubStatus
    data object Listening : AutoSubStatus
    data class Failed(val message: String) : AutoSubStatus
}

/**
 * AI subtitles made on the phone: the video's sound is decoded just ahead of the playhead, turned into
 * text by Vosk (offline speech recognition), and optionally translated by ML Kit (also on the phone).
 * The result is a list of timed cues the player draws itself.
 */
object AutoSubtitles {
    private const val RATE = 16_000
    /** How far ahead of the playhead to listen; more is wasted work if the user seeks. */
    private const val LEAD_MS = 45_000L

    private lateinit var app: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var model: Pair<SubLang, Model>? = null

    private val _status = MutableStateFlow<AutoSubStatus>(AutoSubStatus.Off)
    val status: StateFlow<AutoSubStatus> = _status
    private val _cues = MutableStateFlow<List<SubCue>>(emptyList())
    val cues: StateFlow<List<SubCue>> = _cues

    /** Where the player is, so listening can follow seeks. Set by the player screen. */
    @Volatile var playheadMs = 0L

    fun init(context: Context) {
        app = context.applicationContext
    }

    private var current: Triple<Uri, SubLang, SubLang>? = null

    fun start(uri: Uri, spoken: SubLang, show: SubLang) {
        stop()
        current = Triple(uri, spoken, show)
        _cues.value = emptyList()
        job = scope.launch {
            try {
                val vosk = loadModel(spoken)
                val translator = if (show != spoken) prepareTranslator(spoken, show) else null
                _status.value = AutoSubStatus.Listening
                listen(uri, vosk, translator)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                _status.value = AutoSubStatus.Failed(e.message ?: "Auto subtitles stopped")
            }
        }
    }

    /** When the player moves to another video, keeps listening there with the same languages. */
    fun follow(uri: Uri) {
        val (was, spoken, show) = current ?: return
        if (was != uri && _status.value != AutoSubStatus.Off) start(uri, spoken, show)
    }

    fun stop() {
        current = null
        job?.cancel()
        job = null
        _status.value = AutoSubStatus.Off
        _cues.value = emptyList()
    }

    fun cueAt(ms: Long): SubCue? = _cues.value.lastOrNull { ms in it.startMs..it.endMs }

    // ---- Listening ----------------------------------------------------------------------------

    private suspend fun listen(uri: Uri, vosk: Model, translator: Translator?) {
        app.contentResolver.openFileDescriptor(uri, "r")!!.use { pfd ->
            val extractor = MediaExtractor().apply { setDataSource(pfd.fileDescriptor) }
            val track = (0 until extractor.trackCount).firstOrNull { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
                ?: error("This video has no sound")
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            decoder.configure(format, null, null, 0)
            decoder.start()
            val recognizer = Recognizer(vosk, RATE.toFloat()).apply { setWords(true) }
            try {
                var sessionStart = -1L // where the current pass began (ms)
                var heardUpTo = 0L // how far this pass has decoded (ms)
                val resampler = Resampler()
                val info = MediaCodec.BufferInfo()
                var inputEnded = false
                // Own job only: a newer session replaces `job`, and this one must still notice it was cancelled.
                while (currentCoroutineContext().isActive) {
                    val head = playheadMs
                    // A seek outside what this pass covers: start listening again from the new spot.
                    if (sessionStart < 0 || head < sessionStart - 1_000 || head > heardUpTo + 3_000) {
                        sessionStart = (head - 1_000).coerceAtLeast(0)
                        heardUpTo = sessionStart
                        extractor.seekTo(sessionStart * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                        decoder.flush()
                        inputEnded = false
                        recognizer.reset()
                        resampler.reset()
                        continue
                    }
                    if (heardUpTo - head > LEAD_MS) {
                        delay(300)
                        continue
                    }
                    val i = if (inputEnded) -1 else decoder.dequeueInputBuffer(5_000)
                    if (i >= 0) {
                        val size = extractor.readSampleData(decoder.getInputBuffer(i)!!, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEnded = true
                        } else {
                            decoder.queueInputBuffer(i, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                    val o = decoder.dequeueOutputBuffer(info, 5_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        resampler.setInput(decoder.outputFormat)
                    } else if (o >= 0) {
                        val chunkStartMs = info.presentationTimeUs / 1000
                        if (info.size > 0 && chunkStartMs >= sessionStart - 500) {
                            if (resampler.empty) resampler.originMs = chunkStartMs
                            val pcm = resampler.convert(decoder.getOutputBuffer(o)!!, info.offset, info.size)
                            val accepted = recognizer.acceptWaveForm(pcm, pcm.size)
                            if (accepted) addResult(recognizer.result, resampler.originMs, translator)
                            heardUpTo = chunkStartMs
                        }
                        decoder.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            addResult(recognizer.finalResult, resampler.originMs, translator)
                            heardUpTo = Long.MAX_VALUE / 2 // nothing more to hear; wait for a seek back
                        }
                    }
                }
            } finally {
                recognizer.close()
                runCatching { decoder.stop() }
                decoder.release()
                extractor.release()
            }
        }
    }

    /** Turns one Vosk result (with word timings) into short, readable cues. */
    private suspend fun addResult(json: String, originMs: Long, translator: Translator?) {
        val words = JSONObject(json).optJSONArray("result") ?: return
        val lines = mutableListOf<SubCue>()
        var current = mutableListOf<Triple<String, Long, Long>>()
        fun flush() {
            if (current.isEmpty()) return
            lines += SubCue(current.first().second, current.last().third + 600, current.joinToString(" ") { it.first })
            current = mutableListOf()
        }
        for (i in 0 until words.length()) {
            val w = words.getJSONObject(i)
            val start = originMs + (w.getDouble("start") * 1000).toLong()
            val end = originMs + (w.getDouble("end") * 1000).toLong()
            val last = current.lastOrNull()
            // New line after 8 words, 3.5 s, or a pause.
            if (last != null && (current.size >= 8 || end - current.first().second > 3_500 || start - last.third > 700)) flush()
            current += Triple(w.getString("word"), start, end)
        }
        flush()
        val shown = if (translator == null) lines else lines.map { it.copy(text = runCatching { translator.translateNow(it.text) }.getOrDefault(it.text)) }
        currentCoroutineContext().ensureActive() // a stopped session must not add lines
        _cues.update { (it + shown).sortedBy { c -> c.startMs }.takeLast(400) }
    }

    // ---- Models -------------------------------------------------------------------------------

    private fun loadModel(lang: SubLang): Model {
        model?.takeIf { it.first == lang }?.let { return it.second }
        val root = File(app.filesDir, "vosk")
        val dir = File(root, lang.model)
        if (!File(dir, "conf").exists()) download(lang, root)
        model?.second?.close()
        return Model(dir.absolutePath).also { model = lang to it }
    }

    private fun download(lang: SubLang, root: File) {
        _status.value = AutoSubStatus.Downloading("${lang.label} speech model", 0f)
        val zip = File(app.cacheDir, "${lang.model}.zip")
        val c = URL("https://alphacephei.com/vosk/models/${lang.model}.zip").openConnection() as HttpURLConnection
        c.connectTimeout = 20_000
        c.readTimeout = 30_000
        val total = c.contentLengthLong.coerceAtLeast(1)
        c.inputStream.use { input ->
            zip.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    _status.value = AutoSubStatus.Downloading("${lang.label} speech model", (done.toFloat() / total).coerceIn(0f, 1f))
                }
            }
        }
        root.mkdirs()
        ZipInputStream(zip.inputStream().buffered()).use { z ->
            while (true) {
                val entry = z.nextEntry ?: break
                val out = File(root, entry.name)
                // Zip entries must stay inside the models folder.
                if (!out.canonicalPath.startsWith(root.canonicalPath)) continue
                if (entry.isDirectory) out.mkdirs() else { out.parentFile?.mkdirs(); out.outputStream().use { z.copyTo(it) } }
            }
        }
        zip.delete()
    }

    private suspend fun prepareTranslator(from: SubLang, to: SubLang): Translator {
        fun code(l: SubLang) = when (l) {
            SubLang.English -> TranslateLanguage.ENGLISH
            SubLang.Persian -> TranslateLanguage.PERSIAN
            SubLang.Turkish -> TranslateLanguage.TURKISH
        }
        val translator = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(code(from)).setTargetLanguage(code(to)).build())
        _status.value = AutoSubStatus.Downloading("${to.label} translation", 0.5f)
        suspendCancellableCoroutine { cont ->
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
        return translator
    }

    private suspend fun Translator.translateNow(text: String): String = suspendCancellableCoroutine { cont ->
        translate(text).addOnSuccessListener { cont.resume(it) }.addOnFailureListener { cont.resumeWithException(it) }
    }

    /** Decoder PCM (any rate, any channels, 16-bit) → 16 kHz mono 16-bit, what Vosk's small models expect. */
    private class Resampler {
        private var inRate = 48_000
        private var channels = 2
        private var pos = 0.0
        var originMs = 0L
        var empty = true
            private set

        fun setInput(format: MediaFormat) {
            inRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        }

        fun reset() {
            pos = 0.0
            empty = true
        }

        fun convert(buffer: ByteBuffer, offset: Int, size: Int): ByteArray {
            empty = false
            val shorts = buffer.duplicate().apply { position(offset); limit(offset + size) }.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val frames = shorts.remaining() / channels
            val mono = FloatArray(frames) { f ->
                var sum = 0f
                for (ch in 0 until channels) sum += shorts.get(f * channels + ch)
                sum / channels
            }
            val step = inRate.toDouble() / RATE
            val out = ByteBuffer.allocate(((frames / step) + 2).toInt() * 2).order(ByteOrder.LITTLE_ENDIAN)
            while (pos < frames - 1) {
                val i = pos.toInt()
                val t = (pos - i).toFloat()
                val v = mono[i] * (1 - t) + mono[i + 1] * t
                out.putShort(v.toInt().coerceIn(-32768, 32767).toShort())
                pos += step
            }
            pos -= frames
            return out.array().copyOf(out.position())
        }
    }
}
