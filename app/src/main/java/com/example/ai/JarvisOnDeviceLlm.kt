package com.example.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * On-device LLM manager (M50): download / storage / status only.
 *
 * NO inference is implemented here — there is no llama.cpp (or any other
 * on-device inference engine) bundled in the app yet, so a downloaded model
 * cannot answer chat on-device. The UI must say so honestly; chat keeps
 * using the cloud brain until an inference engine lands (next update).
 */
class JarvisOnDeviceLlm(context: Context) {

    private val appContext = context.applicationContext
    private val modelsDir = File(appContext.filesDir, "llm_models")

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    data class LlmModel(
        val name: String,
        val sizeGb: Double,
        val url: String,
        val fileName: String
    )

    /**
     * NOTE: the Hugging Face URLs below must be verified before download
     * (repo / file names change). [downloadModel] HEAD-checks the URL first
     * and refuses to download when it does not answer 2xx.
     */
    fun availableModels(): List<LlmModel> = listOf(
        LlmModel(
            name = "Qwen2.5-3B-Instruct Q4_K_M",
            sizeGb = 1.9,
            url = "https://huggingface.co/bartowski/Qwen2.5-3B-Instruct-GGUF/resolve/main/Qwen2.5-3B-Instruct-Q4_K_M.gguf",
            fileName = "Qwen2.5-3B-Instruct-Q4_K_M.gguf"
        ),
        LlmModel(
            name = "Llama-3.2-1B-Instruct Q4_K_M",
            sizeGb = 0.8,
            url = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            fileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf"
        ),
        LlmModel(
            name = "Gemma-3-4B-it Q4_K_M",
            sizeGb = 2.6,
            url = "https://huggingface.co/bartowski/gemma-3-4b-it-GGUF/resolve/main/gemma-3-4b-it-Q4_K_M.gguf",
            fileName = "gemma-3-4b-it-Q4_K_M.gguf"
        )
    )

    /** Downloaded *.gguf files in filesDir/llm_models, or emptyList if the dir is missing. */
    fun downloadedModels(): List<File> {
        if (!modelsDir.isDirectory) return emptyList()
        return modelsDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".gguf", ignoreCase = true) }
            ?.sortedBy { it.name }
            ?: emptyList()
    }

    /**
     * Downloads [model] to filesDir/llm_models/[LlmModel.fileName], reporting
     * 0..100 progress. HEAD-checks the URL first and returns false on a
     * non-2xx answer. Deletes the partial file on any failure. Returns true
     * only when the full file was written.
     */
    suspend fun downloadModel(model: LlmModel, onProgress: (Int) -> Unit): Boolean =
        withContext(Dispatchers.IO) {
            // 1. HEAD-check the URL first — never download a dead / moved link.
            val headOk = runCatching {
                val head = Request.Builder().url(model.url).head().build()
                client.newCall(head).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (!headOk) return@withContext false

            if (!modelsDir.isDirectory && !modelsDir.mkdirs()) return@withContext false
            val target = File(modelsDir, model.fileName)
            val temp = File(modelsDir, model.fileName + ".part")
            try {
                val request = Request.Builder().url(model.url).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext false
                    val body = response.body ?: return@withContext false
                    val total = body.contentLength()
                    var downloaded = 0L
                    var lastPercent = -1
                    body.byteStream().use { input ->
                        FileOutputStream(temp).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (total > 0) {
                                    val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                                    if (percent != lastPercent) {
                                        lastPercent = percent
                                        onProgress(percent)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }
                if (!temp.renameTo(target)) {
                    // Fallback if rename across the same dir somehow fails.
                    runCatching { temp.copyTo(target, overwrite = true) }.getOrDefault(false)
                    temp.delete()
                }
                onProgress(100)
                target.isFile && target.length() > 0
            } catch (_: Exception) {
                temp.delete()
                false
            }
        }

    fun modelStatus(): String {
        val downloaded = downloadedModels()
        if (downloaded.isEmpty()) return "No model downloaded yet."
        val names = downloaded.joinToString(", ") { it.name }
        return "Model ready — on-device inference engine pending (next update).\nDownloaded: $names"
    }

    /** Deletes a downloaded model by file name. Rejects path tricks. Returns true on success. */
    fun deleteModel(fileName: String): Boolean {
        if (fileName.isBlank() || fileName.contains('/') || fileName.contains('\\') ||
            fileName.contains("..")
        ) return false
        val file = File(modelsDir, fileName)
        return runCatching { file.isFile && file.delete() }.getOrDefault(false)
    }
}
