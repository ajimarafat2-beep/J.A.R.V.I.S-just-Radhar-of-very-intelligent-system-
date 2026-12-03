package com.example.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fish Audio text-to-speech.
 *
 * The API key and voice/model ID come only from Jarvis Settings, where Sir
 * enters his own values. No key, voice clone, or movie audio sample is
 * bundled with the app. A blank voice ID uses Fish Audio's default voice;
 * entering a Discovery voice ID makes Jarvis use that selected voice.
 */
class FishAudioClient {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    suspend fun synthesize(
        text: String,
        apiKey: String,
        voiceId: String,
        model: String,
        languageTag: String?,
        speechRate: Float
    ): ByteArray? = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        val cleanKey = apiKey.trim()
        val cleanVoiceId = voiceId.trim()
        val cleanModel = model.trim().ifBlank { DEFAULT_MODEL }
        if (cleanText.isEmpty() || cleanKey.isEmpty()) return@withContext null

        runCatching {
            val bodyJson = JSONObject().apply {
                put("text", cleanText)
                if (cleanVoiceId.isNotEmpty()) put("reference_id", cleanVoiceId)
                put("format", "mp3")
                put("mp3_bitrate", 128)
                put("latency", "normal")
                if (!languageTag.isNullOrBlank()) put("language", languageTag)
                put(
                    "prosody",
                    JSONObject().apply {
                        put("speed", speechRate.coerceIn(0.5f, 2.0f).toDouble())
                    }
                )
            }.toString()

            val request = Request.Builder()
                .url(TTS_URL)
                .header("Authorization", "Bearer $cleanKey")
                .header("model", cleanModel)
                .header("Accept", "audio/mpeg")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Fish Audio TTS failed: HTTP ${response.code}")
                    return@withContext null
                }
                response.body?.bytes()?.takeIf { it.isNotEmpty() }
            }
        }.onFailure { error ->
            Log.w(TAG, "Fish Audio TTS request failed", error)
        }.getOrNull()
    }

    companion object {
        private const val TAG = "FishAudioClient"
        private const val TTS_URL = "https://api.fish.audio/v1/tts"

        /** Free testing model; Sir can change it in Settings if Fish Audio retires it. */
        const val DEFAULT_MODEL = "s3-pro-free"
    }
}
