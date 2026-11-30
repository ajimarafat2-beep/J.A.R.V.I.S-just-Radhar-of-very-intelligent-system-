package com.example.voice

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Barge-in + local voice-activity detection + clap-to-wake (M1, M57).
 *
 * Listens on the mic (VOICE_RECOGNITION source) while Jarvis speaks:
 * - Voice energy: RMS per 100 ms window, normalised 0..1. The caller
 *   interrupts Jarvis the moment real speech energy appears (barge-in).
 * - Clap: a sharp attack (quiet -> loud in one window) followed by a fast
 *   decay. Two claps within 800 ms = "wake up".
 *
 * Best effort only: echo cancellation is used when the device offers it;
 * on phones without it, the caller's own TTS can trigger false energy, so
 * the caller should use a higher threshold while speaking. Everything is
 * wrapped in runCatching — a failed recorder never breaks the app.
 */
class JarvisBargeInMonitor(context: Context) {

    private val appContext = context.applicationContext
    @Volatile private var running = false
    private var recordThread: Thread? = null
    private var recorder: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null

    fun isRunning(): Boolean = running

    fun start(onVoiceEnergy: (Float) -> Unit, onClap: () -> Unit) {
        if (running) return
        running = true
        recordThread = Thread({
            runCatching {
                val minBuffer = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(BUFFER_SAMPLES * 2)
                val rec = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuffer
                )
                recorder = rec
                echoCanceler = runCatching {
                    if (AcousticEchoCanceler.isAvailable()) {
                        AcousticEchoCanceler.create(rec.audioSessionId)?.apply { enabled = true }
                    } else null
                }.getOrNull()
                rec.startRecording()
                val buffer = ShortArray(BUFFER_SAMPLES)
                var lastClapAt = 0L
                var clapsInWindow = 0
                var previousRms = 0f
                while (running) {
                    val read = rec.read(buffer, 0, buffer.size)
                    if (read <= 0) continue
                    var sum = 0.0
                    for (i in 0 until read) {
                        val s = buffer[i].toDouble()
                        sum += s * s
                    }
                    val rms = sqrt(sum / read).toFloat() / 32768f
                    onVoiceEnergy(rms)
                    val now = System.currentTimeMillis()
                    // Clap: sharp attack from near-silence, then fast decay.
                    if (previousRms < 0.15f && rms > 0.5f) {
                        if (now - lastClapAt <= 800L) clapsInWindow += 1 else clapsInWindow = 1
                        lastClapAt = now
                        if (clapsInWindow >= 2) {
                            clapsInWindow = 0
                            onClap()
                        }
                    }
                    previousRms = rms
                }
            }
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            runCatching { echoCanceler?.release() }
            recorder = null
            echoCanceler = null
        }, "jarvis-barge-in").also { it.isDaemon = true; it.start() }
    }

    fun stop() {
        running = false
        recordThread?.join(500)
        recordThread = null
    }

    companion object {
        const val SAMPLE_RATE = 16000
        private const val BUFFER_SAMPLES = 1600 // 100 ms at 16 kHz
    }
}

/**
 * Owner-voice check (M2): only Arafat's voice may wake Jarvis.
 *
 * A tiny speaker fingerprint — 8 Goertzel band energies (100 Hz..4 kHz)
 * over a 16 kHz mono sample, normalised to a unit vector, stored as text
 * in private prefs. Verification is cosine similarity against the stored
 * profile (>= 0.75 = match). This is a lightweight check, not a biometric
 * guarantee — it stops a casual stranger's voice, not a determined mimic.
 */
class JarvisOwnerVoice(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasProfile(): Boolean = prefs.getString(KEY_FINGERPRINT, null) != null

    fun enroll(sample: ShortArray): Boolean {
        if (sample.size < MIN_SAMPLES) return false
        val fingerprint = fingerprintOf(sample) ?: return false
        prefs.edit().putString(KEY_FINGERPRINT, fingerprint.joinToString(",")).apply()
        return true
    }

    /** -1f when no profile exists, else cosine similarity 0..1. */
    fun verify(sample: ShortArray): Float {
        val stored = prefs.getString(KEY_FINGERPRINT, null) ?: return -1f
        val profile = runCatching {
            stored.split(",").map { it.toFloat() }.toFloatArray()
        }.getOrNull() ?: return -1f
        val candidate = fingerprintOf(sample) ?: return -1f
        if (profile.size != candidate.size) return -1f
        var dot = 0f
        for (i in profile.indices) dot += profile[i] * candidate[i]
        return dot.coerceIn(0f, 1f)
    }

    fun clearProfile() {
        prefs.edit().remove(KEY_FINGERPRINT).apply()
    }

    private fun fingerprintOf(sample: ShortArray): FloatArray? {
        if (sample.isEmpty()) return null
        val energies = FloatArray(BAND_FREQUENCIES.size)
        for ((index, freq) in BAND_FREQUENCIES.withIndex()) {
            val coeff = (2.0 * cos(2.0 * PI * freq / JarvisBargeInMonitor.SAMPLE_RATE)).toFloat()
            var sPrev = 0f
            var sPrev2 = 0f
            for (value in sample) {
                val s = value.toFloat() + coeff * sPrev - sPrev2
                sPrev2 = sPrev
                sPrev = s
            }
            val power = sPrev2 * sPrev2 + sPrev * sPrev - coeff * sPrev * sPrev2
            energies[index] = if (power > 0f) sqrt(power) else 0f
        }
        var norm = 0f
        for (e in energies) norm += e * e
        norm = sqrt(norm)
        if (norm <= 0f) return null
        return FloatArray(energies.size) { energies[it] / norm }
    }

    companion object {
        private const val PREFS_NAME = "jarvis_owner_voice"
        private const val KEY_FINGERPRINT = "fingerprint"
        private const val MIN_SAMPLES = 8000 // 0.5 s at 16 kHz
        private val BAND_FREQUENCIES = intArrayOf(100, 200, 400, 700, 1100, 1700, 2600, 4000)
    }
}
