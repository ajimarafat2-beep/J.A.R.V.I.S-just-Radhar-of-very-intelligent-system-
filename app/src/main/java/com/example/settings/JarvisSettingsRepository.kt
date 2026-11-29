package com.example.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class AppLanguage(val displayName: String, val bcp47Tag: String) {
    ENGLISH("English", "en-US"),
    BENGALI("বাংলা (Bengali)", "bn-BD"),
    HINDI("हिंदी (Hindi)", "hi-IN"),
    AUTO("Auto-Detect (Default)", "en-US")
}

data class JarvisSettings(
    val language: AppLanguage = AppLanguage.AUTO,
    val wakeWord: String = "Jarvis",
    val wakeWordEnabled: Boolean = false,
    val addressName: String = "Sir",
    val liveVoiceChatEnabled: Boolean = true,
    val voiceReplyEnabled: Boolean = false,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val offlineIsolationMode: Boolean = false,
    val geminiApiKey: String = "",
    val openAiApiKey: String = "",
    val anthropicApiKey: String = "",
    val elevenLabsApiKey: String = "",
    val standingRules: String = "",
    val themeMode: String = "dark",
    val characterStyle: String = "orb",
    val morningBriefingEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockPin: String = ""
)

class JarvisSettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<JarvisSettings> = _settings.asStateFlow()

    // Cross-instance sync: MainActivity and the ViewModel each own a repository
    // instance over the same SharedPreferences file. A change written by one
    // instance must reach the other one's StateFlow, otherwise the settings
    // screen (which reads the ViewModel's copy) would show stale values.
    // SharedPreferences keeps listeners in a WeakHashMap, so the listener is
    // held as a field — a local would be garbage-collected and stop firing.
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = loadSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
    }

    private fun loadSettings(): JarvisSettings {
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.AUTO.name)
        val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.AUTO
        return JarvisSettings(
            language = lang,
            wakeWord = prefs.getString(KEY_WAKE_WORD, "Jarvis")
                ?.takeIf { it.isNotBlank() } ?: "Jarvis",
            wakeWordEnabled = prefs.getBoolean(KEY_WAKE_ENABLED, false),
            addressName = prefs.getString(KEY_ADDRESS_NAME, "Sir")
                ?.takeIf { it.isNotBlank() } ?: "Sir",
            liveVoiceChatEnabled = prefs.getBoolean(KEY_LIVE_VOICE, true),
            voiceReplyEnabled = prefs.getBoolean(KEY_VOICE_REPLY, false),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.6f, 1.6f),
            speechPitch = prefs.getFloat(KEY_SPEECH_PITCH, 1.0f).coerceIn(0.7f, 1.4f),
            offlineIsolationMode = prefs.getBoolean(KEY_OFFLINE_ISOLATION, false),
            geminiApiKey = prefs.getString(KEY_GEMINI_API_KEY, "") ?: "",
            openAiApiKey = prefs.getString(KEY_OPENAI_API_KEY, "") ?: "",
            anthropicApiKey = prefs.getString(KEY_ANTHROPIC_API_KEY, "") ?: "",
            elevenLabsApiKey = prefs.getString(KEY_ELEVENLABS_API_KEY, "") ?: "",
            standingRules = prefs.getString(KEY_STANDING_RULES, "") ?: "",
            themeMode = (prefs.getString(KEY_THEME_MODE, "dark") ?: "dark")
                .lowercase(Locale.US).takeIf { it in setOf("dark", "light", "auto") } ?: "dark",
            characterStyle = (prefs.getString(KEY_CHARACTER_STYLE, "orb") ?: "orb")
                .lowercase(Locale.US).takeIf { it in setOf("orb", "male", "female") } ?: "orb",
            morningBriefingEnabled = prefs.getBoolean(KEY_MORNING_BRIEFING, true),
            appLockEnabled = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false),
            appLockPin = prefs.getString(KEY_APP_LOCK_PIN, "") ?: ""
        )
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _settings.update { it.copy(language = language) }
    }

    fun setWakeWord(word: String) {
        val clean = word.trim().ifBlank { "Jarvis" }
        prefs.edit().putString(KEY_WAKE_WORD, clean).apply()
        _settings.update { it.copy(wakeWord = clean) }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WAKE_ENABLED, enabled).apply()
        _settings.update { it.copy(wakeWordEnabled = enabled) }
    }

    fun setAddressName(name: String) {
        val clean = name.trim().ifBlank { "Sir" }
        prefs.edit().putString(KEY_ADDRESS_NAME, clean).apply()
        _settings.update { it.copy(addressName = clean) }
    }

    fun setLiveVoiceChatEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIVE_VOICE, enabled).apply()
        _settings.update { it.copy(liveVoiceChatEnabled = enabled) }
    }

    fun setVoiceReplyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_REPLY, enabled).apply()
        _settings.update { it.copy(voiceReplyEnabled = enabled) }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.6f)
        prefs.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        _settings.update { it.copy(speechRate = clamped) }
    }

    fun setSpeechPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.7f, 1.4f)
        prefs.edit().putFloat(KEY_SPEECH_PITCH, clamped).apply()
        _settings.update { it.copy(speechPitch = clamped) }
    }

    fun setOfflineIsolationMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OFFLINE_ISOLATION, enabled).apply()
        _settings.update { it.copy(offlineIsolationMode = enabled) }
    }
    fun setGeminiApiKey(key: String) {
        val clean = key.trim()
        prefs.edit().putString(KEY_GEMINI_API_KEY, clean).apply()
        _settings.update { it.copy(geminiApiKey = clean) }
    }

    fun setOpenAiApiKey(key: String) {
        val clean = key.trim()
        prefs.edit().putString(KEY_OPENAI_API_KEY, clean).apply()
        _settings.update { it.copy(openAiApiKey = clean) }
    }

    fun setAnthropicApiKey(key: String) {
        val clean = key.trim()
        prefs.edit().putString(KEY_ANTHROPIC_API_KEY, clean).apply()
        _settings.update { it.copy(anthropicApiKey = clean) }
    }

    /** ElevenLabs voice key (P3-9 voice cloning / natural voice). Never hard-coded. */
    fun setElevenLabsApiKey(key: String) {
        val clean = key.trim()
        prefs.edit().putString(KEY_ELEVENLABS_API_KEY, clean).apply()
        _settings.update { it.copy(elevenLabsApiKey = clean) }
    }

    /** Standing rules the user spoke once (P1-6): always remembered, fed to the persona. */
    fun setStandingRules(rules: String) {
        val clean = rules.trim()
        prefs.edit().putString(KEY_STANDING_RULES, clean).apply()
        _settings.update { it.copy(standingRules = clean) }
    }

    /** "dark" (default) | "light" | "auto" (follows the system). */
    fun setThemeMode(mode: String) {
        val clean = mode.lowercase(Locale.US).takeIf { it in setOf("dark", "light", "auto") } ?: "dark"
        prefs.edit().putString(KEY_THEME_MODE, clean).apply()
        _settings.update { it.copy(themeMode = clean) }
    }

    /** Character shown for Jarvis (P2-5): "orb" | "male" | "female". */
    fun setCharacterStyle(style: String) {
        val clean = style.lowercase(Locale.US).takeIf { it in setOf("orb", "male", "female") } ?: "orb"
        prefs.edit().putString(KEY_CHARACTER_STYLE, clean).apply()
        _settings.update { it.copy(characterStyle = clean) }
    }

    fun setMorningBriefingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MORNING_BRIEFING, enabled).apply()
        _settings.update { it.copy(morningBriefingEnabled = enabled) }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
        _settings.update { it.copy(appLockEnabled = enabled) }
    }

    fun setAppLockPin(pin: String) {
        val clean = pin.filter { it.isDigit() }.take(4)
        prefs.edit().putString(KEY_APP_LOCK_PIN, clean).apply()
        _settings.update { it.copy(appLockPin = clean) }
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
        _settings.value = JarvisSettings()
    }

    companion object {
        private const val PREFS_NAME = "jarvis_ai_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_WAKE_WORD = "wake_word"
        private const val KEY_WAKE_ENABLED = "wake_enabled"
        private const val KEY_ADDRESS_NAME = "address_name"
        private const val KEY_LIVE_VOICE = "live_voice"
        private const val KEY_VOICE_REPLY = "voice_reply"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_OFFLINE_ISOLATION = "offline_isolation"
        private const val KEY_OPENAI_API_KEY = "openai_api_key"
        private const val KEY_ANTHROPIC_API_KEY = "anthropic_api_key"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_ELEVENLABS_API_KEY = "elevenlabs_api_key"
        private const val KEY_STANDING_RULES = "standing_rules"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_CHARACTER_STYLE = "character_style"
        private const val KEY_MORNING_BRIEFING = "morning_briefing_enabled"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_APP_LOCK_PIN = "app_lock_pin"

        private val jarvisPhoneticVariants = listOf(
            "jarvis", "jarves", "jarvish", "jervis", "charvis", "charves",
            "জারভিস", "জার্ভিস", "জার্ভেস", "চারবেস", "চার্ভেস", "जार्विस"
        )

        fun parseWakeAliases(configuredWakeWord: String): List<String> {
            val baseAliases = configuredWakeWord
                .split(',', '|', ';')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf("Jarvis") }

            val expanded = LinkedHashSet<String>()
            for (alias in baseAliases) {
                val lower = alias.lowercase(Locale.getDefault())
                expanded.add(lower)
                // Strip leading "hey "/"ok " if user configured "Hey Friday" so bare "Friday" also matches
                val bare = lower.removePrefix("hey ").removePrefix("ok ").removePrefix("হেই ").removePrefix("ওকে ").trim()
                if (bare.isNotEmpty()) {
                    expanded.add(bare)
                }
                if (bare == "jarvis" || lower == "jarvis" || bare == "জারভিস" || bare == "জার্ভিস" || bare == "জার্ভেস") {
                    expanded.addAll(jarvisPhoneticVariants)
                }
            }
            // Match longer phrases before shorter ones during extraction
            return expanded.sortedByDescending { it.length }
        }

        fun matchesWakeWord(transcript: String, configuredWakeWord: String): Boolean {
            return findWakeMatch(transcript, configuredWakeWord) != null
        }

        /**
         * If the spoken transcript contains a configured wake word/alias followed by a command
         * (e.g. "Hey Jarvis turn on flashlight" or "জারভিস ফোন স্ক্যান করো"), extracts and returns
         * the trailing command; returns null if only the wake word was spoken.
         */
        fun extractPostWakeCommand(transcript: String, configuredWakeWord: String): String? {
            val match = findWakeMatch(transcript, configuredWakeWord) ?: return null
            val trailing = transcript.substring(match.range.last + 1)
                .trimStart(' ', ',', ':', '-', '—', '.', '!', '?')
                .trim()
            return trailing.takeIf { it.isNotBlank() }
        }

        private fun findWakeMatch(transcript: String, configuredWakeWord: String): MatchResult? {
            val cleanTranscript = transcript.trim()
            if (cleanTranscript.isEmpty() || configuredWakeWord.isBlank()) return null

            val aliases = parseWakeAliases(configuredWakeWord)
            for (alias in aliases) {
                val escaped = Regex.escape(alias)
                // Optional greeting prefix ("hey", "ok", "hello", "হেই", "ওকে") + alias
                val pattern = if (alias.any { it.code > 127 }) {
                    // Unicode scripts (Bengali/Hindi): boundary via start/whitespace/punctuation
                    Regex(
                        "(?:^|[\\s,.!?])(?:(?:hey|ok|hello|হেই|ওকে)\\s+)?$escaped(?=$|[\\s,.!?:\\-])",
                        RegexOption.IGNORE_CASE
                    )
                } else {
                    Regex(
                        "(?:\\b(?:hey|ok|hello)\\s+)?\\b$escaped\\b",
                        RegexOption.IGNORE_CASE
                    )
                }
                val found = pattern.find(cleanTranscript)
                if (found != null) return found
            }
            return null
        }
    }
}

