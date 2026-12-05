package com.lumo.video.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.provider.MediaStore
import java.io.File
import java.nio.ByteBuffer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Progress of a "save as audio", for a small status chip. null = nothing running. */
data class AudioExportState(val title: String, val progress: Float, val done: Boolean = false, val error: String? = null)

/**
 * "Video to audio": saves a video's soundtrack to Music/Lumo as .m4a. AAC sound (most phone and web
 * videos) is copied as-is, which is instant and lossless; anything else (AC3, DTS, Opus…) is decoded
 * and re-encoded to AAC with Android's own codecs.
 */
object AudioExport {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<AudioExportState?>(null)
    val state: StateFlow<AudioExportState?> = _state

    fun start(context: Context, uri: Uri, title: String) {
        if (_state.value?.let { !it.done && it.error == null } == true) return
        val app = context.applicationContext
        _state.value = AudioExportState(title, 0f)
        scope.launch {
            val tmp = File(app.cacheDir, "export.m4a")
            try {
                export(app, uri, tmp) { p -> _state.value = AudioExportState(title, p) }
                saveToMusic(app, tmp, title)
                _state.value = AudioExportState(title, 1f, done = true)
                MediaActions.changes.value++
            } catch (e: Throwable) {
                _state.value = AudioExportState(title, 0f, error = e.message ?: "Couldn't save the audio")
            } finally {
                tmp.delete()
            }
        }
    }

    fun dismiss() {
        _state.value = null
    }

    private fun export(context: Context, uri: Uri, out: File, onProgress: (Float) -> Unit) {
        val extractor = MediaExtractor()
        context.contentResolver.openFileDescriptor(uri, "r")!!.use { pfd ->
            extractor.setDataSource(pfd.fileDescriptor)
            val track = (0 until extractor.trackCount).firstOrNull { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
                ?: error("This video has no sound")
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
            val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            try {
                if (format.getString(MediaFormat.KEY_MIME) == MediaFormat.MIMETYPE_AUDIO_AAC) {
                    remux(extractor, format, muxer, durationUs, onProgress)
                } else {
                    transcode(extractor, format, muxer, durationUs, onProgress)
                }
            } finally {
                runCatching { muxer.stop() }
                muxer.release()
                extractor.release()
            }
        }
    }

    private fun remux(extractor: MediaExtractor, format: MediaFormat, muxer: MediaMuxer, durationUs: Long, onProgress: (Float) -> Unit) {
        val outTrack = muxer.addTrack(format)
        muxer.start()
        val buffer = ByteBuffer.allocate(1 shl 20)
        val info = MediaCodec.BufferInfo()
        while (true) {
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            info.set(0, size, extractor.sampleTime, if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
            muxer.writeSampleData(outTrack, buffer, info)
            if (durationUs > 0) onProgress((extractor.sampleTime.toFloat() / durationUs).coerceIn(0f, 1f))
            extractor.advance()
        }
    }

    /** Decode to PCM, re-encode to AAC. The encoder is made once the decoder reports its real output format. */
    private fun transcode(extractor: MediaExtractor, inFormat: MediaFormat, muxer: MediaMuxer, durationUs: Long, onProgress: (Float) -> Unit) {
        val decoder = MediaCodec.createDecoderByType(inFormat.getString(MediaFormat.KEY_MIME)!!)
        decoder.configure(inFormat, null, null, 0)
        decoder.start()
        var encoder: MediaCodec? = null
        var outTrack = -1
        var pcmBytes = 0L
        var sampleRate = 0
        var channels = 0
        var inputDone = false
        var decodeDone = false
        var encodeDone = false
        val info = MediaCodec.BufferInfo()
        val encInfo = MediaCodec.BufferInfo()
        val pending = java.util.ArrayDeque<ByteArray>()
        try {
            while (!encodeDone) {
                if (!inputDone) {
                    val i = decoder.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val buf = decoder.getInputBuffer(i)!!
                        val size = extractor.readSampleData(buf, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(i, 0, size, extractor.sampleTime, 0)
                            if (durationUs > 0) onProgress((extractor.sampleTime.toFloat() / durationUs).coerceIn(0f, 0.99f))
                            extractor.advance()
                        }
                    }
                }
                if (!decodeDone) {
                    val o = decoder.dequeueOutputBuffer(info, 10_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val f = decoder.outputFormat
                        sampleRate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        val encFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
                            setInteger(MediaFormat.KEY_BIT_RATE, if (channels > 2) 384_000 else 192_000)
                            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1 shl 16)
                        }
                        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also {
                            it.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                            it.start()
                        }
                    } else if (o >= 0) {
                        if (info.size > 0) {
                            val chunk = ByteArray(info.size)
                            decoder.getOutputBuffer(o)!!.apply { position(info.offset); get(chunk) }
                            pending.add(chunk)
                        }
                        decoder.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) decodeDone = true
                    }
                }
                val enc = encoder ?: continue
                // Feed PCM into the encoder, splitting chunks to fit its buffers.
                while (pending.isNotEmpty() || (decodeDone && pcmBytes >= 0)) {
                    val i = enc.dequeueInputBuffer(0)
                    if (i < 0) break
                    val buf = enc.getInputBuffer(i)!!
                    val ptsUs = pcmBytes * 1_000_000L / (2L * channels * sampleRate)
                    if (pending.isEmpty()) {
                        enc.queueInputBuffer(i, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        pcmBytes = -1 // end sent
                        break
                    }
                    val chunk = pending.peek()!!
                    val n = minOf(chunk.size, buf.capacity())
                    buf.clear()
                    buf.put(chunk, 0, n)
                    enc.queueInputBuffer(i, 0, n, ptsUs, 0)
                    pcmBytes += n
                    if (n == chunk.size) pending.poll() else pending.poll().also { pending.addFirst(chunk.copyOfRange(n, chunk.size)) }
                }
                while (true) {
                    val o = enc.dequeueOutputBuffer(encInfo, 0)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        outTrack = muxer.addTrack(enc.outputFormat)
                        muxer.start()
                    } else if (o >= 0) {
                        if (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) encInfo.size = 0
                        if (encInfo.size > 0 && outTrack >= 0) muxer.writeSampleData(outTrack, enc.getOutputBuffer(o)!!, encInfo)
                        enc.releaseOutputBuffer(o, false)
                        if (encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            encodeDone = true
                            break
                        }
                    } else {
                        break
                    }
                }
            }
        } finally {
            runCatching { decoder.stop() }
            decoder.release()
            encoder?.let { runCatching { it.stop() }; it.release() }
        }
    }

    private fun saveToMusic(context: Context, file: File, title: String) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, title.replace(Regex("[\\\\/:*?\"<>|]"), "_") + ".m4a")
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/mp4")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Music/Lumo")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: error("Couldn't save to Music")
        try {
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}
