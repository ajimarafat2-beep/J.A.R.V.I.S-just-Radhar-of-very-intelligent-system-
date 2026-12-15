package com.example.crypto

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class AiProviderOption(val id: String, val displayName: String) {
    AUTO_FIREBASE("auto_firebase", "Firebase AI Logic (Default • No Key Needed)"),
    GEMINI_BYOK("gemini_byok", "Gemini API (BYOK)"),
    OPENAI("openai", "OpenAI GPT (BYOK)"),
    CLAUDE("claude", "Anthropic Claude (BYOK)"),
    GROQ("groq", "Groq Llama/Mixtral (BYOK)")
}

enum class TtsProviderOption(val id: String, val displayName: String) {
    ANDROID_NATIVE("android", "Android Neural/System TTS (Offline Ready)"),
    FISH_AUDIO("fish_audio", "Fish Audio S1 (BYOK)"),
    ELEVENLABS("elevenlabs", "ElevenLabs Voice (BYOK)")
}

/**
 * Hardware-backed Android Keystore (AES-256-GCM) encrypted preferences wrapper for
 * sensitive BYOK AI keys, license verification hashes, App Lock PIN hashes, and persona prefs.
 * Compatible with Android 8.0 (API 26) through Android 16 (API 36), with safe fallback
 * when running under local JVM unit tests (Robolectric).
 */
class JarvisSecurePrefs(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun putEncryptedString(key: String, plainText: String) {
        val clean = plainText.trim()
        if (clean.isEmpty()) {
            prefs.edit().remove(key).apply()
            return
        }
        val encoded = encryptValue(clean)
        prefs.edit().putString(key, encoded).apply()
    }

    fun getEncryptedString(key: String): String {
        val stored = prefs.getString(key, null) ?: return ""
        return decryptValue(stored)
    }

    fun putPlainString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getPlainString(key: String, default: String = ""): String {
        return prefs.getString(key, default) ?: default
    }

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean {
        return prefs.getBoolean(key, default)
    }

    fun putFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).apply()
    }

    fun getFloat(key: String, default: Float = 0.5f): Float {
        return prefs.getFloat(key, default)
    }

    fun setByokKey(provider: AiProviderOption, apiKey: String) {
        putEncryptedString("byok_${provider.id}", apiKey)
    }

    fun getByokKey(provider: AiProviderOption): String {
        return getEncryptedString("byok_${provider.id}")
    }

    fun setTtsByokKey(provider: TtsProviderOption, apiKey: String) {
        putEncryptedString("tts_byok_${provider.id}", apiKey)
    }

    fun getTtsByokKey(provider: TtsProviderOption): String {
        return getEncryptedString("tts_byok_${provider.id}")
    }

    fun getActiveAiProvider(): AiProviderOption {
        val raw = getPlainString(KEY_ACTIVE_AI_PROVIDER, AiProviderOption.AUTO_FIREBASE.id)
        return AiProviderOption.entries.firstOrNull { it.id == raw } ?: AiProviderOption.AUTO_FIREBASE
    }

    fun setActiveAiProvider(option: AiProviderOption) {
        putPlainString(KEY_ACTIVE_AI_PROVIDER, option.id)
    }

    fun getActiveTtsProvider(): TtsProviderOption {
        val raw = getPlainString(KEY_ACTIVE_TTS_PROVIDER, TtsProviderOption.ANDROID_NATIVE.id)
        return TtsProviderOption.entries.firstOrNull { it.id == raw } ?: TtsProviderOption.ANDROID_NATIVE
    }

    fun setActiveTtsProvider(option: TtsProviderOption) {
        putPlainString(KEY_ACTIVE_TTS_PROVIDER, option.id)
    }

    fun setAppPin(pin: String) {
        val trimmed = pin.trim()
        if (trimmed.length < 4) return
        putEncryptedString(KEY_PIN_HASH, sha256Hex(trimmed, salt = "jarvis_pin_v1"))
        putBoolean(KEY_APP_LOCK_ENABLED, true)
    }

    fun verifyAppPin(candidatePin: String): Boolean {
        val savedHash = getEncryptedString(KEY_PIN_HASH)
        if (savedHash.isBlank()) return false
        return savedHash == sha256Hex(candidatePin.trim(), salt = "jarvis_pin_v1")
    }

    fun hasAppPinConfigured(): Boolean = getEncryptedString(KEY_PIN_HASH).isNotBlank()

    fun isAppLockFlagFast(): Boolean = getBoolean(KEY_APP_LOCK_ENABLED, false)

    fun isAppLockEnabled(): Boolean = getBoolean(KEY_APP_LOCK_ENABLED, false) && hasAppPinConfigured()

    fun setAppLockEnabled(enabled: Boolean) {
        putBoolean(KEY_APP_LOCK_ENABLED, enabled && hasAppPinConfigured())
    }

    fun clearAppPin() {
        prefs.edit().remove(KEY_PIN_HASH).putBoolean(KEY_APP_LOCK_ENABLED, false).apply()
    }

    private fun encryptValue(plain: String): String {
        val secretKey = getOrCreateKeystoreKey()
        if (secretKey != null) {
            runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                val iv = cipher.iv
                val encrypted = cipher.doFinal(plain.toByteArray(StandardCharsets.UTF_8))
                val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
                val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
                return "GCM:$ivB64:$dataB64"
            }
        }
        // Fallback encoding for Robolectric / non-Keystore JVM test harnesses
        val fallbackB64 = Base64.encodeToString(plain.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        return "RAW:$fallbackB64"
    }

    private fun decryptValue(stored: String): String {
        if (stored.startsWith("RAW:")) {
            return runCatching {
                String(Base64.decode(stored.removePrefix("RAW:"), Base64.NO_WRAP), StandardCharsets.UTF_8)
            }.getOrDefault("")
        }
        if (stored.startsWith("GCM:")) {
            val parts = stored.split(":")
            if (parts.size == 3) {
                val secretKey = getOrCreateKeystoreKey() ?: return ""
                return runCatching {
                    val iv = Base64.decode(parts[1], Base64.NO_WRAP)
                    val data = Base64.decode(parts[2], Base64.NO_WRAP)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                    String(cipher.doFinal(data), StandardCharsets.UTF_8)
                }.getOrDefault("")
            }
        }
        return ""
    }

    private fun getOrCreateKeystoreKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "jarvis_secure_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "jarvis_aes256_master_key"

        const val KEY_ACTIVE_AI_PROVIDER = "active_ai_provider"
        const val KEY_ACTIVE_TTS_PROVIDER = "active_tts_provider"
        const val KEY_PIN_HASH = "app_lock_pin_hash"
        const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"

        fun sha256Hex(input: String, salt: String = "jarvis_license_v1"): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("$salt:$input".toByteArray(StandardCharsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
