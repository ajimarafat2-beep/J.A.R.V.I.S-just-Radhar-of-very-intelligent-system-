package com.example.ai

import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Direct Gemini API client (Google AI Studio / Generative Language API).
 *
 * Jarvis is a personal agent — like STONIC runs on the Gemini and Claude APIs,
 * our Jarvis runs on the user's own API keys: Gemini API first, then Claude,
 * then ChatGPT. This client talks straight to the Gemini API with the key the
 * user enters in Settings (Multi-AI keys), so chat keeps working even when
 * the built-in Firebase AI path fails (for example an App Check token error).
 * The key stays on the phone and is sent only to Google's API.
 */

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String = ""
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "maxOutputTokens") val maxOutputTokens: Int = 1024
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig()
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
    val candidates: List<GeminiCandidate> = emptyList()
)

interface GeminiService {
    @POST("v1beta/models/gemini-2.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiGenerateRequest
    ): GeminiGenerateResponse
}

class GeminiApiClient {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private val service: GeminiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GeminiService::class.java)
    }

    /**
     * Asks the Gemini API one question. Returns the answer text, or null when
     * no key is set or the request fails (the caller then tries the next AI).
     */
    suspend fun chat(prompt: String, apiKey: String?): String? = withContext(Dispatchers.IO) {
        if (apiKey.isNullOrBlank()) return@withContext null
        runCatching {
            val response = service.generateContent(
                apiKey = apiKey.trim(),
                request = GeminiGenerateRequest(
                    contents = listOf(GeminiContent(parts = listOf(GeminiPart(prompt))))
                )
            )
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?.takeIf { it.isNotEmpty() }
        }.onFailure { e ->
            Log.w(TAG, "Gemini API request failed", e)
        }.getOrNull()
    }

    companion object {
        private const val TAG = "GeminiApiClient"
    }
}
