package com.example.avatar

import com.example.ai.AiEngineRoute
import com.example.settings.JarvisSettings
import com.example.voice.VoicePhase
import org.junit.Assert.assertEquals
import org.junit.Test

class JarvisAvatarStateResolverTest {

    @Test
    fun defaultAppearanceSettings_matchRequestedDefaults() {
        val defaults = JarvisSettings()
        assertEquals(AvatarStyle.ORB_AND_ROBOT, defaults.avatarStyle)
        assertEquals(RobotHeadShape.CIRCLE, defaults.robotHeadShape)
        assertEquals(AvatarAnimationMode.FULL, defaults.avatarAnimationMode)
        assertEquals(AvatarSizeOption.MEDIUM, defaults.avatarSize)
        assertEquals(false, defaults.sleepModeEnabled)
    }

    @Test
    fun strictPriorityOrder_errorOverridesAllOthers() {
        val state = JarvisAvatarStateResolver.resolve(
            AvatarStateInput(
                hasError = true,
                isSpeaking = true,
                isListening = true,
                isWorking = true,
                isSearching = true,
                isThinking = true,
                isHappy = true,
                isSleeping = true
            )
        )
        assertEquals(JarvisAvatarState.ERROR, state)
    }

    @Test
    fun strictPriorityOrder_speakingBeatsListeningWorkingSearchingThinkingHappy() {
        val state = JarvisAvatarStateResolver.resolve(
            AvatarStateInput(
                hasError = false,
                isSpeaking = true,
                isListening = true,
                isWorking = true,
                isSearching = true,
                isThinking = true,
                isHappy = true,
                isSleeping = true
            )
        )
        assertEquals(JarvisAvatarState.SPEAKING, state)
    }

    @Test
    fun strictPriorityOrder_listeningBeatsWorkingSearchingThinkingHappy() {
        val state = JarvisAvatarStateResolver.resolve(
            AvatarStateInput(
                isListening = true,
                isWorking = true,
                isSearching = true,
                isThinking = true,
                isHappy = true,
                isSleeping = true
            )
        )
        assertEquals(JarvisAvatarState.LISTENING, state)
    }

    @Test
    fun strictPriorityOrder_workingBeatsSearchingThinkingHappy() {
        val state = JarvisAvatarStateResolver.resolve(
            AvatarStateInput(
                isWorking = true,
                isSearching = true,
                isThinking = true,
                isHappy = true,
                isSleeping = true
            )
        )
        assertEquals(JarvisAvatarState.WORKING, state)
    }

    @Test
    fun strictPriorityOrder_searchingBeatsThinkingHappy() {
        val state = JarvisAvatarStateResolver.resolve(
            AvatarStateInput(
                isSearching = true,
                isThinking = true,
                isHappy = true,
                isSleeping = true
            )
        )
        assertEquals(JarvisAvatarState.SEARCHING, state)
    }

    @Test
    fun strictPriorityOrder_thinkingBeatsHappyIdleSleeping() {
        val state = JarvisAvatarStateResolver.resolve(
            AvatarStateInput(
                isThinking = true,
                isHappy = true,
                isSleeping = true
            )
        )
        assertEquals(JarvisAvatarState.THINKING, state)
    }

    @Test
    fun strictPriorityOrder_happyBeatsIdleAndSleeping() {
        assertEquals(
            JarvisAvatarState.HAPPY,
            JarvisAvatarStateResolver.resolve(AvatarStateInput(isHappy = true, isSleeping = false))
        )
        assertEquals(
            JarvisAvatarState.HAPPY,
            JarvisAvatarStateResolver.resolve(AvatarStateInput(isHappy = true, isSleeping = true))
        )
    }

    @Test
    fun strictPriorityOrder_idleBeatsSleepingWhenAwake_andSleepingWhenSleepModeEnabled() {
        assertEquals(
            JarvisAvatarState.IDLE,
            JarvisAvatarStateResolver.resolve(AvatarStateInput(isSleeping = false))
        )
        assertEquals(
            JarvisAvatarState.SLEEPING,
            JarvisAvatarStateResolver.resolve(AvatarStateInput(isSleeping = true))
        )
    }

    @Test
    fun resolveFromEvents_mapsAllJarvisEventsAccurately() {
        fun resolveBase(
            licenseUnlocked: Boolean = true,
            apiKeyMissing: Boolean = false,
            hasGuardAlert: Boolean = false,
            lastAssistantIsError: Boolean = false,
            hasActiveMediaError: Boolean = false,
            voicePhase: VoicePhase = VoicePhase.IDLE,
            isProcessing: Boolean = false,
            isStreamingReply: Boolean = false,
            hasActiveAgentSteps: Boolean = false,
            isMediaOrWebLoading: Boolean = false,
            hasRunningQueueTask: Boolean = false,
            isWearableOrLanWorking: Boolean = false,
            discoveryLoading: Boolean = false,
            activeEngineRoute: AiEngineRoute = AiEngineRoute.GEMINI_CONVERSATION,
            happyPulseActive: Boolean = false,
            sleepModeEnabled: Boolean = false
        ) = JarvisAvatarStateResolver.resolveFromEvents(
            licenseUnlocked = licenseUnlocked,
            apiKeyMissing = apiKeyMissing,
            hasGuardAlert = hasGuardAlert,
            lastAssistantIsError = lastAssistantIsError,
            hasActiveMediaError = hasActiveMediaError,
            voicePhase = voicePhase,
            isProcessing = isProcessing,
            isStreamingReply = isStreamingReply,
            hasActiveAgentSteps = hasActiveAgentSteps,
            isMediaOrWebLoading = isMediaOrWebLoading,
            hasRunningQueueTask = hasRunningQueueTask,
            isWearableOrLanWorking = isWearableOrLanWorking,
            discoveryLoading = discoveryLoading,
            activeEngineRoute = activeEngineRoute,
            happyPulseActive = happyPulseActive,
            sleepModeEnabled = sleepModeEnabled
        )

        assertEquals(JarvisAvatarState.IDLE, resolveBase())
        assertEquals(JarvisAvatarState.SLEEPING, resolveBase(sleepModeEnabled = true))
        assertEquals(JarvisAvatarState.HAPPY, resolveBase(happyPulseActive = true))
        assertEquals(JarvisAvatarState.THINKING, resolveBase(isProcessing = true))
        assertEquals(
            JarvisAvatarState.SEARCHING,
            resolveBase(isProcessing = true, activeEngineRoute = AiEngineRoute.GEMINI_RESEARCH)
        )
        assertEquals(JarvisAvatarState.SEARCHING, resolveBase(discoveryLoading = true))
        assertEquals(
            JarvisAvatarState.WORKING,
            resolveBase(isProcessing = true, hasActiveAgentSteps = true)
        )
        assertEquals(JarvisAvatarState.LISTENING, resolveBase(voicePhase = VoicePhase.WAKE_LISTENING))
        assertEquals(JarvisAvatarState.SPEAKING, resolveBase(voicePhase = VoicePhase.SPEAKING))
        assertEquals(JarvisAvatarState.ERROR, resolveBase(licenseUnlocked = false, voicePhase = VoicePhase.SPEAKING))
        assertEquals(JarvisAvatarState.ERROR, resolveBase(apiKeyMissing = true, voicePhase = VoicePhase.WAKE_LISTENING))
    }
}
