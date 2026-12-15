package com.example.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.crypto.AiProviderOption
import com.example.crypto.JarvisSecurePrefs
import com.example.crypto.TtsProviderOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Optional BYOK (Bring Your Own Key) Multi-AI & Neural TTS HTTP client.
 * Reads encrypted keys from [JarvisSecurePrefs] (Android Keystore AES-256-GCM).
 * Primary AI runs zero-key via Firebase AI Logic; this client activates only when the user
 * chooses a BYOK provider and saves a key in Settings.
 */
object ByokMultiAiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun generateChatCompletion(
        provider: AiProviderOption,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("${provider.displayName} API key is not configured."))
        }
        try {
            when (provider) {
                AiProviderOption.OPENAI -> callOpenAiCompatible(
                    url = "https://api.openai.com/v1/chat/completions",
                    model = "gpt-4o-mini",
                    apiKey = apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt
                )
                AiProviderOption.GROQ -> callOpenAiCompatible(
                    url = "https://api.groq.com/openai/v1/chat/completions",
                    model = "llama-3.3-70b-versatile",
                    apiKey = apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt
                )
                AiProviderOption.CLAUDE -> callAnthropicClaude(
                    apiKey = apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt
                )
                AiProviderOption.GEMINI_BYOK -> callGeminiDirectRest(
                    apiKey = apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt
                )
                AiProviderOption.AUTO_FIREBASE -> Result.failure(IllegalStateException("Handled by Firebase.ai"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun callOpenAiCompatible(
        url: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> {
        val bodyJson = JSONObject().apply {
            put("model", model)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                }
            )
            put("temperature", 0.5)
        }
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException("HTTP ${resp.code}: ${raw.take(180)}"))
            }
            val parsed = JSONObject(raw)
            val content = parsed.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
            return if (!content.isNullOrBlank()) Result.success(content)
            else Result.failure(IllegalStateException("Empty response from $model"))
        }
    }

    private fun callAnthropicClaude(
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> {
        val bodyJson = JSONObject().apply {
            put("model", "claude-3-5-sonnet-latest")
            put("max_tokens", 1024)
            put("system", systemPrompt)
            put(
                "messages",
                JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt))
            )
        }
        val req = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException("Claude HTTP ${resp.code}: ${raw.take(180)}"))
            }
            val arr = JSONObject(raw).optJSONArray("content")
            val text = arr?.optJSONObject(0)?.optString("text")?.trim()
            return if (!text.isNullOrBlank()) Result.success(text)
            else Result.failure(IllegalStateException("Empty Claude response"))
        }
    }

    private fun callGeminiDirectRest(
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> {
        val bodyJson = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                )
            )
        }
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException("Gemini BYOK HTTP ${resp.code}: ${raw.take(180)}"))
            }
            val text = JSONObject(raw)
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()
            return if (!text.isNullOrBlank()) Result.success(text)
            else Result.failure(IllegalStateException("Empty Gemini BYOK response"))
        }
    }

    suspend fun synthesizeExternalTtsFile(
        context: Context,
        provider: TtsProviderOption,
        text: String
    ): Result<File> = withContext(Dispatchers.IO) {
        val securePrefs = JarvisSecurePrefs(context)
        val key = securePrefs.getTtsByokKey(provider)
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No BYOK key saved for ${provider.displayName}"))
        }
        try {
            val request = when (provider) {
                TtsProviderOption.FISH_AUDIO -> {
                    val body = JSONObject().apply {
                        put("text", text.take(500))
                        put("format", "mp3")
                    }
                    Request.Builder()
                        .url("https://api.fish.audio/v1/tts")
                        .addHeader("Authorization", "Bearer $key")
                        .addHeader("Content-Type", "application/json")
                        .post(body.toString().toRequestBody(jsonMedia))
                        .build()
                }
                TtsProviderOption.ELEVENLABS -> {
                    val body = JSONObject().apply {
                        put("text", text.take(500))
                        put("model_id", "eleven_multilingual_v2")
                    }
                    Request.Builder()
                        .url("https://api.elevenlabs.io/v1/text-to-speech/pNInz6obpgDQGcFmaJgB")
                        .addHeader("xi-api-key", key)
                        .addHeader("Content-Type", "application/json")
                        .post(body.toString().toRequestBody(jsonMedia))
                        .build()
                }
                TtsProviderOption.ANDROID_NATIVE -> return@withContext Result.failure(IllegalStateException("Native TTS"))
            }

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("TTS HTTP ${resp.code}"))
                }
                val bytes = resp.body?.bytes() ?: return@withContext Result.failure(IllegalStateException("Empty audio"))
                val outFile = File(context.cacheDir, "jarvis_byok_tts_${System.currentTimeMillis()}.mp3")
                FileOutputStream(outFile).use { it.write(bytes) }
                Result.success(outFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun playAudioFile(file: File, onDone: () -> Unit): MediaPlayer? {
        return runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    runCatching { it.release() }
                    runCatching { file.delete() }
                    onDone()
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    onDone()
                    true
                }
                prepare()
                start()
            }
        }.getOrElse {
            onDone()
            null
        }
    }
}
