package com.example.avatar

import com.example.ai.AiEngineRoute
import com.example.voice.VoicePhase

enum class JarvisAvatarState(val displayLabel: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    THINKING("Thinking"),
    SEARCHING("Searching"),
    WORKING("Working"),
    SPEAKING("Speaking"),
    HAPPY("Happy"),
    ERROR("Error"),
    SLEEPING("Sleeping")
}

enum class AvatarStyle(val label: String) {
    ORB("Orb"),
    ROBOT_HEAD("Robot-Head"),
    ORB_AND_ROBOT("Orb + Robot-Head")
}

enum class RobotHeadShape(val label: String) {
    CIRCLE("Circle"),
    SQUARE("Square"),
    RECTANGLE("Rectangle"),
    HEXAGON("Hexagon")
}

enum class AvatarAnimationMode(val label: String) {
    FULL("Full"),
    REDUCED("Reduced"),
    OFF("Off")
}

enum class AvatarSizeOption(val label: String) {
    SMALL("Small"),
    MEDIUM("Medium"),
    LARGE("Large")
}

data class AvatarStateInput(
    val hasError: Boolean = false,
    val isSpeaking: Boolean = false,
    val isListening: Boolean = false,
    val isWorking: Boolean = false,
    val isSearching: Boolean = false,
    val isThinking: Boolean = false,
    val isHappy: Boolean = false,
    val isSleeping: Boolean = false
)

/**
 * Pure, deterministic resolver implementing the strict precedence order:
 * Error > Speaking > Listening > Working > Searching > Thinking > Happy > Idle > Sleeping
 */
object JarvisAvatarStateResolver {

    fun resolve(input: AvatarStateInput): JarvisAvatarState = when {
        input.hasError -> JarvisAvatarState.ERROR
        input.isSpeaking -> JarvisAvatarState.SPEAKING
        input.isListening -> JarvisAvatarState.LISTENING
        input.isWorking -> JarvisAvatarState.WORKING
        input.isSearching -> JarvisAvatarState.SEARCHING
        input.isThinking -> JarvisAvatarState.THINKING
        input.isHappy -> JarvisAvatarState.HAPPY
        !input.isSleeping -> JarvisAvatarState.IDLE
        else -> JarvisAvatarState.SLEEPING
    }

    fun resolveFromEvents(
        licenseUnlocked: Boolean,
        apiKeyMissing: Boolean,
        hasGuardAlert: Boolean,
        lastAssistantIsError: Boolean,
        hasActiveMediaError: Boolean,
        voicePhase: VoicePhase,
        isProcessing: Boolean,
        isStreamingReply: Boolean,
        hasActiveAgentSteps: Boolean,
        isMediaOrWebLoading: Boolean,
        hasRunningQueueTask: Boolean,
        isWearableOrLanWorking: Boolean,
        discoveryLoading: Boolean,
        activeEngineRoute: AiEngineRoute,
        happyPulseActive: Boolean,
        sleepModeEnabled: Boolean
    ): JarvisAvatarState {
        val isSearchRoute = activeEngineRoute == AiEngineRoute.GEMINI_RESEARCH ||
            activeEngineRoute == AiEngineRoute.LIVE_DISCOVERY

        return resolve(
            AvatarStateInput(
                hasError = !licenseUnlocked ||
                    apiKeyMissing ||
                    hasGuardAlert ||
                    lastAssistantIsError ||
                    hasActiveMediaError,
                isSpeaking = voicePhase == VoicePhase.SPEAKING,
                isListening = voicePhase == VoicePhase.WAKE_LISTENING ||
                    voicePhase == VoicePhase.COMMAND_LISTENING,
                isWorking = hasActiveAgentSteps ||
                    isMediaOrWebLoading ||
                    hasRunningQueueTask ||
                    isWearableOrLanWorking,
                isSearching = discoveryLoading || (isProcessing && isSearchRoute),
                isThinking = isProcessing || isStreamingReply,
                isHappy = happyPulseActive,
                isSleeping = sleepModeEnabled
            )
        )
    }
}
