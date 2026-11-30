package com.example.agent

import android.graphics.Bitmap
import com.example.accounts.AirbnbReservation
import com.example.accounts.BankPortalEntry
import com.example.ai.AiEngineRoute
import com.example.ai.LiveVerifiedLink
import com.example.connector.ConnectedWebsiteEntry
import com.example.connector.InstalledAppEntry
import com.example.control.PhoneControlSnapshot
import com.example.data.StudioCreation
import com.example.nlp.LocalNlpStatus
import com.example.queue.ConversationSummary
import com.example.queue.OfflineTaskEntity
import com.example.queue.OfflineTaskMetrics
import com.example.queue.ReminderEntity
import com.example.queue.TaskStatus
import com.example.security.ShieldLiveState
import com.example.settings.JarvisSettings
import com.example.smarthome.LanSmartNode
import com.example.smarthome.SmartHomeDevice
import com.example.smarthome.SmartHubConfig
import com.example.voice.VoiceDiagnosticReport
import com.example.voice.VoicePhase
import java.util.UUID

enum class AgentRoute {
    AGENT_BOARD,
    CHAT,
    CHAT_LIST,
    STUDIO,
    PHONE_CONTROL,
    SMART_HOME,
    QUEUE,
    CONNECTORS,
    BLUETOOTH,
    WIFI,
    SECURITY,
    SETTINGS,
    ADMIN_DASHBOARD,
    LAB,
    DESKTOP_PLUS
}

enum class MessageSender {
    USER,
    ASSISTANT
}

data class AgentActionShortcut(
    val label: String,
    val route: AgentRoute? = null,
    val requestPermissions: Boolean = false
)

