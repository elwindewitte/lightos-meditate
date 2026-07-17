package com.thelightphone.meditate.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes and plays short meditation tones with [AudioTrack].
 *
 * The Light SDK guardrail blocks `Context`, so bundled `res/raw`/`assets` sound files
 * cannot be opened at runtime. `android.media.AudioTrack` needs no `Context`, so every
 * sound here is generated as in-memory PCM. All buffers are pre-computed once (lazy) and
 * a fresh short-lived track plays each one; nothing loops, keeping this cheap and safe.
 */
class ToneEngine {

    private val sampleRate = 44_100
    @Volatile private var current: AudioTrack? = null

    // A soft bell for session start / end and interval boundaries.
    private val chime: ShortArray by lazy { buildBell(fundamentalHz = 528.0, durationSec = 1.8) }

    // Breath cues: a gentle rising tone for inhale, a lower falling tone for exhale.
    private val inhaleCue: ShortArray by lazy { buildGlide(fromHz = 330.0, toHz = 494.0, durationSec = 0.55) }
    private val exhaleCue: ShortArray by lazy { buildGlide(fromHz = 494.0, toHz = 294.0, durationSec = 0.65) }

    fun playChime() = play(chime)
    fun playInhaleCue() = play(inhaleCue)
    fun playExhaleCue() = play(exhaleCue)

    private fun play(samples: ShortArray) {
        stopCurrent()
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        current = track
    }

    private fun stopCurrent() {
        current?.let { track ->
            try {
                track.stop()
            } catch (_: IllegalStateException) {
                // already stopped / uninitialized — nothing to do
            }
            track.release()
        }
        current = null
    }

    /** Stops any playing tone and frees native resources. Call from the VM lifecycle. */
    fun release() = stopCurrent()

    // --- synthesis ---------------------------------------------------------------------

    /** A struck-bell timbre: a few inharmonic partials, each with its own exponential decay. */
    private fun buildBell(fundamentalHz: Double, durationSec: Double): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        val out = ShortArray(n)
        val partials = doubleArrayOf(1.0, 2.0, 2.76, 5.40)
        val gains = doubleArrayOf(1.0, 0.55, 0.28, 0.13)
        val decays = doubleArrayOf(2.6, 4.0, 5.5, 7.5)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var s = 0.0
            for (p in partials.indices) {
                s += gains[p] * exp(-decays[p] * t) * sin(2 * PI * fundamentalHz * partials[p] * t)
            }
            val attack = (t / 0.008).coerceAtMost(1.0) // brief fade-in to avoid a click
            out[i] = toPcm16(s * attack * 0.28)
        }
        return out
    }

    /** A pure tone that glides in pitch, with a sine window so it fades in and out softly. */
    private fun buildGlide(fromHz: Double, toHz: Double, durationSec: Double): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val frac = i.toDouble() / n
            val freq = fromHz + (toHz - fromHz) * frac
            phase += 2 * PI * freq / sampleRate
            val window = sin(PI * frac) // 0 -> 1 -> 0
            out[i] = toPcm16(sin(phase) * window * 0.24)
        }
        return out
    }

    private fun toPcm16(sample: Double): Short {
        val scaled = (sample * Short.MAX_VALUE).toInt()
        return scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}
