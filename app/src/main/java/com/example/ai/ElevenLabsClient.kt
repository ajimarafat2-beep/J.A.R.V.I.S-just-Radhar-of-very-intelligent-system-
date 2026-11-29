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
 * P3-9 — ElevenLabs voice (K1: Starter ~$6/month, free tier ~10 min/month).
 *
 * Text-to-speech ONLY, with a voice id Sir already owns on his own
 * ElevenLabs account — his own Jarvis voice. There is NO voice-cloning
 * endpoint here, and no one else's voice is ever cloned (white-hat rule,
 * and ElevenLabs' own rules forbid it).
 *
 * The API key comes only from `settings.elevenLabsApiKey` (Slice C adds
 * the field) — it is never written in code or chat, and it is sent only
 * to api.elevenlabs.io.
 */
data class ElevenLabsVoice(
    val voiceId: String,
    val name: String,
    val description: String? = null
)

class ElevenLabsClient {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Speaks [text] with ElevenLabs and returns the MP3 audio bytes,
     * or null when the key / voice id is missing or the request fails.
     * [voiceId] must be Sir's own voice id from his ElevenLabs account.
     */
    suspend fun synthesize(text: String, apiKey: String, voiceId: String): ByteArray? =
        withContext(Dispatchers.IO) {
            val cleanText = text.trim()
            val cleanKey = apiKey.trim()
            val cleanVoiceId = voiceId.trim()
            if (cleanText.isEmpty() || cleanKey.isEmpty() || cleanVoiceId.isEmpty()) return@withContext null
            runCatching {
                val bodyJson = JSONObject().apply {
                    put("text", cleanText)
                    put("model_id", DEFAULT_MODEL)
                    put("voice_settings", JSONObject().apply {
                        put("stability", 0.5)
                        put("similarity_boost", 0.75)
                        put("style", 0.0)
                    })
                }.toString()
                val request = Request.Builder()
                    .url("$BASE_URL/text-to-speech/$cleanVoiceId")
                    .header("xi-api-key", cleanKey)
                    .header("Accept", "audio/mpeg")
                    .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "ElevenLabs TTS failed: HTTP ${response.code}")
                        return@withContext null
                    }
                    val bytes = response.body?.bytes()
                    bytes?.takeIf { it.isNotEmpty() }
                }
            }.onFailure { e ->
                Log.w(TAG, "ElevenLabs TTS request failed", e)
            }.getOrNull()
        }

    /** The voices on Sir's own ElevenLabs account, or empty on failure. */
    suspend fun listVoices(apiKey: String): List<ElevenLabsVoice> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) return@withContext emptyList()
            runCatching {
                val request = Request.Builder()
                    .url("$BASE_URL/voices")
                    .header("xi-api-key", cleanKey)
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "ElevenLabs voices failed: HTTP ${response.code}")
                        return@withContext emptyList()
                    }
                    val body = response.body?.string().orEmpty()
                    val voicesArr = JSONObject(body).optJSONArray("voices") ?: return@withContext emptyList()
                    buildList {
                        for (i in 0 until voicesArr.length()) {
                            val obj = voicesArr.optJSONObject(i) ?: continue
                            val id = obj.optString("voice_id").trim()
                            val name = obj.optString("name").trim()
                            if (id.isNotEmpty() && name.isNotEmpty()) {
                                add(
                                    ElevenLabsVoice(
                                        voiceId = id,
                                        name = name,
                                        description = obj.optString("description").takeIf { it.isNotBlank() }
                                    )
                                )
                            }
                        }
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "ElevenLabs voices request failed", e)
            }.getOrDefault(emptyList())
        }

    companion object {
        private const val TAG = "ElevenLabsClient"
        private const val BASE_URL = "https://api.elevenlabs.io/v1"

        /** Multilingual model — speaks Bengali, Hindi and English naturally. */
        const val DEFAULT_MODEL = "eleven_multilingual_v2"
    }
}
