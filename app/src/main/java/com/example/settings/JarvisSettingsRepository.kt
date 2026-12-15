package com.example.settings

import android.content.Context
import com.example.avatar.AvatarAnimationMode
import com.example.avatar.AvatarSizeOption
import com.example.avatar.AvatarStyle
import com.example.avatar.RobotHeadShape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class AppLanguage(val displayName: String, val bcp47Tag: String) {
    ENGLISH("English (Default)", "en-US"),
    BENGALI("বাংলা (Bengali)", "bn-BD"),
    HINDI("हिंदी (Hindi)", "hi-IN"),
    AUTO("Auto-Detect", "en-US")
}

enum class AppThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class JarvisSettings(
    val language: AppLanguage = AppLanguage.AUTO,
    val addressName: String = "Sir",
    val butlerHumorLevel: Float = 0.65f,
    val wakeWord: String = "Jarvis",
    val wakeWordEnabled: Boolean = false,
    val clapToWakeEnabled: Boolean = false,
    val alarmGuardArmed: Boolean = false,
    val liveVoiceChatEnabled: Boolean = true,
    val voiceReplyEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val offlineIsolationMode: Boolean = false,
    val avatarStyle: AvatarStyle = AvatarStyle.ORB_AND_ROBOT,
    val robotHeadShape: RobotHeadShape = RobotHeadShape.CIRCLE,
    val avatarAnimationMode: AvatarAnimationMode = AvatarAnimationMode.FULL,
    val avatarSize: AvatarSizeOption = AvatarSizeOption.MEDIUM,
    val sleepModeEnabled: Boolean = false,
    val geminiApiKey: String = "",
    val openAiApiKey: String = "",
    val anthropicApiKey: String = "",
    val elevenLabsApiKey: String = "",
    val standingRules: String = "",
    val characterStyle: String = "orb",
    val morningBriefingEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockPin: String = "",
    val personaMode: String = "butler",
    val orbAccent: String = "cyan",
    val orbParticles: String = "medium",
    val bargeInEnabled: Boolean = false,
    val ownerVoiceCheckEnabled: Boolean = false,
    val writeActionsEnabled: Boolean = false,
    val sixAmBriefingEnabled: Boolean = false,
    val freeLlmApiKey: String = "",
    val freeLlmBaseUrl: String = "https://api.freellmapi.com",
    val groqApiKey: String = "",
    val groqModel: String = "openai/gpt-oss-20b",
    val fishAudioApiKey: String = "",
    val fishAudioVoiceId: String = "",
    val fishAudioModel: String = "s3-pro-free",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
)

class JarvisSettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<JarvisSettings> = _settings.asStateFlow()

    private fun loadSettings(): JarvisSettings {
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.AUTO.name)
        val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.AUTO
        val avatarStyle = AvatarStyle.entries.firstOrNull {
            it.name == prefs.getString(KEY_AVATAR_STYLE, AvatarStyle.ORB_AND_ROBOT.name)
        } ?: AvatarStyle.ORB_AND_ROBOT
        val robotShape = RobotHeadShape.entries.firstOrNull {
            it.name == prefs.getString(KEY_ROBOT_HEAD_SHAPE, RobotHeadShape.CIRCLE.name)
        } ?: RobotHeadShape.CIRCLE
        val animMode = AvatarAnimationMode.entries.firstOrNull {
            it.name == prefs.getString(KEY_AVATAR_ANIMATION, AvatarAnimationMode.FULL.name)
        } ?: AvatarAnimationMode.FULL
        val avatarSize = AvatarSizeOption.entries.firstOrNull {
            it.name == prefs.getString(KEY_AVATAR_SIZE, AvatarSizeOption.MEDIUM.name)
        } ?: AvatarSizeOption.MEDIUM
        val themeMode = AppThemeMode.entries.firstOrNull {
            it.name == prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        } ?: AppThemeMode.SYSTEM

        return JarvisSettings(
            language = lang,
            addressName = prefs.getString(KEY_ADDRESS_NAME, "Sir")
                ?.takeIf { it.isNotBlank() } ?: "Sir",
            butlerHumorLevel = prefs.getFloat(KEY_BUTLER_HUMOR, 0.65f).coerceIn(0f, 1f),
            wakeWord = prefs.getString(KEY_WAKE_WORD, "Jarvis")
                ?.takeIf { it.isNotBlank() } ?: "Jarvis",
            wakeWordEnabled = prefs.getBoolean(KEY_WAKE_ENABLED, false),
            clapToWakeEnabled = prefs.getBoolean(KEY_CLAP_TO_WAKE, false),
            alarmGuardArmed = prefs.getBoolean(KEY_ALARM_GUARD_ARMED, false),
            liveVoiceChatEnabled = prefs.getBoolean(KEY_LIVE_VOICE, true),
            voiceReplyEnabled = prefs.getBoolean(KEY_VOICE_REPLY, true),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.6f, 1.6f),
            speechPitch = prefs.getFloat(KEY_SPEECH_PITCH, 1.0f).coerceIn(0.7f, 1.4f),
            offlineIsolationMode = prefs.getBoolean(KEY_OFFLINE_ISOLATION, false),
            avatarStyle = avatarStyle,
            robotHeadShape = robotShape,
            avatarAnimationMode = animMode,
            avatarSize = avatarSize,
            sleepModeEnabled = prefs.getBoolean(KEY_SLEEP_MODE, false),
            geminiApiKey = prefs.getString("gemini_api_key", "") ?: "",
            openAiApiKey = prefs.getString("openai_api_key", "") ?: "",
            anthropicApiKey = prefs.getString("anthropic_api_key", "") ?: "",
            elevenLabsApiKey = prefs.getString("elevenlabs_api_key", "") ?: "",
            standingRules = prefs.getString("standing_rules", "") ?: "",
            characterStyle = prefs.getString("character_style", "orb") ?: "orb",
            morningBriefingEnabled = prefs.getBoolean("morning_briefing_enabled", true),
            appLockEnabled = prefs.getBoolean("app_lock_enabled", false),
            appLockPin = prefs.getString("app_lock_pin", "") ?: "",
            personaMode = prefs.getString("persona_mode", "butler") ?: "butler",
            orbAccent = prefs.getString("orb_accent", "cyan") ?: "cyan",
            orbParticles = prefs.getString("orb_particles", "medium") ?: "medium",
            bargeInEnabled = prefs.getBoolean("barge_in_enabled", false),
            ownerVoiceCheckEnabled = prefs.getBoolean("owner_voice_check_enabled", false),
            writeActionsEnabled = prefs.getBoolean("write_actions_enabled", false),
            sixAmBriefingEnabled = prefs.getBoolean("six_am_briefing_enabled", false),
            freeLlmApiKey = prefs.getString("free_llm_api_key", "") ?: "",
            freeLlmBaseUrl = prefs.getString("free_llm_base_url", "https://api.freellmapi.com") ?: "https://api.freellmapi.com",
            groqApiKey = prefs.getString("groq_api_key", "") ?: "",
            groqModel = prefs.getString("groq_model", "openai/gpt-oss-20b") ?: "openai/gpt-oss-20b",
            fishAudioApiKey = prefs.getString("fish_audio_api_key", "") ?: "",
            fishAudioVoiceId = prefs.getString("fish_audio_voice_id", "") ?: "",
            fishAudioModel = prefs.getString("fish_audio_model", "s3-pro-free") ?: "s3-pro-free",
            themeMode = themeMode
        )
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _settings.update { it.copy(language = language) }
    }

    fun setAddressName(name: String) {
        val clean = name.trim().ifBlank { "Sir" }.take(40)
        prefs.edit().putString(KEY_ADDRESS_NAME, clean).apply()
        _settings.update { it.copy(addressName = clean) }
    }

    fun setButlerHumorLevel(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_BUTLER_HUMOR, clamped).apply()
        _settings.update { it.copy(butlerHumorLevel = clamped) }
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

    fun setClapToWakeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLAP_TO_WAKE, enabled).apply()
        _settings.update { it.copy(clapToWakeEnabled = enabled) }
    }

    fun setAlarmGuardArmed(armed: Boolean) {
        prefs.edit().putBoolean(KEY_ALARM_GUARD_ARMED, armed).apply()
        _settings.update { it.copy(alarmGuardArmed = armed) }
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

    fun setAvatarStyle(style: AvatarStyle) {
        prefs.edit().putString(KEY_AVATAR_STYLE, style.name).apply()
        _settings.update { it.copy(avatarStyle = style) }
    }

    fun setRobotHeadShape(shape: RobotHeadShape) {
        prefs.edit().putString(KEY_ROBOT_HEAD_SHAPE, shape.name).apply()
        _settings.update { it.copy(robotHeadShape = shape) }
    }

    fun setAvatarAnimationMode(mode: AvatarAnimationMode) {
        prefs.edit().putString(KEY_AVATAR_ANIMATION, mode.name).apply()
        _settings.update { it.copy(avatarAnimationMode = mode) }
    }

    fun setAvatarSize(size: AvatarSizeOption) {
        prefs.edit().putString(KEY_AVATAR_SIZE, size.name).apply()
        _settings.update { it.copy(avatarSize = size) }
    }

    fun setSleepModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SLEEP_MODE, enabled).apply()
        _settings.update { it.copy(sleepModeEnabled = enabled) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun resetToDefaults() {
        prefs.edit().clear().apply()
        _settings.value = JarvisSettings()
    }

    fun setGeminiApiKey(value: String) { prefs.edit().putString("gemini_api_key", value).apply(); _settings.update { it.copy(geminiApiKey = value) } }
    fun setOpenAiApiKey(value: String) { prefs.edit().putString("openai_api_key", value).apply(); _settings.update { it.copy(openAiApiKey = value) } }
    fun setAnthropicApiKey(value: String) { prefs.edit().putString("anthropic_api_key", value).apply(); _settings.update { it.copy(anthropicApiKey = value) } }
    fun setElevenLabsApiKey(value: String) { prefs.edit().putString("elevenlabs_api_key", value).apply(); _settings.update { it.copy(elevenLabsApiKey = value) } }
    fun setStandingRules(value: String) { prefs.edit().putString("standing_rules", value).apply(); _settings.update { it.copy(standingRules = value) } }
    fun setCharacterStyle(value: String) { prefs.edit().putString("character_style", value).apply(); _settings.update { it.copy(characterStyle = value) } }
    fun setAppLockPin(value: String) { prefs.edit().putString("app_lock_pin", value).apply(); _settings.update { it.copy(appLockPin = value) } }
    fun setPersonaMode(value: String) { prefs.edit().putString("persona_mode", value).apply(); _settings.update { it.copy(personaMode = value) } }
    fun setOrbAccent(value: String) { prefs.edit().putString("orb_accent", value).apply(); _settings.update { it.copy(orbAccent = value) } }
    fun setOrbParticles(value: String) { prefs.edit().putString("orb_particles", value).apply(); _settings.update { it.copy(orbParticles = value) } }
    fun setFreeLlmApiKey(value: String) { prefs.edit().putString("free_llm_api_key", value).apply(); _settings.update { it.copy(freeLlmApiKey = value) } }
    fun setFreeLlmBaseUrl(value: String) { prefs.edit().putString("free_llm_base_url", value).apply(); _settings.update { it.copy(freeLlmBaseUrl = value) } }
    fun setGroqApiKey(value: String) { prefs.edit().putString("groq_api_key", value).apply(); _settings.update { it.copy(groqApiKey = value) } }
    fun setGroqModel(value: String) { prefs.edit().putString("groq_model", value).apply(); _settings.update { it.copy(groqModel = value) } }
    fun setFishAudioApiKey(value: String) { prefs.edit().putString("fish_audio_api_key", value).apply(); _settings.update { it.copy(fishAudioApiKey = value) } }
    fun setFishAudioVoiceId(value: String) { prefs.edit().putString("fish_audio_voice_id", value).apply(); _settings.update { it.copy(fishAudioVoiceId = value) } }
    fun setFishAudioModel(value: String) { prefs.edit().putString("fish_audio_model", value).apply(); _settings.update { it.copy(fishAudioModel = value) } }
    fun setMorningBriefingEnabled(value: Boolean) { prefs.edit().putBoolean("morning_briefing_enabled", value).apply(); _settings.update { it.copy(morningBriefingEnabled = value) } }
    fun setAppLockEnabled(value: Boolean) { prefs.edit().putBoolean("app_lock_enabled", value).apply(); _settings.update { it.copy(appLockEnabled = value) } }
    fun setBargeInEnabled(value: Boolean) { prefs.edit().putBoolean("barge_in_enabled", value).apply(); _settings.update { it.copy(bargeInEnabled = value) } }
    fun setOwnerVoiceCheckEnabled(value: Boolean) { prefs.edit().putBoolean("owner_voice_check_enabled", value).apply(); _settings.update { it.copy(ownerVoiceCheckEnabled = value) } }
    fun setWriteActionsEnabled(value: Boolean) { prefs.edit().putBoolean("write_actions_enabled", value).apply(); _settings.update { it.copy(writeActionsEnabled = value) } }
    fun setSixAmBriefingEnabled(value: Boolean) { prefs.edit().putBoolean("six_am_briefing_enabled", value).apply(); _settings.update { it.copy(sixAmBriefingEnabled = value) } }

    companion object {
        private const val PREFS_NAME = "jarvis_ai_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_ADDRESS_NAME = "address_name"
        private const val KEY_BUTLER_HUMOR = "butler_humor"
        private const val KEY_WAKE_WORD = "wake_word"
        private const val KEY_WAKE_ENABLED = "wake_enabled"
        private const val KEY_CLAP_TO_WAKE = "clap_to_wake"
        private const val KEY_ALARM_GUARD_ARMED = "alarm_guard_armed"
        private const val KEY_LIVE_VOICE = "live_voice"
        private const val KEY_VOICE_REPLY = "voice_reply"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_OFFLINE_ISOLATION = "offline_isolation"
        private const val KEY_AVATAR_STYLE = "avatar_style"
        private const val KEY_ROBOT_HEAD_SHAPE = "robot_head_shape"
        private const val KEY_AVATAR_ANIMATION = "avatar_animation"
        private const val KEY_AVATAR_SIZE = "avatar_size"
        private const val KEY_SLEEP_MODE = "sleep_mode_enabled"
        private const val KEY_THEME_MODE = "theme_mode"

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