data class AgentMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val actionShortcut: AgentActionShortcut? = null,
    val engineRoute: AiEngineRoute = AiEngineRoute.LOCAL_OFFLINE_NLP,
    val attachedBitmap: Bitmap? = null,
    val attachedAudioPath: String? = null,
    val attachedVideoPath: String? = null,
    val mediaTitle: String? = null,
    val groundingLinks: List<Pair<String, String>> = emptyList(),
    val agentSteps: List<String> = emptyList(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

sealed interface MediaGenUiState {
    data object Idle : MediaGenUiState
    data class Loading(val prompt: String) : MediaGenUiState
    data class Success(
        val bitmap: Bitmap,
        val prompt: String,
        val filePath: String? = null
    ) : MediaGenUiState
    data class Error(val message: String) : MediaGenUiState
}

sealed interface AudioGenUiState {
    data object Idle : AudioGenUiState
    data class Loading(val prompt: String, val voiceName: String) : AudioGenUiState
    data class Success(
        val audioFilePath: String,
        val mimeType: String,
        val voiceName: String,
        val prompt: String,
        val durationSec: Int
    ) : AudioGenUiState
    data class Error(val message: String) : AudioGenUiState
}

sealed interface VideoGenUiState {
    data object Idle : VideoGenUiState
    data class Loading(val prompt: String, val progressStage: String) : VideoGenUiState
    data class Success(
        val videoFilePath: String,
        val thumbnail: Bitmap,
        val title: String,
        val summary: String,
        val voiceName: String,
        val prompt: String,
        val durationSec: Int
    ) : VideoGenUiState
    data class Error(val message: String) : VideoGenUiState
}

sealed interface WebBuildUiState {
    data object Idle : WebBuildUiState
    data class Loading(val prompt: String) : WebBuildUiState
    data class Success(val htmlCode: String, val description: String) : WebBuildUiState
    data class Error(val message: String) : WebBuildUiState
}

sealed interface VisionScanUiState {
    data object Idle : VisionScanUiState
    data class Loading(val bitmap: Bitmap, val prompt: String) : VisionScanUiState
    data class Success(val bitmap: Bitmap, val analysis: String) : VisionScanUiState
    data class Error(val message: String) : VisionScanUiState
}

data class JarvisAgentUiState(
    val signedInDisplayName: String? = null,
    val messages: List<AgentMessage> = emptyList(),
    val isProcessing: Boolean = false,
    val activeEngineRoute: AiEngineRoute = AiEngineRoute.GEMINI_CONVERSATION,
    val edgeBorderMode: Boolean = false,
    val settings: JarvisSettings = JarvisSettings(),
    val voicePhase: VoicePhase = VoicePhase.IDLE,
    val liveTranscript: String = "",
    val voiceRmsLevel: Float = 0f,
    val voiceDiagnostic: VoiceDiagnosticReport? = null,
    val wirelessPermissionsGranted: Boolean = false,
    val micPermissionGranted: Boolean = false,
    val cameraPermissionGranted: Boolean = false,
    val notificationPermissionGranted: Boolean = true,
    val missingWirelessPermissions: List<String> = emptyList(),
    val phoneControlState: PhoneControlSnapshot = PhoneControlSnapshot(),
    val shieldState: ShieldLiveState = ShieldLiveState(),
    val isOnline: Boolean = false,
    val activeWifiSsid: String? = null,
    val bluetoothConnectedCount: Int = 0,
    val tasks: List<OfflineTaskEntity> = emptyList(),
    val taskMetrics: OfflineTaskMetrics = OfflineTaskMetrics(),
    val nlpStatus: LocalNlpStatus = LocalNlpStatus(),
    val installedApps: List<InstalledAppEntry> = emptyList(),
    val connectedWebsites: List<ConnectedWebsiteEntry> = emptyList(),
    val smartDevices: List<SmartHomeDevice> = emptyList(),
    val lanSmartNodes: List<LanSmartNode> = emptyList(),
    val isScanningLan: Boolean = false,
    val smartHubConfig: SmartHubConfig = SmartHubConfig(),
    val googleHomeInstalled: Boolean = false,
    val smartHomeStatusMessage: String? = null,
    val voiceNotice: String? = null,
    // Studio Hub state (Image/Audio/Video Gen, Web/PWA Builder, Vision Scan, Live App & Price Discovery)
    val mediaGenState: MediaGenUiState = MediaGenUiState.Idle,
    val audioGenState: AudioGenUiState = AudioGenUiState.Idle,
    val videoGenState: VideoGenUiState = VideoGenUiState.Idle,
    val webBuildState: WebBuildUiState = WebBuildUiState.Idle,
    val visionState: VisionScanUiState = VisionScanUiState.Idle,
    val selectedAspectRatioName: String = "1:1",
    val selectedVoiceName: String = "Kore",
    val cloudCreations: List<StudioCreation> = emptyList(),
    val cloudCreationsError: String? = null,
    val discoveryLinks: List<LiveVerifiedLink> = emptyList(),
    val discoveryLoading: Boolean = false,
    val discoverySummary: String? = null,
    // B30 — chat history (Room, on this phone only).
    val conversations: List<ConversationSummary> = emptyList(),
    val currentConversationId: String = "",
    // P1-13 — reminders / todos.
    val reminders: List<ReminderEntity> = emptyList(),
    // P2-6 — long-term memories (only what the user asked to remember).
    val savedMemories: List<MemoryEntity> = emptyList(),
    // P2-17 — routines.
    val routines: List<Routine> = emptyList(),
    // B20 — per-message thumbs feedback, keyed by message id.
    val messageFeedback: Map<String, Boolean> = emptyMap(),
    // P1-15 — home cards.
    val todayNewsSummary: String? = null,
    // P2-13 — morning briefing hook (Slice C Settings toggle wires here).
    val morningBriefingEnabled: Boolean = false,
    val morningBriefingText: String? = null,
    // M37 — voice timer: epoch millis the current quick timer ends (0 = none).
    val quickTimerEndsAtMillis: Long = 0L,
    // Connected Accounts Vault (Airbnb & Banking)
    val vaultUnlocked: Boolean = true,
    val vaultDeviceSecured: Boolean = false,
    val airbnbInstalled: Boolean = false,
    val airbnbIcalUrl: String = "",
    val airbnbReservations: List<AirbnbReservation> = emptyList(),
    val airbnbSyncLoading: Boolean = false,
    val airbnbStatusMessage: String? = null,
    val detectedBankApps: List<InstalledAppEntry> = emptyList(),
    val bankPortals: List<BankPortalEntry> = emptyList(),
    val accountStatusMessage: String? = null
) {
    val pendingTaskCount: Int
        get() = tasks.count { it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING }

    val edgeBorderActive: Boolean
        get() = edgeBorderMode || voicePhase != VoicePhase.IDLE || isProcessing
}

/**
 * Task time estimate (M38): "Expected to complete it in about 4 hours
 * 20 minutes", Sir. Rough by design — based on the steps still to do,
 * roughly 2 minutes a step for web work, 1 minute otherwise. Never exact.
 */
fun estimateTaskTime(task: OfflineTaskEntity): String {
    val remaining = (task.totalSteps - task.completedSteps).coerceAtLeast(1)
    val perStepMinutes = if (task.prompt.contains("search", ignoreCase = true) ||
        task.prompt.contains("web", ignoreCase = true) ||
        task.prompt.contains("download", ignoreCase = true)
    ) 2 else 1
    val totalMinutes = remaining * perStepMinutes
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "about $hours hour${if (hours > 1) "s" else ""} $minutes minutes"
        hours > 0 -> "about $hours hour${if (hours > 1) "s" else ""}"
        else -> "about $minutes minute${if (minutes > 1) "s" else ""}"
    }
}
