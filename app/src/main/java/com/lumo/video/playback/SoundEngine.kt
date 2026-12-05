package com.lumo.video.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Virtualizer
import com.lumo.video.data.Settings

/**
 * Bass boost and virtual surround from the Equalizer screen, attached to the audio session VLC
 * plays into (the equalizer itself is VLC's own). Device-dependent, so each fails quietly.
 */
class SoundEngine(private val sessionId: Int) {

    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var night: DynamicsProcessing? = null

    fun apply(s: Settings) {
        if (s.bassBoost > 0f) {
            if (bassBoost == null) bassBoost = runCatching { BassBoost(1000, sessionId) }.getOrNull()
            bassBoost?.let { bb ->
                runCatching {
                    if (bb.strengthSupported) bb.setStrength((s.bassBoost * 1000).toInt().coerceIn(0, 1000).toShort())
                    bb.enabled = true
                }
            }
        } else {
            runCatching { bassBoost?.enabled = false }
        }

        if (s.nightMode) {
            if (night == null) night = runCatching { nightProcessor() }.getOrNull()
            runCatching { night?.enabled = true }
        } else {
            runCatching { night?.enabled = false }
        }

        if (s.surround) {
            if (virtualizer == null) virtualizer = runCatching { Virtualizer(1000, sessionId) }.getOrNull()
            virtualizer?.let { v ->
                runCatching {
                    if (v.strengthSupported) v.setStrength(800)
                    v.enabled = true
                }
            }
        } else {
            runCatching { virtualizer?.enabled = false }
        }
    }

    /**
     * One-band compressor + limiter: loud peaks are pulled down hard, then everything is lifted, so
     * dialogue gets louder relative to effects. Priority 1000 beats the phone's own sound processing
     * (MIUI attaches one of these to every session).
     */
    private fun nightProcessor(): DynamicsProcessing {
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, 2,
            false, 0, true, 1, false, 0, true,
        ).build()
        val dp = DynamicsProcessing(1000, sessionId, config)
        dp.setMbcBandAllChannelsTo(0, DynamicsProcessing.MbcBand(true, 20_000f, 3f, 80f, 4f, -32f, 6f, -90f, 1f, 0f, 9f))
        dp.setLimiterAllChannelsTo(DynamicsProcessing.Limiter(true, true, 0, 1f, 60f, 10f, -3f, 0f))
        return dp
    }
}
