package com.example.agent

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.accounts.ConnectedAccountsManager
import com.example.ai.AiEngineRoute
import com.example.ai.JarvisAiOrchestrator
import com.example.ai.JarvisMediaComposer
import com.example.ai.LiveDiscoveryEngine
import com.example.ai.StreamChatEvent
import com.example.bluetooth.ConnectionStatus
import com.example.bluetooth.JarvisBluetoothManager
import com.example.connector.UniversalConnector
import com.example.control.JarvisAccessibilityService
import com.example.control.JarvisPhoneControlManager
import com.example.control.PhoneRingerMode
import com.example.data.CreationMediaType
import com.example.data.JarvisCreationsRepository
import com.example.nlp.LocalNlpEngine
import com.example.permissions.PermissionHelper
import com.example.queue.ChatMessageEntity
import com.example.queue.ChatMessageJson
import com.example.queue.JarvisLocalDatabase
import com.example.queue.OfflineTaskEntity
import com.example.queue.OfflineTaskManager
import com.example.queue.ReminderEntity
import com.example.queue.TaskStatus
import com.example.queue.TaskType
import com.example.security.JarvisSecurityEngine
import com.example.security.JarvisShieldStateHolder
import com.example.settings.AppLanguage
import com.example.settings.JarvisSettingsRepository
import com.example.smarthome.JarvisSmartHomeManager
import com.example.smarthome.SmartDeviceType
import com.example.voice.JarvisVoiceEngine
import com.example.voice.JarvisVoiceService
import com.example.voice.VoicePhase
import com.example.wifi.JarvisWifiManager
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class JarvisAgentViewModel(
    private val application: Application,
    private val currentUserId: String,
    private val creationsRepository: JarvisCreationsRepository,
    private val userDisplayName: String? = null,
    private val userEmail: String? = null,
    private val userPhotoUrl: String? = null
) : ViewModel() {

    private val appContext = application.applicationContext
    private val settingsRepo = JarvisSettingsRepository(appContext)
    private val localDatabase = JarvisLocalDatabase.getInstance(appContext)
    private val chatDao = localDatabase.chatMessageDao()
    private val reminderDao = localDatabase.reminderDao()
    private val memoryStore = MemoryStore(appContext)
    private val routineEngine = RoutineEngine(appContext)
    // Slice B private prefs (morning-briefing choice + current conversation).
    // Slice C owns the Settings toggle; it reads the same choice through
    // setMorningBriefingEnabled() / morningBriefingEnabled in uiState.
    private val sliceBPrefs = appContext.getSharedPreferences("jarvis_slice_b_prefs", Context.MODE_PRIVATE)
    private var currentConversationId: String =
        sliceBPrefs.getString(KEY_CURRENT_CONVERSATION, null) ?: UUID.randomUUID().toString()
    private var sessionStartMillis: Long = 0L
    private val bluetoothManager = JarvisBluetoothManager(appContext)
    private val wifiManager = JarvisWifiManager(appContext)
    private val connector = UniversalConnector(appContext)
    private val smartHomeManager = JarvisSmartHomeManager(appContext)
    private val nlpEngine = LocalNlpEngine(appContext)
    private val aiOrchestrator = JarvisAiOrchestrator()
    private val accountsManager = ConnectedAccountsManager(appContext)
    private val phoneControlManager = JarvisPhoneControlManager(appContext)

    private lateinit var taskManager: OfflineTaskManager
    private lateinit var offlineEngine: OfflineActionEngine
    // The voice engine lives in JarvisVoiceService (foreground service) so the
    // wake word keeps working in the background / while locked. This ViewModel
    // binds to the service and drives the same engine instance.
    private var voiceService: JarvisVoiceService? = null
    private val voiceEngine: JarvisVoiceEngine?
        get() = voiceService?.getEngine()
    private var voiceStreamsCollected = false
    private var pendingWakeStart = false
    private var voiceServiceBound = false
    private var sendJob: Job? = null

    private val voiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val service = (binder as? JarvisVoiceService.VoiceBinder)?.getService() ?: return
            voiceService = service
            voiceServiceBound = true
            service.setCallbacks(object : JarvisVoiceService.VoiceCallbacks {
                override fun onTranscriptReady(text: String) {
                    sendMessage(text)
                }

                override fun onWakeTriggered() {
                    _uiState.update {
                        it.copy(
                            edgeBorderMode = true,
                            voiceNotice = "Wake word detected — Edge Core active, listening clearly, Sir."
                        )
                    }
                }

                override fun onVoiceError(err: String) {
                    _uiState.update { it.copy(voiceNotice = err) }
                }
            })
            voiceEngine?.updateSettings(settingsRepo.settings.value)
            collectVoiceStreams()
            if (settingsRepo.settings.value.wakeWordEnabled &&
                PermissionHelper.hasMicrophonePermission(appContext) &&
                voiceEngine?.phase?.value == VoicePhase.IDLE
            ) {
                service.startWakeListener()
            }
            if (pendingWakeStart) {
                pendingWakeStart = false
                startOrInterruptLiveVoice()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            voiceService = null
            voiceServiceBound = false
        }
    }

    private fun collectVoiceStreams() {
        val engine = voiceEngine ?: return
        if (voiceStreamsCollected) return
        voiceStreamsCollected = true
        viewModelScope.launch {
            engine.phase.collect { p ->
                _uiState.update { it.copy(voicePhase = p) }
                // Edge light follows speaking/working: when the voice goes idle
                // the light fades back to invisible.
                if (p == VoicePhase.IDLE) {
                    _uiState.update { it.copy(edgeBorderMode = false) }
                }
            }
        }
        viewModelScope.launch { engine.partialText.collect { t -> _uiState.update { it.copy(liveTranscript = t) } } }
        viewModelScope.launch { engine.voiceRmsLevel.collect { r -> _liveVoiceRmsLevel.value = r } }
    }

    private fun bindVoiceService() {
        if (voiceServiceBound) return
        val intent = Intent(appContext, JarvisVoiceService::class.java)
        runCatching {
            appContext.bindService(intent, voiceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    /** Called when the app was opened by the wake word while nothing was bound. */
    fun onWakeWordTriggeredFromBackground() {
        pendingWakeStart = true
        if (voiceServiceBound) {
            pendingWakeStart = false
            startOrInterruptLiveVoice()
        } else {
            bindVoiceService()
        }
    }

    private val _liveVoiceRmsLevel = MutableStateFlow(0f)
    val liveVoiceRmsLevel: StateFlow<Float> = _liveVoiceRmsLevel.asStateFlow()

    private val _uiState = MutableStateFlow(
        JarvisAgentUiState(
            signedInDisplayName = userDisplayName,
            settings = settingsRepo.settings.value,
            wirelessPermissionsGranted = PermissionHelper.hasAllWirelessPermissions(appContext),
            micPermissionGranted = PermissionHelper.hasMicrophonePermission(appContext),
            cameraPermissionGranted = PermissionHelper.hasCameraPermission(appContext),
            notificationPermissionGranted = PermissionHelper.hasNotificationPermission(appContext),
            missingWirelessPermissions = PermissionHelper.missingWirelessPermissions(appContext),
            phoneControlState = phoneControlManager.state.value,
            shieldState = JarvisShieldStateHolder.state.value,
            nlpStatus = nlpEngine.status.value,
            smartDevices = smartHomeManager.devices.value,
            smartHubConfig = smartHomeManager.hubConfig.value,
            vaultUnlocked = accountsManager.vaultUnlocked.value,
            airbnbIcalUrl = accountsManager.airbnbIcalUrl.value,
            airbnbReservations = accountsManager.airbnbReservations.value,
            bankPortals = accountsManager.bankPortals.value
        )
    )
    val uiState: StateFlow<JarvisAgentUiState> = _uiState.asStateFlow()

    init {
        taskManager = OfflineTaskManager(
            context = appContext,
            connector = connector,
            onExecuteQueuedAiTask = { queued -> executeQueuedOnlineTask(queued) },
            onTaskAutoCompleted = { completedTask ->
                val msg = AgentMessage(
                    sender = MessageSender.ASSISTANT,
                    text = "Queued task completed:\n${completedTask.resultSummary ?: completedTask.prompt}",
                    engineRoute = AiEngineRoute.GEMINI_CONVERSATION
                )
                _uiState.update { it.copy(messages = it.messages + msg) }
                persistMessage(msg)
                if (shouldSpeakReply()) {
                    voiceEngine?.speak(msg.text, settingsRepo.settings.value)
                }
            }
        )
        offlineEngine = OfflineActionEngine(
            context = appContext,
            bluetoothManager = bluetoothManager,
            wifiManager = wifiManager,
            connector = connector,
            smartHomeManager = smartHomeManager,
            taskManager = taskManager,
            nlpEngine = nlpEngine,
            voiceEngineProvider = { voiceEngine },
            phoneControlManager = phoneControlManager
        )
        // The voice engine now lives in JarvisVoiceService (foreground service).
        // Bind here; onServiceConnected wires the callbacks and starts the
        // wake-word listener when it is enabled.
        bindVoiceService()
        observeAllStreams()
        loadLatestConversation()
        observeChatHistory()
        // P2-13 / background hook: if the queue holds pending tasks, ask the
        // background worker (Slice C) to run them; local flush is the fallback.
        viewModelScope.launch(Dispatchers.IO) {
            val pending = taskManager.tasks.first()
                .count { it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING }
            if (pending > 0) enqueuePendingTasksInBackground()
        }
        // P2-13: morning briefing defaults ON — (re)schedule the daily run.
        viewModelScope.launch(Dispatchers.IO) {
            if (sliceBPrefs.getBoolean(KEY_MORNING_BRIEFING, true)) {
                val hour = sliceBPrefs.getInt(KEY_MORNING_BRIEFING_HOUR, 8)
                val minute = sliceBPrefs.getInt(KEY_MORNING_BRIEFING_MINUTE, 0)
                tryScheduleDailyBackgroundWork(hour, minute, "morning_briefing")
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val apps = connector.listInstalledApps()
            val websites = connector.getConnectedWebsites()
            val googleHome = smartHomeManager.isGoogleHomeInstalled()
            val vaultSecured = accountsManager.isDeviceSecured()
            val airbnb = accountsManager.isAirbnbAppInstalled()
            val bankApps = accountsManager.detectInstalledBankApps(apps)
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    connectedWebsites = websites,
                    googleHomeInstalled = googleHome,
                    vaultDeviceSecured = vaultSecured,
                    airbnbInstalled = airbnb,
                    detectedBankApps = bankApps
                )
            }
            JarvisShieldStateHolder.syncPreference(appContext)
            JarvisShieldStateHolder.scanNowIfStaleAsync(appContext)
            if (JarvisShieldStateHolder.state.value.continuousProtectionEnabled) {
                JarvisShieldStateHolder.startShield(appContext)
            }
            if (_uiState.value.wirelessPermissionsGranted) {
                bluetoothManager.loadBondedDevices()
                wifiManager.refreshActiveConnection()
            }
            aiOrchestrator.warmUpModels()
        }
        viewModelScope.launch {
            creationsRepository.upsertUserProfile(
                displayName = userDisplayName ?: "Sir",
                email = userEmail,
                photoUrl = userPhotoUrl,
                preferredLanguage = settingsRepo.settings.value.language.name
            )
        }
    }

    private fun observeAllStreams() {
        viewModelScope.launch {
            creationsRepository.observeCreations(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            cloudCreationsError = firestoreError?.localizedMessage
                                ?: error.localizedMessage
                                ?: "Unable to sync cloud creations."
                        )
                    }
                }
                .collect { creations ->
                    _uiState.update { it.copy(cloudCreations = creations, cloudCreationsError = null) }
                }
        }
        viewModelScope.launch {
            settingsRepo.settings.collect { s ->
                taskManager.offlineIsolationEnabled = s.offlineIsolationMode
                voiceEngine?.updateSettings(s)
                _uiState.update { it.copy(settings = s) }
            }
        }
        // Voice phase / transcript / RMS streams are collected in
        // collectVoiceStreams() once the voice service is bound.
        viewModelScope.launch { taskManager.isOnline.collect { o -> _uiState.update { it.copy(isOnline = o) } } }
        viewModelScope.launch { taskManager.tasks.collect { t -> _uiState.update { it.copy(tasks = t) } } }
        viewModelScope.launch { taskManager.metrics.collect { m -> _uiState.update { it.copy(taskMetrics = m) } } }
        viewModelScope.launch { nlpEngine.status.collect { st -> _uiState.update { it.copy(nlpStatus = st) } } }
        viewModelScope.launch { wifiManager.activeLink.collect { l -> _uiState.update { it.copy(activeWifiSsid = l?.ssid) } } }
        viewModelScope.launch {
            bluetoothManager.devices.collect { list ->
                _uiState.update { it.copy(bluetoothConnectedCount = list.count { d -> d.connectionStatus == ConnectionStatus.CONNECTED }) }
            }
        }
        viewModelScope.launch { smartHomeManager.devices.collect { d -> _uiState.update { it.copy(smartDevices = d) } } }
        viewModelScope.launch { smartHomeManager.lanNodes.collect { n -> _uiState.update { it.copy(lanSmartNodes = n) } } }
        viewModelScope.launch { smartHomeManager.isScanningLan.collect { sc -> _uiState.update { it.copy(isScanningLan = sc) } } }
        viewModelScope.launch { smartHomeManager.hubConfig.collect { c -> _uiState.update { it.copy(smartHubConfig = c) } } }
        viewModelScope.launch { accountsManager.vaultUnlocked.collect { u -> _uiState.update { it.copy(vaultUnlocked = u) } } }
        viewModelScope.launch { accountsManager.airbnbIcalUrl.collect { u -> _uiState.update { it.copy(airbnbIcalUrl = u) } } }
        viewModelScope.launch { accountsManager.airbnbReservations.collect { r -> _uiState.update { it.copy(airbnbReservations = r) } } }
        viewModelScope.launch { accountsManager.bankPortals.collect { p -> _uiState.update { it.copy(bankPortals = p) } } }
        viewModelScope.launch { phoneControlManager.state.collect { pcs -> _uiState.update { it.copy(phoneControlState = pcs) } } }
        viewModelScope.launch {
            JarvisShieldStateHolder.state.collect { shield ->
                _uiState.update { it.copy(shieldState = shield) }
            }
        }
        viewModelScope.launch {
            JarvisAccessibilityService.isConnected.collect {
                phoneControlManager.refreshState()
            }
        }
    }

    fun toggleEdgeBorderMode() {
        _uiState.update { it.copy(edgeBorderMode = !it.edgeBorderMode) }
    }

    fun refreshPermissions() {
        val wirelessOk = PermissionHelper.hasAllWirelessPermissions(appContext)
        val micOk = PermissionHelper.hasMicrophonePermission(appContext)
        val camOk = PermissionHelper.hasCameraPermission(appContext)
        val notifOk = PermissionHelper.hasNotificationPermission(appContext)
        val missingWireless = PermissionHelper.missingWirelessPermissions(appContext)
        _uiState.update {
            it.copy(
                wirelessPermissionsGranted = wirelessOk,
                micPermissionGranted = micOk,
                cameraPermissionGranted = camOk,
                notificationPermissionGranted = notifOk,
                missingWirelessPermissions = missingWireless
            )
        }
        JarvisShieldStateHolder.scanNowIfStaleAsync(appContext)
        viewModelScope.launch(Dispatchers.IO) {
            phoneControlManager.refreshState()
            val googleHome = smartHomeManager.isGoogleHomeInstalled()
            val airbnb = accountsManager.isAirbnbAppInstalled()
            val vaultSecured = accountsManager.isDeviceSecured()
            _uiState.update {
                it.copy(
                    googleHomeInstalled = googleHome,
                    airbnbInstalled = airbnb,
                    vaultDeviceSecured = vaultSecured
                )
            }
            if (wirelessOk) {
                bluetoothManager.loadBondedDevices()
                wifiManager.refreshActiveConnection()
            }
        }
    }

    // 24/7 Virus Shield & Threat Removal Actions
    fun runDeepVirusScan() {
        JarvisShieldStateHolder.scanNowAsync(appContext)
    }

    fun toggleContinuousShield(enabled: Boolean) {
        JarvisShieldStateHolder.setContinuousEnabled(appContext, enabled)
        if (enabled) {
            JarvisShieldStateHolder.scanNowAsync(appContext)
        }
    }

    fun deleteThreatPackage(packageName: String) {
        runCatching {
            appContext.startActivity(JarvisSecurityEngine.createUninstallIntent(packageName))
        }
    }

    fun deleteNextThreat() {
        val nextThreat = _uiState.value.shieldState.report.highRiskApps.firstOrNull()
            ?: _uiState.value.shieldState.report.cautionApps.firstOrNull()
        if (nextThreat != null) {
            deleteThreatPackage(nextThreat.packageName)
        } else {
            _uiState.update { it.copy(voiceNotice = "No threat apps detected on this device, Sir.") }
        }
    }

    fun trustAppInShield(packageName: String) {
        JarvisSecurityEngine.trustPackage(appContext, packageName)
        JarvisShieldStateHolder.scanNowAsync(appContext)
    }

    fun untrustAppInShield(packageName: String) {
        JarvisSecurityEngine.untrustPackage(appContext, packageName)
        JarvisShieldStateHolder.scanNowAsync(appContext)
    }

    // Full Phone Control & Camera actions
    fun togglePhoneTorch() { phoneControlManager.toggleFlashlight() }
    fun setPhoneBrightness(percent: Int) { phoneControlManager.setBrightnessPercent(percent) }
    fun setPhoneAutoBrightness(enabled: Boolean) { phoneControlManager.setAutoBrightness(enabled) }
    fun setPhoneStreamVolume(streamType: Int, percent: Int) { phoneControlManager.setStreamVolumePercent(streamType, percent) }
    fun setPhoneRingerMode(mode: PhoneRingerMode) { phoneControlManager.setRingerMode(mode) }
    fun dispatchPhoneMediaKey(keyCode: Int) { phoneControlManager.dispatchMediaKey(keyCode) }
    fun executeGlobalPhoneAction(actionName: String) { phoneControlManager.performGlobalNavigation(actionName) }
    fun openPhoneSystemPanel(panel: String) { phoneControlManager.openSystemControlPanel(panel) }
    fun openPhoneDialer(number: String) { phoneControlManager.openDialer(number) }
    fun openPhoneCameraApp(videoMode: Boolean) { phoneControlManager.openCameraApp(videoMode) }
    fun setPhoneQuickTimer(minutes: Int) {
        phoneControlManager.setQuickTimer(minutes)
        // M37 — the big visual countdown reads this from the UI state.
        _uiState.update {
            it.copy(
                quickTimerEndsAtMillis = if (minutes > 0) {
                    System.currentTimeMillis() + minutes * 60_000L
                } else 0L
            )
        }
    }

    /**
     * M57 — clap-to-wake: when enabled, two sharp claps start live voice.
     * Called on resume (and whenever the toggle changes) from MainActivity.
     */
    fun refreshClapListening() {
        val engine = voiceEngine ?: return
        if (_uiState.value.settings.clapToWakeEnabled) {
            engine.startClapListening { startOrInterruptLiveVoice() }
        } else {
            engine.stopBargeInMonitoring()
        }
    }

    fun runAgentAndVoiceCheck(speakResult: Boolean = true) {
        refreshPermissions()
        val report = voiceEngine?.runVoiceDiagnostics(_uiState.value.settings, speakVerification = speakResult)
        _uiState.update {
            it.copy(
                voiceDiagnostic = report,
                voiceNotice = report?.let { r ->
                    "Voice Check: TTS ${if (r.ttsEngineReady) "Ready" else "Pending"} • Mic ${if (r.micPermissionGranted) "OK" else "Needed"} • Vol ${r.mediaVolumePercent}%"
                }
            )
        }
    }

    fun startOrInterruptLiveVoice() {
        refreshPermissions()
        val engine = voiceEngine
        if (engine == null) {
            // The background voice service has not bound yet — bind it and say so.
            bindVoiceService()
            _uiState.update {
                it.copy(voiceNotice = "Starting the voice service — tap the mic again in a moment, Sir.")
            }
            return
        }
        when (engine.phase.value) {
            VoicePhase.SPEAKING -> engine.interruptAndListen()
            VoicePhase.COMMAND_LISTENING -> engine.stopAllListening()
            VoicePhase.IDLE, VoicePhase.WAKE_LISTENING -> engine.startLiveVoiceChat()
        }
    }

    fun onSystemAssistInvoked() {
        refreshPermissions()
        _uiState.update {
            it.copy(
                edgeBorderMode = true,
                voiceNotice = "J.A.R.V.I.S Assistant Active — Ready for your command, Sir."
            )
        }
        if (PermissionHelper.hasMicrophonePermission(appContext)) {
            voiceEngine?.startLiveVoiceChat()
        }
    }

    fun onMicPermissionResult(granted: Boolean, startListeningIfGranted: Boolean, enableWakeIfGranted: Boolean) {
        refreshPermissions()
        if (!granted) {
            _uiState.update { it.copy(voiceNotice = "Microphone permission denied. Grant audio access in Settings.") }
            return
        }
        if (enableWakeIfGranted) toggleWakeWord(true)
        else if (startListeningIfGranted) startOrInterruptLiveVoice()
    }

    fun toggleWakeWord(enabled: Boolean) {
        settingsRepo.setWakeWordEnabled(enabled)
        if (enabled) {
            if (PermissionHelper.hasMicrophonePermission(appContext)) {
                JarvisVoiceService.startWakeService(appContext)
            }
            bindVoiceService()
        } else {
            voiceEngine?.stopWakeWordListener()
            // Keep the service alive only while a live voice session is running.
            if (voiceEngine?.isLiveVoiceActive() != true) {
                JarvisVoiceService.stopVoiceService(appContext)
            }
        }
    }

    fun setLanguage(language: AppLanguage) = settingsRepo.setLanguage(language)
    fun setWakeWord(word: String) = settingsRepo.setWakeWord(word)
    fun setAddressName(name: String) = settingsRepo.setAddressName(name)
    fun setGeminiApiKey(key: String) = settingsRepo.setGeminiApiKey(key)
    fun setOpenAiApiKey(key: String) = settingsRepo.setOpenAiApiKey(key)
    fun setAnthropicApiKey(key: String) = settingsRepo.setAnthropicApiKey(key)
    fun setAppLockEnabled(enabled: Boolean) = settingsRepo.setAppLockEnabled(enabled)
    fun setAppLockPin(pin: String) = settingsRepo.setAppLockPin(pin)
    fun setLiveVoiceChatEnabled(enabled: Boolean) = settingsRepo.setLiveVoiceChatEnabled(enabled)
    fun setVoiceReplyEnabled(enabled: Boolean) {
        settingsRepo.setVoiceReplyEnabled(enabled)
        if (!enabled) voiceEngine?.stopSpeakingOnly()
    }
    fun setSpeechRate(rate: Float) = settingsRepo.setSpeechRate(rate)
    fun setSpeechPitch(pitch: Float) = settingsRepo.setSpeechPitch(pitch)
    fun applyCrystalClearVoicePreset() {
        settingsRepo.setSpeechRate(0.95f)
        settingsRepo.setSpeechPitch(1.0f)
        settingsRepo.setVoiceReplyEnabled(true)
        runAgentAndVoiceCheck(speakResult = true)
    }
    fun setOfflineIsolationMode(enabled: Boolean) {
        settingsRepo.setOfflineIsolationMode(enabled)
        taskManager.offlineIsolationEnabled = enabled
        if (!enabled) taskManager.triggerPendingFlush()
    }
    fun resetSettings() = settingsRepo.resetToDefaults()
    fun toggleVoiceReply() = setVoiceReplyEnabled(!_uiState.value.settings.voiceReplyEnabled)

    fun startNewChat() {
        voiceEngine?.stopLiveVoiceSession()
        aiOrchestrator.resetConversationMemory()
        // B30: a new conversation id — the old conversation stays saved in
        // history and can be reopened from the chat list.
        currentConversationId = UUID.randomUUID().toString()
        sliceBPrefs.edit().putString(KEY_CURRENT_CONVERSATION, currentConversationId).apply()
        _uiState.update {
            it.copy(messages = emptyList(), isProcessing = false, currentConversationId = currentConversationId)
        }
    }

    // ---- B30: chat persistence (Room, on this phone only) ----

    private fun observeChatHistory() {
        viewModelScope.launch { chatDao.observeConversations().collect { list -> _uiState.update { it.copy(conversations = list) } } }
        viewModelScope.launch { reminderDao.observeAllReminders().collect { list -> _uiState.update { it.copy(reminders = list) } } }
        viewModelScope.launch { memoryStore.memories.collect { list -> _uiState.update { it.copy(savedMemories = list) } } }
        viewModelScope.launch {
            _uiState.update { it.copy(routines = routineEngine.listRoutines()) }
        }
        _uiState.update {
            it.copy(
                currentConversationId = currentConversationId,
                morningBriefingEnabled = sliceBPrefs.getBoolean(KEY_MORNING_BRIEFING, true)
            )
        }
    }

    /** On start, load the latest conversation so the chat survives restarts. */
    private fun loadLatestConversation() {
        viewModelScope.launch(Dispatchers.IO) {
            val latestId = runCatching { chatDao.getLatestConversationId() }.getOrNull()
            if (!latestId.isNullOrBlank()) {
                currentConversationId = latestId
                sliceBPrefs.edit().putString(KEY_CURRENT_CONVERSATION, latestId).apply()
                loadConversation(latestId)
            } else {
                _uiState.update { it.copy(currentConversationId = currentConversationId) }
            }
        }
    }

    fun loadConversation(conversationId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val entities = runCatching { chatDao.getMessagesByConversation(conversationId) }.getOrDefault(emptyList())
            val messages = entities.map { entity ->
                AgentMessage(
                    id = entity.id,
                    sender = if (entity.sender == MessageSender.USER.name) MessageSender.USER else MessageSender.ASSISTANT,
                    text = entity.text,
                    timestampMillis = entity.timestampMillis,
                    engineRoute = runCatching { AiEngineRoute.valueOf(entity.engineRoute) }.getOrDefault(AiEngineRoute.GEMINI_CONVERSATION),
                    groundingLinks = ChatMessageJson.decodeLinks(entity.groundingLinksJson),
                    agentSteps = ChatMessageJson.decodeSteps(entity.agentStepsJson),
                    isStreaming = false,
                    isError = entity.isError
                )
            }
            currentConversationId = conversationId
            sliceBPrefs.edit().putString(KEY_CURRENT_CONVERSATION, conversationId).apply()
            _uiState.update {
                it.copy(messages = messages, isProcessing = false, currentConversationId = conversationId)
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            chatDao.deleteConversation(conversationId)
            if (conversationId == currentConversationId) {
                // Deleting the open chat starts a fresh one; history keeps the rest.
                currentConversationId = UUID.randomUUID().toString()
                sliceBPrefs.edit().putString(KEY_CURRENT_CONVERSATION, currentConversationId).apply()
                _uiState.update {
                    it.copy(messages = emptyList(), isProcessing = false, currentConversationId = currentConversationId)
                }
            }
        }
    }

    /** Upsert one message into Room. Streaming updates overwrite the same id. */
    private fun persistMessage(message: AgentMessage) {
        val conversationId = currentConversationId
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                chatDao.upsert(
                    ChatMessageEntity(
                        id = message.id,
                        conversationId = conversationId,
                        sender = message.sender.name,
                        text = message.text,
                        timestampMillis = message.timestampMillis,
                        engineRoute = message.engineRoute.name,
                        isError = message.isError,
                        groundingLinksJson = ChatMessageJson.encodeLinks(message.groundingLinks),
                        agentStepsJson = ChatMessageJson.encodeSteps(message.agentSteps)
                    )
                )
            }
        }
    }

    // ---- B20: regenerate / retry / feedback ----

    /** Regenerate: resend the last user message, dropping its old reply. */
    fun regenerateLastReply() {
        val messages = _uiState.value.messages
        val lastUserIndex = messages.indexOfLast { it.sender == MessageSender.USER }
        if (lastUserIndex < 0) return
        val lastUserText = messages[lastUserIndex].text
        val lastUserTime = messages[lastUserIndex].timestampMillis
        stopGeneration()
        viewModelScope.launch(Dispatchers.IO) {
            chatDao.deleteMessagesAfter(currentConversationId, lastUserTime)
        }
        _uiState.update { it.copy(messages = it.messages.subList(0, lastUserIndex + 1)) }
        sendMessage(lastUserText)
    }

    /** Retry a failed (error) assistant message by resending its user prompt. */
    fun retryMessage(messageId: String) {
        val messages = _uiState.value.messages
        val index = messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        val userIndex = (index downTo 0).firstOrNull { messages[it].sender == MessageSender.USER } ?: return
        val userText = messages[userIndex].text
        val userTime = messages[userIndex].timestampMillis
        stopGeneration()
        viewModelScope.launch(Dispatchers.IO) {
            chatDao.deleteMessagesAfter(currentConversationId, userTime)
        }
        _uiState.update { it.copy(messages = it.messages.subList(0, userIndex + 1)) }
        sendMessage(userText)
    }

    /** Thumbs up / down on an assistant message (kept in this session). */
    fun setMessageFeedback(messageId: String, liked: Boolean) {
        _uiState.update { state ->
            state.copy(messageFeedback = state.messageFeedback + (messageId to liked))
        }
    }

    // ---- P1-13: reminders / todos ----

    fun addReminder(text: String, remindAtMillis: Long, isRecurring: Boolean = false): ReminderEntity? {
        val clean = text.trim()
        if (clean.isBlank()) return null
        val entity = ReminderEntity(
            id = UUID.randomUUID().toString(),
            text = clean,
            remindAtMillis = remindAtMillis,
            isRecurring = isRecurring
        )
        viewModelScope.launch(Dispatchers.IO) { reminderDao.upsert(entity) }
        return entity
    }

    fun completeReminder(id: String) {
        viewModelScope.launch(Dispatchers.IO) { reminderDao.setCompleted(id, true) }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch(Dispatchers.IO) { reminderDao.deleteReminderById(id) }
    }

    /** Reminders due by [upToMillis] — used by the morning briefing. */
    suspend fun getDueReminders(upToMillis: Long = System.currentTimeMillis()): List<ReminderEntity> =
        runCatching { reminderDao.getDueReminders(upToMillis) }.getOrDefault(emptyList())

    // ---- P2-17: routines ----

    fun saveRoutine(trigger: String, action: String, hourOfDay: Int, minute: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            routineEngine.saveRoutine(trigger, action, hourOfDay, minute)
            _uiState.update { it.copy(routines = routineEngine.listRoutines()) }
        }
    }

    fun setRoutineEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            routineEngine.setRoutineEnabled(id, enabled)
            _uiState.update { it.copy(routines = routineEngine.listRoutines()) }
        }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            routineEngine.deleteRoutine(id)
            _uiState.update { it.copy(routines = routineEngine.listRoutines()) }
        }
    }

    /** Time-based routines due right now (called by Slice C's worker). */
    fun checkDueRoutines(): List<String> = routineEngine.checkDue(appContext)

    // ---- P1-15: today's news (existing research route, short summary) ----

    fun refreshTodayNews() {
        if (!taskManager.canExecuteOnlineNow()) return
        if (_uiState.value.todayNewsSummary != null) return
        viewModelScope.launch {
            val settings = _uiState.value.settings
            var summary: String? = null
            runCatching {
                aiOrchestrator.streamConversation(
                    prompt = "আজকের প্রধান খবরগুলো সংক্ষেপে জানাও",
                    settings = settings,
                    forceResearch = true
                ).collect { event ->
                    if (event is StreamChatEvent.Complete) summary = event.fullText
                }
            }
            summary?.takeIf { it.isNotBlank() }?.let { text ->
                _uiState.update { it.copy(todayNewsSummary = text) }
            }
        }
    }

    // ---- P2-13: scheduled morning briefing hook (Slice C wires the toggle) ----

    /**
     * Enables/disables the daily morning briefing. Persists the choice and,
     * when Slice C's [JarvisBackgroundWork] is present, schedules it through
     * JarvisBackgroundWork.scheduleDaily(context, hour, minute, task).
     */
    fun setMorningBriefingEnabled(enabled: Boolean, hour: Int = 8, minute: Int = 0) {
        sliceBPrefs.edit()
            .putBoolean(KEY_MORNING_BRIEFING, enabled)
            .putInt(KEY_MORNING_BRIEFING_HOUR, hour)
            .putInt(KEY_MORNING_BRIEFING_MINUTE, minute)
            .apply()
        _uiState.update { it.copy(morningBriefingEnabled = enabled) }
        if (enabled) {
            tryScheduleDailyBackgroundWork(hour, minute, "morning_briefing")
        }
    }

    /** Builds the morning briefing text: greeting + due reminders + news. */
    suspend fun buildMorningBriefingText(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "Good morning, Sir."
            in 12..16 -> "Good afternoon, Sir."
            in 17..20 -> "Good evening, Sir."
            else -> "Good morning, Sir."
        }
        val lines = mutableListOf(greeting)
        val due = getDueReminders(System.currentTimeMillis() + 12 * 60 * 60 * 1000L)
        if (due.isNotEmpty()) {
            lines.add("Reminders for you:")
            due.forEach { lines.add("• ${it.text}") }
        } else {
            lines.add("No reminders due this morning.")
        }
        _uiState.value.todayNewsSummary?.takeIf { it.isNotBlank() }?.let { news ->
            lines.add("Today's headlines in short: ${news.take(400)}")
        }
        wellbeingNudgeIfNeeded(batteryPct = -1, hour = hour, sessionMinutes = 0)?.let { lines.add(it) }
        return lines.joinToString("\n")
    }

    /** Shows (and speaks, when voice replies are on) the morning briefing now. */
    fun runMorningBriefingNow() {
        viewModelScope.launch {
            val text = buildMorningBriefingText()
            _uiState.update { it.copy(morningBriefingText = text) }
            appendAssistantMessage(text, AiEngineRoute.GEMINI_CONVERSATION)
        }
    }

    // ---- Background hook (item 16): pending queue -> Slice C worker ----

    /**
     * When the queue holds pending tasks, ask the background worker to
     * run them (JarvisBackgroundWork.enqueuePendingTasks, Slice C).
     * Falls back to the local flush when that worker throws.
     */
    fun enqueuePendingTasksInBackground() {
        runCatching { JarvisBackgroundWork.enqueuePendingTasks(appContext) }
            .onFailure { taskManager.triggerPendingFlush() }
    }

    private fun tryScheduleDailyBackgroundWork(hour: Int, minute: Int, task: String): Boolean =
        runCatching {
            JarvisBackgroundWork.scheduleDaily(appContext, hour, minute, task)
            true
        }.getOrDefault(false)

    // ---- Slice A contract (merged) ----
    //
    // The orchestrator (Slice A) now provides isCalendarRequest /
    // handleCalendarRequest / evaluateCalculation / wellbeingNudgeIfNeeded.
    // The ViewModel fast-path below delegates to it first and falls back
    // to the local handling for cases the orchestrator does not cover
    // (e.g. "আজকের কাজ" reminders summary, Bangla-digit maths).

    /** P1-22 — dedicated calculation tool (no brain round-trip). */
    fun evaluateCalculation(text: String): String? =
        aiOrchestrator.evaluateCalculation(text) ?: localEvaluateCalculation(text)

    private fun localEvaluateCalculation(text: String): String? {
        val normalized = text.trim().lowercase(Locale.getDefault())
            .replace('০', '0').replace('১', '1').replace('২', '2')
            .replace('৩', '3').replace('৪', '4').replace('৫', '5')
            .replace('৬', '6').replace('৭', '7').replace('৮', '8')
            .replace('৯', '9').replace('×', '*').replace('÷', '/')
        // "20% of 500" / "৫০০ এর ২০%"
        Regex("""(\d+(?:\.\d+)?)\s*%\s*of\s+(\d+(?:\.\d+)?)""").find(normalized)?.let { m ->
            val pct = m.groupValues[1].toDoubleOrNull() ?: return null
            val base = m.groupValues[2].toDoubleOrNull() ?: return null
            return "${formatNumber(pct)}% of ${formatNumber(base)} = ${formatNumber(pct * base / 100.0)}"
        }
        Regex("""(\d+(?:\.\d+)?)\s*এর\s*(\d+(?:\.\d+)?)\s*%""").find(normalized)?.let { m ->
            val base = m.groupValues[1].toDoubleOrNull() ?: return null
            val pct = m.groupValues[2].toDoubleOrNull() ?: return null
            return "${formatNumber(base)} এর ${formatNumber(pct)}% = ${formatNumber(pct * base / 100.0)}"
        }
        val expr = normalized
            .removePrefix("calculate").removePrefix("calc").removePrefix("হিসাব করো")
            .removePrefix("হিসাব").removePrefix("কত").removePrefix("what is")
            .removePrefix("what's").trim()
        if (!Regex("""^[0-9+\-*/%().\s]+$""").matches(expr)) return null
        if (!expr.any { it in "+-*/%" }) return null
        if (expr.count { it.isDigit() } < 2) return null
        val value = runCatching { evalArithmetic(expr) }.getOrNull() ?: return null
        if (!value.isFinite()) return null
        return "$expr = ${formatNumber(value)}"
    }

    private fun formatNumber(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else "%.2f".format(value)

    /** Tiny shunting-yard evaluator for + - * / % and parentheses. */
    private fun evalArithmetic(expr: String): Double {
        val tokens = Regex("""\d+(?:\.\d+)?|[+\-*/%()]""").findAll(expr.replace(" ", "")).map { it.value }.toList()
        val values = ArrayDeque<Double>()
        val ops = ArrayDeque<Char>()
        fun precedence(op: Char): Int = when (op) {
            '+', '-' -> 1
            '*', '/', '%' -> 2
            else -> 0
        }
        fun applyOp() {
            val op = ops.removeLast()
            val b = values.removeLast()
            val a = values.removeLast()
            values.addLast(
                when (op) {
                    '+' -> a + b
                    '-' -> a - b
                    '*' -> a * b
                    '/' -> a / b
                    '%' -> a % b
                    else -> throw IllegalArgumentException("bad op $op")
                }
            )
        }
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            when {
                token[0].isDigit() -> values.addLast(token.toDouble())
                token == "(" -> ops.addLast('(')
                token == ")" -> {
                    while (ops.isNotEmpty() && ops.last() != '(') applyOp()
                    if (ops.isEmpty()) throw IllegalArgumentException("mismatched paren")
                    ops.removeLast()
                }
                token.length == 1 && token[0] in "+-*/%" -> {
                    // Leading minus = negative number.
                    if (token == "-" && (i == 0 || tokens[i - 1] in listOf("(", "+", "-", "*", "/", "%"))) {
                        val next = tokens.getOrNull(i + 1) ?: throw IllegalArgumentException("dangling minus")
                        values.addLast(-next.toDouble())
                        i += 2
                        continue
                    }
                    while (ops.isNotEmpty() && ops.last() != '(' && precedence(ops.last()) >= precedence(token[0])) applyOp()
                    ops.addLast(token[0])
                }
                else -> throw IllegalArgumentException("bad token $token")
            }
            i++
        }
        while (ops.isNotEmpty()) {
            if (ops.last() == '(') throw IllegalArgumentException("mismatched paren")
            applyOp()
        }
        if (values.size != 1) throw IllegalArgumentException("bad expression")
        return values.last()
    }

    /** P1-20 — wellbeing nudge. Null means nothing to say. Battery -1 = unknown. */
    fun wellbeingNudgeIfNeeded(batteryPct: Int, hour: Int, sessionMinutes: Long): String? =
        aiOrchestrator.wellbeingNudgeIfNeeded(batteryPct, hour, sessionMinutes)

    private fun isGreeting(text: String): Boolean {
        val t = text.trim().lowercase(Locale.getDefault())
        return t in setOf(
            "hi", "hello", "hey", "hey jarvis", "hello jarvis", "hi jarvis",
            "সালাম", "আসসালামু আলাইকুম", "আসসালামু", "হাই", "হ্যালো",
            "good morning", "good afternoon", "good evening",
            "শুভ সকাল", "শুভ বিকাল", "শুভ সন্ধ্যা", "শুভ রাত্রি"
        )
    }

    /** P1-20 — greetings are answered directly, with the time-of-day greeting. */
    private fun greetingReply(text: String): String? {
        if (!isGreeting(text)) return null
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val bangla = text.any { it.code in 0x0980..0x09FF }
        val greeting = when (hour) {
            in 5..11 -> if (bangla) "শুভ সকাল" else "Good morning"
            in 12..16 -> if (bangla) "শুভ দুপুর" else "Good afternoon"
            in 17..20 -> if (bangla) "শুভ সন্ধ্যা" else "Good evening"
            else -> if (bangla) "শুভ রাত্রি" else "Good evening"
        }
        val base = if (bangla) "$greeting, Sir। কী করতে পারি?" else "$greeting, Sir. How can I help?"
        val sessionMinutes = if (sessionStartMillis == 0L) 0L else (System.currentTimeMillis() - sessionStartMillis) / 60_000L
        val nudge = wellbeingNudgeIfNeeded(batteryPct = -1, hour = hour, sessionMinutes = sessionMinutes)
        return if (nudge != null) "$base\n$nudge" else base
    }

    /** Calendar request — orchestrator (real calendar) or today's reminders + pending queue tasks. */
    fun isCalendarRequest(text: String): Boolean {
        if (aiOrchestrator.isCalendarRequest(text)) return true
        val t = text.lowercase(Locale.getDefault())
        return listOf(
            "calendar", "ক্যালেন্ডার", "আজকের কাজ", "আজ কী কী আছে", "আজকের সূচি",
            "today's schedule", "what's on today", "what is on today",
            "আমার আজকের কাজ", "আজ কি কি আছে"
        ).any { t.contains(it) }
    }

    fun handleCalendarRequest(context: Context, text: String): String {
        if (aiOrchestrator.isCalendarRequest(text)) {
            return aiOrchestrator.handleCalendarRequest(context, text)
        }
        val today = _uiState.value.reminders.filter { !it.isCompleted }
        val pending = _uiState.value.tasks.filter {
            it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING
        }
        if (today.isEmpty() && pending.isEmpty()) {
            return "Nothing scheduled for today, Sir — your calendar is clear."
        }
        val lines = mutableListOf("Today, Sir:")
        today.forEach { lines.add("• ${it.text}") }
        pending.forEach { lines.add("• Queued task: ${it.prompt}") }
        return lines.joinToString("\n")
    }

    // ---- P1-13: reminder intent parsing ----

    private data class ParsedReminder(val text: String, val remindAtMillis: Long)

    private fun parseReminderRequest(prompt: String): ParsedReminder? {
        val lower = prompt.lowercase(Locale.getDefault())
        val trigger = listOf("মনে করিয়ে দিও", "মনে করিয়ে দাও", "মনে করিয়ে দিবে", "remind me to", "remind me", "set a reminder")
            .firstOrNull { lower.contains(it) } ?: return null
        fun at(hour: Int, minute: Int, addDays: Int = 0): Long {
            val cal = Calendar.getInstance()
            if (addDays > 0) cal.add(Calendar.DAY_OF_YEAR, addDays)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }
        val minutesMatch = Regex("""(\d+)\s*(মিনিট|minute)""").find(lower)
        val hoursMatch = Regex("""(\d+)\s*(ঘণ্টা|hour)""").find(lower)
        val remindAt = when {
            lower.contains("কাল সকালে") || lower.contains("tomorrow morning") -> at(8, 0, addDays = 1)
            lower.contains("কাল") || lower.contains("tomorrow") -> at(9, 0, addDays = 1)
            lower.contains("আগামীকাল সকালে") -> at(8, 0, addDays = 1)
            lower.contains("আজ সন্ধ্যায়") || lower.contains("আজ সন্ধ্যা") || lower.contains("tonight") -> at(19, 0)
            lower.contains("আজ রাতে") -> at(21, 0)
            lower.contains("সকালে") || lower.contains("in the morning") -> at(8, 0)
            lower.contains("দুপুরে") || lower.contains("at noon") -> at(13, 0)
            lower.contains("বিকেলে") || lower.contains("in the afternoon") -> at(17, 0)
            minutesMatch != null -> System.currentTimeMillis() + (minutesMatch.groupValues[1].toLongOrNull() ?: 0L) * 60_000L
            hoursMatch != null -> System.currentTimeMillis() + (hoursMatch.groupValues[1].toLongOrNull() ?: 0L) * 3_600_000L
            else -> at(8, 0, addDays = 1)
        }
        var task = prompt
        // Strip the trigger phrase and the time phrase, keeping the actual task.
        val triggerIndex = lower.indexOf(trigger)
        task = if (triggerIndex >= 0) {
            val before = prompt.substring(0, triggerIndex).trim()
            val after = prompt.substring(triggerIndex + trigger.length).trim()
            (if (before.isNotBlank()) before else after)
        } else prompt
        listOf(
            "কাল সকালে", "tomorrow morning", "আগামীকাল সকালে", "কাল", "tomorrow",
            "আজ সন্ধ্যায়", "আজ সন্ধ্যা", "tonight", "আজ রাতে", "সকালে",
            "in the morning", "দুপুরে", "at noon", "বিকেলে", "in the afternoon"
        ).forEach { phrase ->
            task = task.replace(phrase, "", ignoreCase = true)
        }
        task = task.replace(Regex("""\d+\s*(মিনিট|minute|ঘণ্টা|hour)s?\s*(পর|later)?"""), "")
            .replace("পর", "").trim().trimStart(':', ',', '—', '-').trim()
        if (task.isBlank()) task = "মনে করিয়ে দেওয়া"
        return ParsedReminder(task, remindAt)
    }

    private fun isRememberRequest(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.getDefault())
        return lower.contains("মনে রেখো") || lower.contains("মনে রাখো") ||
            lower.contains("remember that") || lower.startsWith("remember ")
    }

    /**
     * M31 — spoken rules. "When I say X, do Y" / "every time I say X, do Y"
     * becomes a standing rule (fed to the brain on every prompt).
     * "Every day at HH:mm, do Y" becomes a time routine.
     */
    private sealed class SpokenRule {
        data class Standing(val text: String) : SpokenRule()
        data class Daily(val trigger: String, val action: String, val hour: Int, val minute: Int) : SpokenRule()
    }

    private fun parseSpokenRule(prompt: String): SpokenRule? {
        val lower = prompt.lowercase(Locale.getDefault())
        val dailyMatch = Regex(
            """every day at\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\s*,?\s*(?:do|then|give|tell|send|open|play|remind)?\s*(.+)"""
        ).find(lower)
        if (dailyMatch != null) {
            var hour = dailyMatch.groupValues[1].toIntOrNull() ?: return null
            val minute = dailyMatch.groupValues[2].toIntOrNull() ?: 0
            val amPm = dailyMatch.groupValues[3]
            if (amPm == "pm" && hour < 12) hour += 12
            if (amPm == "am" && hour == 12) hour = 0
            if (hour !in 0..23 || minute !in 0..59) return null
            val action = dailyMatch.groupValues[4].trim()
            if (action.isBlank()) return null
            return SpokenRule.Daily("every day at $hour:${"%02d".format(minute)}", action, hour, minute)
        }
        val whenMatch = Regex(
            """(?:when i say|every time i say|whenever i say)\s+["']?(.+?)["']?\s*,?\s*(?:do|then|give|tell|send|open|play|remind)\s+(.+)"""
        ).find(lower)
        if (whenMatch != null) {
            val trigger = whenMatch.groupValues[1].trim()
            val action = whenMatch.groupValues[2].trim()
            if (trigger.isBlank() || action.isBlank()) return null
            return SpokenRule.Standing("When I say \"$trigger\", $action.")
        }
        return null
    }

    private fun extractMemoryFact(prompt: String): String {
        var fact = prompt.trim()
        listOf("মনে রেখো", "মনে রাখো", "remember that", "remember").forEach { phrase ->
            val idx = fact.lowercase(Locale.getDefault()).indexOf(phrase)
            if (idx >= 0) fact = (fact.substring(0, idx) + fact.substring(idx + phrase.length)).trim()
        }
        return fact.trimStart(':', ',', '—', '-').trim()
    }

    fun speak(text: String) {
        voiceEngine?.speak(text, _uiState.value.settings)
    }

    /** Stops a generating answer (used by the stop button). */
    fun stopGeneration() {
        sendJob?.cancel()
        sendJob = null
        voiceEngine?.stopSpeakingOnly()
        _uiState.update { state ->
            state.copy(
                isProcessing = false,
                messages = state.messages.map { if (it.isStreaming) it.copy(isStreaming = false) else it }
            )
        }
    }

    /** Speak a reply out loud when voice replies are on, or during a live voice chat. */
    private fun shouldSpeakReply(): Boolean =
        _uiState.value.settings.voiceReplyEnabled || (voiceEngine?.isLiveVoiceActive() == true)

    fun sendMessage(rawInput: String, attachedImage: Bitmap? = null) {
        val prompt = rawInput.trim()
        if (prompt.isEmpty() && attachedImage == null) return
        // Ignore rapid double-sends while a reply is still streaming.
        if (sendJob?.isActive == true) return

        val displayPrompt = prompt.ifEmpty { "Analyze this image cleanly, Sir." }
        val userMsg = AgentMessage(
            sender = MessageSender.USER,
            text = displayPrompt,
            attachedBitmap = attachedImage
        )
        if (sessionStartMillis == 0L) sessionStartMillis = System.currentTimeMillis()
        _uiState.update { it.copy(messages = it.messages + userMsg, isProcessing = true) }
        persistMessage(userMsg)

        sendJob = viewModelScope.launch {
            val settings = _uiState.value.settings
            if (attachedImage != null) {
                if (!taskManager.canExecuteOnlineNow()) {
                    appendAssistantMessage(
                        text = "Offline right now — Privacy-Safe Vision requires an internet connection to analyze images via Gemini Vision.",
                        route = AiEngineRoute.GEMINI_VISION,
                        isError = true
                    )
                    return@launch
                }
                _uiState.update { it.copy(activeEngineRoute = AiEngineRoute.GEMINI_VISION) }
                val res = aiOrchestrator.analyzeImage(attachedImage, displayPrompt, settings)
                res.onSuccess { analysis ->
                    appendAssistantMessage(analysis, AiEngineRoute.GEMINI_VISION)
                }.onFailure { err ->
                    appendAssistantMessage(
                        text = friendlyMediaError(),
                        route = AiEngineRoute.GEMINI_VISION,
                        isError = true
                    )
                }
                return@launch
            }

            // 0a. Greetings are answered directly (P1-20), never routed to the brain.
            greetingReply(prompt)?.let { greeting ->
                appendAssistantMessage(greeting, AiEngineRoute.LOCAL_OFFLINE_NLP)
                return@launch
            }

            // 0b. P2-6 — "মনে রেখো..." saves a long-term memory (phone only).
            if (isRememberRequest(prompt)) {
                val fact = extractMemoryFact(prompt)
                val saved = memoryStore.remember(fact)
                appendAssistantMessage(
                    text = if (saved != null) "Noted, Sir — I will remember: \"$fact\"." else "Sorry, Sir — there was nothing clear to remember in that.",
                    route = AiEngineRoute.LOCAL_OFFLINE_NLP
                )
                return@launch
            }

            // 0c. P1-13 — "আমাকে কাল সকালে মনে করিয়ে দিও" saves a reminder.
            parseReminderRequest(prompt)?.let { parsed ->
                addReminder(parsed.text, parsed.remindAtMillis)
                val whenText = SimpleDateFormat("EEEE, h:mm a", Locale.getDefault())
                    .format(Date(parsed.remindAtMillis))
                appendAssistantMessage(
                    text = "Done, Sir — I will remind you about \"${parsed.text}\" on $whenText.",
                    route = AiEngineRoute.LOCAL_OFFLINE_NLP
                )
                return@launch
            }

            // 0d. P1-22 — calculations are answered by the local tool, not the brain.
            evaluateCalculation(prompt)?.let { answer ->
                appendAssistantMessage(answer, AiEngineRoute.LOCAL_OFFLINE_NLP)
                return@launch
            }

            // 0e. Calendar requests — today's reminders + queued tasks.
            if (isCalendarRequest(prompt)) {
                appendAssistantMessage(
                    handleCalendarRequest(appContext, prompt),
                    AiEngineRoute.LOCAL_OFFLINE_NLP
                )
                return@launch
            }

            // 0f-a. M22 — "go to sleep" / "wake up" sleep mode.
            val lowerPrompt = prompt.lowercase(Locale.getDefault())
            if (lowerPrompt.contains("go to sleep")) {
                appContext.getSharedPreferences("jarvis_sleep_mode", Context.MODE_PRIVATE)
                    .edit().putBoolean("enabled", true).apply()
                appendAssistantMessage(
                    text = "Sleeping, Sir — say the wake word when you need me.",
                    route = AiEngineRoute.LOCAL_OFFLINE_NLP
                )
                return@launch
            }
            if (lowerPrompt == "wake up" || lowerPrompt.startsWith("wake up ")) {
                appContext.getSharedPreferences("jarvis_sleep_mode", Context.MODE_PRIVATE)
                    .edit().putBoolean("enabled", false).apply()
                appendAssistantMessage(
                    text = "Awake, Sir. How can I help?",
                    route = AiEngineRoute.LOCAL_OFFLINE_NLP
                )
                return@launch
            }

            // 0f-b. M28 — write-actions safety gate: destructive device
            // actions are refused while write actions are off.
            val destructiveVerbs = listOf("delete", "uninstall", "wipe", "transfer money", "send money", "pay ")
            if (!JarvisSafetyGate.isWriteAllowed(appContext) &&
                destructiveVerbs.any { lowerPrompt.contains(it) }
            ) {
                appendAssistantMessage(
                    text = "Write actions are off, Sir — enable them in Jarvis Lab → System → Safety → Allow write actions, and I will do it.",
                    route = AiEngineRoute.LOCAL_OFFLINE_NLP
                )
                return@launch
            }

            // 0f-c. M31 — spoken rules: "when I say X, do Y" becomes a
            // standing rule; "every day at HH:mm, do Y" becomes a routine.
            parseSpokenRule(prompt)?.let { rule ->
                when (rule) {
                    is SpokenRule.Standing -> {
                        val existing = _uiState.value.settings.standingRules
                        val combined = if (existing.isBlank()) rule.text else "$existing\n${rule.text}"
                        settingsRepo.setStandingRules(combined)
                        appendAssistantMessage(
                            text = "Understood, Sir — from now on: ${rule.text}",
                            route = AiEngineRoute.LOCAL_OFFLINE_NLP
                        )
                    }
                    is SpokenRule.Daily -> {
                        routineEngine.saveRoutine(rule.trigger, rule.action, rule.hour, rule.minute)
                        _uiState.update { it.copy(routines = routineEngine.listRoutines()) }
                        appendAssistantMessage(
                            text = "Done, Sir — every day at ${rule.hour}:${"%02d".format(rule.minute)} I will: ${rule.action}",
                            route = AiEngineRoute.LOCAL_OFFLINE_NLP
                        )
                    }
                }
                return@launch
            }

            // 0f. P2-6 — relevant saved memories go to the brain as context
            // (only memories the user asked to be remembered).
            val relevantMemories = memoryStore.findRelevant(prompt)
            val brainPrompt = if (relevantMemories.isNotEmpty()) {
                "Things to remember about the user (only what he asked me to remember):\n" +
                    relevantMemories.joinToString("\n") { "- ${it.fact}" } +
                    "\n\nUser message: $prompt"
            } else {
                prompt
            }

            // 1. Try deterministic multi-step compound offline actions first
            val compoundAction = runCatching { offlineEngine.tryCompoundLocalAction(prompt, settings) }.getOrNull()
            if (compoundAction != null) {
                val (steps, res) = compoundAction
                appendAssistantMessage(
                    text = res.responseText,
                    route = AiEngineRoute.LOCAL_OFFLINE_NLP,
                    shortcut = res.shortcut,
                    agentSteps = steps
                )
                return@launch
            }

            // 2. Try single deterministic offline action (only if not a multi-clause compound goal)
            if (!offlineEngine.isCompoundGoalPrompt(prompt)) {
                val localAction = runCatching { offlineEngine.tryLocalAction(prompt, settings) }.getOrNull()
                if (localAction != null) {
                    appendAssistantMessage(
                        text = localAction.responseText,
                        route = AiEngineRoute.LOCAL_OFFLINE_NLP,
                        shortcut = localAction.shortcut,
                        agentSteps = listOf(localAction.responseText.lineSequence().firstOrNull().orEmpty().take(90))
                    )
                    return@launch
                }
            }

            // 3. Multi-AI Orchestrator & Autonomous Agent Routing
            val route = runCatching { aiOrchestrator.selectRoute(prompt, hasImage = false) }.getOrElse { AiEngineRoute.GEMINI_RESEARCH }
            _uiState.update { it.copy(activeEngineRoute = route) }

            if (!taskManager.canExecuteOnlineNow()) {
                val queuedType = when (route) {
                    AiEngineRoute.WEB_ARCHITECT -> TaskType.WEB_BUILD
                    AiEngineRoute.LIVE_DISCOVERY -> if (prompt.contains("price", true) || prompt.contains("দাম")) TaskType.PRICE_FINDER else TaskType.APP_DISCOVERY
                    else -> TaskType.AI_QUERY
                }
                taskManager.enqueuePendingTask(
                    prompt = prompt,
                    taskType = queuedType,
                    targetValue = prompt,
                    intentName = route.name,
                    confidence = 0.9f
                )
                appendAssistantMessage(
                    text = "Offline right now, Sir. Queued \"$prompt\" (${route.badgeLabel}) in your Persistent Task Queue — it will auto-execute as soon as internet reconnects.",
                    route = AiEngineRoute.LOCAL_OFFLINE_NLP,
                    shortcut = AgentActionShortcut("View Task Queue", AgentRoute.QUEUE)
                )
                return@launch
            }

            when (route) {
                AiEngineRoute.GEMINI_VIDEO_STUDIO -> {
                    val voiceName = _uiState.value.selectedVoiceName
                    _uiState.update { it.copy(videoGenState = VideoGenUiState.Loading(prompt, "1/4 Directing storyboard…")) }
                    val videoRes = aiOrchestrator.generateVideo(
                        context = appContext,
                        prompt = prompt,
                        voiceName = voiceName,
                        settings = settings,
                        onProgress = { stage ->
                            _uiState.update { it.copy(videoGenState = VideoGenUiState.Loading(prompt, stage)) }
                        }
                    )
                    videoRes.onSuccess { vid ->
                        _uiState.update {
                            it.copy(
                                videoGenState = VideoGenUiState.Success(
                                    videoFilePath = vid.videoFile.absolutePath,
                                    thumbnail = vid.thumbnail,
                                    title = vid.title,
                                    summary = vid.summary,
                                    voiceName = vid.voiceName,
                                    prompt = prompt,
                                    durationSec = vid.durationSeconds
                                )
                            )
                        }
                        creationsRepository.saveCreation(
                            mediaType = CreationMediaType.VIDEO,
                            prompt = prompt,
                            title = vid.title,
                            summary = vid.summary,
                            modelUsed = "gemini-3.8-flash + nano-banana-2.1",
                            voiceName = vid.voiceName,
                            durationSeconds = vid.durationSeconds,
                            localFilePath = vid.videoFile.absolutePath
                        )
                        appendAssistantMessage(
                            text = "Generated 720p MP4 AI Video \"${vid.title}\" (${vid.durationSeconds}s) with ${vid.voiceName} voiceover:\n${vid.summary}",
                            route = AiEngineRoute.GEMINI_VIDEO_STUDIO,
                            bitmap = vid.thumbnail,
                            attachedVideoPath = vid.videoFile.absolutePath,
                            mediaTitle = vid.title,
                            shortcut = AgentActionShortcut("Open Video Studio", AgentRoute.STUDIO)
                        )
                    }.onFailure { err ->
                        _uiState.update { it.copy(videoGenState = VideoGenUiState.Error(friendlyMediaError())) }
                        appendAssistantMessage(
                            text = friendlyMediaError(),
                            route = AiEngineRoute.GEMINI_VIDEO_STUDIO,
                            isError = true
                        )
                    }
                }
                AiEngineRoute.GEMINI_AUDIO_STUDIO -> {
                    val voiceName = _uiState.value.selectedVoiceName
                    _uiState.update { it.copy(audioGenState = AudioGenUiState.Loading(prompt, voiceName)) }
                    val audioRes = aiOrchestrator.generateAudio(
                        context = appContext,
                        promptOrScript = prompt,
                        voiceName = voiceName
                    )
                    audioRes.onSuccess { aud ->
                        _uiState.update {
                            it.copy(
                                audioGenState = AudioGenUiState.Success(
                                    audioFilePath = aud.audioFile.absolutePath,
                                    mimeType = aud.mimeType,
                                    voiceName = aud.voiceName,
                                    prompt = prompt,
                                    durationSec = aud.durationSeconds
                                )
                            )
                        }
                        creationsRepository.saveCreation(
                            mediaType = CreationMediaType.AUDIO,
                            prompt = prompt,
                            title = "Voice: ${aud.voiceName}",
                            summary = prompt.take(180),
                            modelUsed = "gemini-3.1-flash-tts-preview",
                            voiceName = aud.voiceName,
                            durationSeconds = aud.durationSeconds,
                            localFilePath = aud.audioFile.absolutePath
                        )
                        appendAssistantMessage(
                            text = "Synthesized neural AI voice audio (${aud.voiceName} • ${aud.durationSeconds}s) for: \"$prompt\"",
                            route = AiEngineRoute.GEMINI_AUDIO_STUDIO,
                            attachedAudioPath = aud.audioFile.absolutePath,
                            mediaTitle = "Voice ${aud.voiceName} • ${aud.durationSeconds}s",
                            shortcut = AgentActionShortcut("Open Audio Studio", AgentRoute.STUDIO)
                        )
                    }.onFailure { err ->
                        _uiState.update { it.copy(audioGenState = AudioGenUiState.Error(friendlyMediaError())) }
                        appendAssistantMessage(
                            text = friendlyMediaError(),
                            route = AiEngineRoute.GEMINI_AUDIO_STUDIO,
                            isError = true
                        )
                    }
                }
                AiEngineRoute.NANO_BANANA_IMAGE -> {
                    val ratioLabel = _uiState.value.selectedAspectRatioName
                    val ratio = aspectRatioFromLabel(ratioLabel)
                    val imgRes = aiOrchestrator.generateImage(prompt, aspectRatio = ratio)
                    imgRes.onSuccess { bmp ->
                        val file = runCatching { JarvisMediaComposer.saveBitmapToFile(appContext, bmp) }.getOrNull()
                        _uiState.update { it.copy(mediaGenState = MediaGenUiState.Success(bmp, prompt, file?.absolutePath)) }
                        creationsRepository.saveCreation(
                            mediaType = CreationMediaType.IMAGE,
                            prompt = prompt,
                            title = prompt.take(64),
                            summary = "Generated ($ratioLabel)",
                            modelUsed = "gemini-nano-banana-2.1",
                            localFilePath = file?.absolutePath
                        )
                        appendAssistantMessage(
                            text = "Generated image via Nano Banana 2.1 for: \"$prompt\"",
                            route = AiEngineRoute.NANO_BANANA_IMAGE,
                            bitmap = bmp,
                            shortcut = AgentActionShortcut("Open Media Studio", AgentRoute.STUDIO)
                        )
                    }.onFailure { err ->
                        appendAssistantMessage(
                            text = friendlyMediaError(),
                            route = AiEngineRoute.NANO_BANANA_IMAGE,
                            isError = true
                        )
                    }
                }
                AiEngineRoute.WEB_ARCHITECT -> {
                    val buildRes = aiOrchestrator.buildInteractiveHtmlApp(prompt)
                    buildRes.onSuccess { html ->
                        _uiState.update { it.copy(webBuildState = WebBuildUiState.Success(html, prompt)) }
                        creationsRepository.saveCreation(
                            mediaType = CreationMediaType.WEB_APP,
                            prompt = prompt,
                            title = prompt.take(64),
                            summary = html.take(240),
                            modelUsed = "gemini-3.8-flash"
                        )
                        appendAssistantMessage(
                            text = "Built complete responsive HTML5/PWA app for \"$prompt\". Tap below to preview it live in AI Studio.",
                            route = AiEngineRoute.WEB_ARCHITECT,
                            shortcut = AgentActionShortcut("Preview Live Website", AgentRoute.STUDIO)
                        )
                    }.onFailure { err ->
                        appendAssistantMessage(
                            text = friendlyMediaError(),
                            route = AiEngineRoute.WEB_ARCHITECT,
                            isError = true
                        )
                    }
                }
                else -> {
                    val streamMsgId = UUID.randomUUID().toString()
                    val needsAgentPlan = aiOrchestrator.looksLikeDeviceOrAgentGoal(prompt)
                    if (!needsAgentPlan) {
                        streamGeminiReply(
                            prompt = brainPrompt,
                            settings = settings
                        )
                    } else {
                        val planningBubble = AgentMessage(
                            id = streamMsgId,
                            sender = MessageSender.ASSISTANT,
                            text = "Planning actions…",
                            engineRoute = AiEngineRoute.GEMINI_CONVERSATION,
                            isStreaming = true
                        )
                        _uiState.update { it.copy(messages = it.messages + planningBubble) }

                        val executedSteps = mutableListOf<String>()
                        var primaryShortcut: AgentActionShortcut? = null
                        val plan = aiOrchestrator.planAgentActions(prompt).getOrNull()
                        if (plan != null && plan.isAgentTask && plan.steps.isNotEmpty()) {
                            for (step in plan.steps) {
                                _uiState.update { state ->
                                    state.copy(
                                        messages = state.messages.map {
                                            if (it.id == streamMsgId) {
                                                it.copy(text = "Executing ${step.toolName}…", agentSteps = executedSteps.toList())
                                            } else it
                                        }
                                    )
                                }
                                val (stepResult, stepShortcut) = runCatching {
                                    offlineEngine.executeAgentTool(
                                        toolName = step.toolName,
                                        argument = step.argument,
                                        settings = settings
                                    )
                                }.getOrElse { "Step failed: ${step.toolName}" to null }
                                executedSteps.add("${step.toolName}: ${stepResult.lineSequence().firstOrNull().orEmpty().take(95)}")
                                if (primaryShortcut == null && stepShortcut != null) {
                                    primaryShortcut = stepShortcut
                                }
                            }
                        }
                        streamGeminiReply(
                            prompt = brainPrompt,
                            settings = settings,
                            existingBubbleId = streamMsgId,
                            executedToolContext = executedSteps,
                            agentSteps = executedSteps,
                            shortcut = primaryShortcut
                        )
                    }
                }
            }
        }
    }

    private suspend fun streamGeminiReply(
        prompt: String,
        settings: com.example.settings.JarvisSettings,
        existingBubbleId: String? = null,
        executedToolContext: List<String> = emptyList(),
        agentSteps: List<String> = emptyList(),
        shortcut: AgentActionShortcut? = null
    ) {
        val streamMsgId = existingBubbleId ?: UUID.randomUUID().toString()
        if (existingBubbleId == null) {
            val initialBubble = AgentMessage(
                id = streamMsgId,
                sender = MessageSender.ASSISTANT,
                text = "",
                actionShortcut = shortcut,
                engineRoute = AiEngineRoute.GEMINI_CONVERSATION,
                agentSteps = agentSteps,
                isStreaming = true
            )
            _uiState.update { it.copy(messages = it.messages + initialBubble) }
        } else {
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map {
                        if (it.id == streamMsgId) {
                            it.copy(
                                text = "",
                                actionShortcut = shortcut ?: it.actionShortcut,
                                agentSteps = agentSteps,
                                isStreaming = true
                            )
                        } else it
                    }
                )
            }
        }

        try {
            aiOrchestrator.streamConversation(prompt, settings, executedToolContext).collect { event ->
            when (event) {
                is StreamChatEvent.Chunk -> {
                    _uiState.update { state ->
                        state.copy(
                            activeEngineRoute = event.route,
                            messages = state.messages.map {
                                if (it.id == streamMsgId) {
                                    it.copy(
                                        text = event.accumulatedText,
                                        engineRoute = event.route,
                                        groundingLinks = event.groundingLinks,
                                        isStreaming = true
                                    )
                                } else it
                            }
                        )
                    }
                    // B30: streaming updates overwrite the same id in Room.
                    _uiState.value.messages.firstOrNull { it.id == streamMsgId }?.let { persistMessage(it) }
                }
                is StreamChatEvent.Complete -> {
                    _uiState.update { state ->
                        state.copy(
                            isProcessing = false,
                            activeEngineRoute = event.route,
                            messages = state.messages.map {
                                if (it.id == streamMsgId) {
                                    it.copy(
                                        text = event.fullText,
                                        engineRoute = event.route,
                                        groundingLinks = event.groundingLinks,
                                        isStreaming = false
                                    )
                                } else it
                            }
                        )
                    }
                    _uiState.value.messages.firstOrNull { it.id == streamMsgId }?.let { persistMessage(it) }
                    if (shouldSpeakReply()) {
                        voiceEngine?.speak(event.fullText, _uiState.value.settings)
                    }
                }
                is StreamChatEvent.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            isProcessing = false,
                            messages = state.messages.map {
                                if (it.id == streamMsgId) {
                                    it.copy(
                                        text = event.message,
                                        engineRoute = event.route,
                                        isStreaming = false,
                                        isError = true
                                    )
                                } else it
                            }
                        )
                    }
                    _uiState.value.messages.firstOrNull { it.id == streamMsgId }?.let { persistMessage(it) }
                }
            }
        }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update { state ->
                state.copy(
                    isProcessing = false,
                    messages = state.messages.map {
                        if (it.id == streamMsgId) {
                            it.copy(
                                text = "Sorry, Sir \u2014 something went wrong while answering. Please try again.",
                                engineRoute = AiEngineRoute.GEMINI_CONVERSATION,
                                isStreaming = false,
                                isError = true
                            )
                        } else it
                    }
                )
            }
            _uiState.value.messages.firstOrNull { it.id == streamMsgId }?.let { persistMessage(it) }
        }
    }

    /**
     * B25 — media-generation failures never show raw technical text.
     * Friendly message + a pointer to Settings → Multi-AI keys.
     */
    private fun friendlyMediaError(): String =
        "Sorry, Sir — that could not be completed just now. Please check your API key in Settings → Multi-AI keys and try again."

    private fun appendAssistantMessage(
        text: String,
        route: AiEngineRoute,
        shortcut: AgentActionShortcut? = null,
        bitmap: Bitmap? = null,
        attachedAudioPath: String? = null,
        attachedVideoPath: String? = null,
        mediaTitle: String? = null,
        groundingLinks: List<Pair<String, String>> = emptyList(),
        agentSteps: List<String> = emptyList(),
        isError: Boolean = false
    ) {
        val msg = AgentMessage(
            sender = MessageSender.ASSISTANT,
            text = text,
            actionShortcut = shortcut,
            engineRoute = route,
            attachedBitmap = bitmap,
            attachedAudioPath = attachedAudioPath,
            attachedVideoPath = attachedVideoPath,
            mediaTitle = mediaTitle,
            groundingLinks = groundingLinks,
            agentSteps = agentSteps,
            isError = isError
        )
        _uiState.update { it.copy(messages = it.messages + msg, isProcessing = false) }
        persistMessage(msg)
        if (!isError && shouldSpeakReply()) {
            voiceEngine?.speak(text, _uiState.value.settings)
        }
    }

    private suspend fun executeQueuedOnlineTask(task: OfflineTaskEntity): String {
        val settings = _uiState.value.settings
        return when (task.taskType) {
            TaskType.WEB_BUILD -> {
                val html = aiOrchestrator.buildInteractiveHtmlApp(task.targetValue).getOrThrow()
                _uiState.update { it.copy(webBuildState = WebBuildUiState.Success(html, task.targetValue)) }
                "Website generated for \"${task.targetValue}\". Open AI Studio to preview live."
            }
            TaskType.APP_DISCOVERY -> {
                val links = LiveDiscoveryEngine.discoverAndVerifyApp(task.targetValue)
                val up = links.count { it.reachable }
                "Live App Discovery for \"${task.targetValue}\": verified $up/${links.size} sources (${links.firstOrNull { it.reachable }?.url ?: "See Studio"})."
            }
            TaskType.PRICE_FINDER -> {
                val links = LiveDiscoveryEngine.findLivePrices(task.targetValue)
                val snippets = links.mapNotNull { it.extractedSnippet }.joinToString("\n")
                snippets.ifBlank { "Verified ${links.count { it.reachable }} store links for \"${task.targetValue}\"." }
            }
            else -> {
                var finalAnswer = ""
                aiOrchestrator.streamConversation(task.prompt, settings).collect { ev ->
                    if (ev is StreamChatEvent.Complete) finalAnswer = ev.fullText
                    if (ev is StreamChatEvent.Error) throw IllegalStateException(ev.message)
                }
                finalAnswer.ifBlank { "Completed queued AI query." }
            }
        }
    }

    // Studio Actions (Image, Audio, Video, Web/PWA Builder, Cloud Creations)
    fun setSelectedAspectRatio(label: String) {
        _uiState.update { it.copy(selectedAspectRatioName = label) }
    }

    fun setSelectedVoice(voiceName: String) {
        _uiState.update { it.copy(selectedVoiceName = voiceName) }
    }

    private fun aspectRatioFromLabel(label: String): AspectRatio = when (label) {
        "16:9" -> AspectRatio.LANDSCAPE_16x9
        "9:16" -> AspectRatio.PORTRAIT_9x16
        else -> AspectRatio.SQUARE_1x1
    }

    fun generateStudioImage(
        prompt: String,
        aspectRatioLabel: String = _uiState.value.selectedAspectRatioName,
        referenceBitmap: Bitmap? = null
    ) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    mediaGenState = MediaGenUiState.Loading(prompt),
                    activeEngineRoute = AiEngineRoute.NANO_BANANA_IMAGE
                )
            }
            val ratio = aspectRatioFromLabel(aspectRatioLabel)
            val res = aiOrchestrator.generateImage(prompt, aspectRatio = ratio, referenceBitmap = referenceBitmap)
            res.onSuccess { bmp ->
                val savedFile = runCatching { JarvisMediaComposer.saveBitmapToFile(appContext, bmp) }.getOrNull()
                _uiState.update { it.copy(mediaGenState = MediaGenUiState.Success(bmp, prompt, savedFile?.absolutePath)) }
                creationsRepository.saveCreation(
                    mediaType = CreationMediaType.IMAGE,
                    prompt = prompt,
                    title = prompt.take(64),
                    summary = if (referenceBitmap != null) "Edited ($aspectRatioLabel)" else "Generated ($aspectRatioLabel)",
                    modelUsed = "gemini-nano-banana-2.1",
                    localFilePath = savedFile?.absolutePath
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(mediaGenState = MediaGenUiState.Error(friendlyMediaError()))
                }
            }
        }
    }

    fun generateStudioAudio(
        prompt: String,
        voiceName: String = _uiState.value.selectedVoiceName,
        moodStyle: String = ""
    ) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    audioGenState = AudioGenUiState.Loading(prompt, voiceName),
                    activeEngineRoute = AiEngineRoute.GEMINI_AUDIO_STUDIO
                )
            }
            val res = aiOrchestrator.generateAudio(
                context = appContext,
                promptOrScript = prompt,
                voiceName = voiceName,
                moodStyle = moodStyle
            )
            res.onSuccess { aud ->
                _uiState.update {
                    it.copy(
                        audioGenState = AudioGenUiState.Success(
                            audioFilePath = aud.audioFile.absolutePath,
                            mimeType = aud.mimeType,
                            voiceName = aud.voiceName,
                            prompt = prompt,
                            durationSec = aud.durationSeconds
                        )
                    )
                }
                creationsRepository.saveCreation(
                    mediaType = CreationMediaType.AUDIO,
                    prompt = prompt,
                    title = "Voice: ${aud.voiceName}",
                    summary = if (moodStyle.isNotBlank()) "$moodStyle • ${prompt.take(140)}" else prompt.take(160),
                    modelUsed = "gemini-3.1-flash-tts-preview",
                    voiceName = aud.voiceName,
                    durationSeconds = aud.durationSeconds,
                    localFilePath = aud.audioFile.absolutePath
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(audioGenState = AudioGenUiState.Error(friendlyMediaError()))
                }
            }
        }
    }

    fun generateStudioVideo(
        prompt: String,
        voiceName: String = _uiState.value.selectedVoiceName
    ) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    videoGenState = VideoGenUiState.Loading(prompt, "1/4 Directing storyboard…"),
                    activeEngineRoute = AiEngineRoute.GEMINI_VIDEO_STUDIO
                )
            }
            val res = aiOrchestrator.generateVideo(
                context = appContext,
                prompt = prompt,
                voiceName = voiceName,
                settings = _uiState.value.settings,
                onProgress = { stage ->
                    _uiState.update { it.copy(videoGenState = VideoGenUiState.Loading(prompt, stage)) }
                }
            )
            res.onSuccess { vid ->
                _uiState.update {
                    it.copy(
                        videoGenState = VideoGenUiState.Success(
                            videoFilePath = vid.videoFile.absolutePath,
                            thumbnail = vid.thumbnail,
                            title = vid.title,
                            summary = vid.summary,
                            voiceName = vid.voiceName,
                            prompt = prompt,
                            durationSec = vid.durationSeconds
                        )
                    )
                }
                creationsRepository.saveCreation(
                    mediaType = CreationMediaType.VIDEO,
                    prompt = prompt,
                    title = vid.title,
                    summary = vid.summary,
                    modelUsed = "gemini-3.8-flash + nano-banana-2.1",
                    voiceName = vid.voiceName,
                    durationSeconds = vid.durationSeconds,
                    localFilePath = vid.videoFile.absolutePath
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(videoGenState = VideoGenUiState.Error(friendlyMediaError()))
                }
            }
        }
    }

    fun deleteCloudCreation(creationId: String) {
        viewModelScope.launch {
            creationsRepository.deleteCreation(creationId)
        }
    }

    fun buildStudioWebsite(description: String) {
        if (description.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(webBuildState = WebBuildUiState.Loading(description), activeEngineRoute = AiEngineRoute.WEB_ARCHITECT) }
            val res = aiOrchestrator.buildInteractiveHtmlApp(description)
            res.onSuccess { html ->
                _uiState.update { it.copy(webBuildState = WebBuildUiState.Success(html, description)) }
                creationsRepository.saveCreation(
                    mediaType = CreationMediaType.WEB_APP,
                    prompt = description,
                    title = description.take(64),
                    summary = html.take(240),
                    modelUsed = "gemini-3.8-flash"
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(webBuildState = WebBuildUiState.Error(friendlyMediaError()))
                }
            }
        }
    }

    fun analyzeStudioImage(bitmap: Bitmap, prompt: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(visionState = VisionScanUiState.Loading(bitmap, prompt), activeEngineRoute = AiEngineRoute.GEMINI_VISION) }
            val res = aiOrchestrator.analyzeImage(bitmap, prompt, _uiState.value.settings)
            _uiState.update { state ->
                state.copy(
                    visionState = res.fold(
                        onSuccess = { text -> VisionScanUiState.Success(bitmap, text) },
                        onFailure = { err -> VisionScanUiState.Error(friendlyMediaError()) }
                    )
                )
            }
        }
    }

    fun runLiveDiscovery(query: String, isPriceSearch: Boolean) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(discoveryLoading = true, discoverySummary = null, activeEngineRoute = AiEngineRoute.LIVE_DISCOVERY) }
            val links = if (isPriceSearch) LiveDiscoveryEngine.findLivePrices(query) else LiveDiscoveryEngine.discoverAndVerifyApp(query)
            val reachableCount = links.count { it.reachable }
            _uiState.update {
                it.copy(
                    discoveryLoading = false,
                    discoveryLinks = links,
                    discoverySummary = "Live check complete: $reachableCount of ${links.size} sources verified online."
                )
            }
        }
    }

    fun openExternalUrl(url: String) {
        connector.openWebsite(url)
    }

    // Connected Accounts Vault (Airbnb & Banking)
    fun createVaultUnlockIntent(): Intent? = accountsManager.createUnlockIntent()
    fun onVaultUnlockedResult(unlocked: Boolean) {
        accountsManager.markVaultUnlocked(unlocked)
        _uiState.update {
            it.copy(accountStatusMessage = if (unlocked) "Vault unlocked via device credential." else "Vault remained locked.")
        }
    }
    fun openAirbnbSection(url: String) {
        val res = accountsManager.openAirbnb(url)
        _uiState.update { it.copy(airbnbStatusMessage = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage) }
    }
    fun syncAirbnbIcal(urlInput: String) {
        accountsManager.saveAirbnbIcalUrl(urlInput)
        viewModelScope.launch {
            _uiState.update { it.copy(airbnbSyncLoading = true, airbnbStatusMessage = null) }
            val res = accountsManager.syncAirbnbIcalFeed()
            _uiState.update {
                it.copy(
                    airbnbSyncLoading = false,
                    airbnbStatusMessage = res.fold(
                        onSuccess = { list -> "Synced ${list.size} reservation(s) live from Airbnb iCal." },
                        onFailure = { err -> err.localizedMessage ?: "Unable to sync Airbnb calendar." }
                    )
                )
            }
        }
    }
    fun addAndVerifyBankPortal(name: String, url: String) {
        viewModelScope.launch {
            val res = accountsManager.verifyAndSaveBankPortal(name, url)
            _uiState.update {
                it.copy(
                    accountStatusMessage = res.fold(
                        onSuccess = { entry -> "Verified TLS & saved ${entry.bankName} (${entry.url})." },
                        onFailure = { err -> err.localizedMessage ?: "Bank portal rejected." }
                    )
                )
            }
        }
    }
    fun openBankPortalVerified(url: String) {
        viewModelScope.launch {
            val res = accountsManager.verifyAndOpenPortal(url)
            _uiState.update { it.copy(accountStatusMessage = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage) }
        }
    }
    fun removeBankPortal(url: String) = accountsManager.removeBankPortal(url)

    // Smart Home & Google Home actions
    fun openGoogleHomeApp() {
        val res = smartHomeManager.openGoogleHomeApp()
        _uiState.update { it.copy(smartHomeStatusMessage = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage) }
    }
    fun openSystemDeviceControls() {
        val res = smartHomeManager.openSystemDeviceControls()
        _uiState.update { it.copy(smartHomeStatusMessage = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage) }
    }
    fun relayToGoogleAssistant(commandPhrase: String) {
        val res = smartHomeManager.relayCommandToGoogleAssistant(commandPhrase)
        _uiState.update { it.copy(smartHomeStatusMessage = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage) }
    }
    fun scanLanSmartDevices() = smartHomeManager.startLanDiscovery()
    fun saveSmartHubConfig(url: String, token: String) {
        smartHomeManager.saveHubConfig(url, token)
        _uiState.update { it.copy(smartHomeStatusMessage = "Saved Home Assistant / LAN Hub settings.") }
    }
    fun addSmartDevice(name: String, room: String, type: SmartDeviceType, entityId: String) =
        smartHomeManager.addCustomDevice(name, room, type, entityId)
    fun removeSmartDevice(id: String) = smartHomeManager.removeDevice(id)
    fun toggleSmartDevicePower(id: String) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.togglePower(id).summary) } } }
    fun setWashingCycle(id: String, mode: String, toggleRun: Boolean = false) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.setWashingCycle(id, mode, toggleRun).summary) } } }
    fun adjustWashingRpm(id: String, rpm: Int) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.adjustWashingSpinRpm(id, rpm).summary) } } }
    fun adjustSmartTemperature(id: String, temp: Int, isFreezer: Boolean = false) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.adjustTemperature(id, temp, isFreezer).summary) } } }
    fun setSmartMode(id: String, mode: String) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.setDeviceMode(id, mode).summary) } } }
    fun adjustTvVolume(id: String, delta: Int, toggleMute: Boolean = false) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.adjustTvVolume(id, delta, toggleMute).summary) } } }
    fun adjustSmartLevel(id: String, level: Int) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.adjustLevelOrSpeed(id, level).summary) } } }
    fun toggleSmartDoorLock(id: String) { viewModelScope.launch { _uiState.update { it.copy(smartHomeStatusMessage = smartHomeManager.toggleDoorLock(id).summary) } } }

    // Connector Hub actions
    fun refreshConnectors() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = connector.listInstalledApps()
            val bankApps = accountsManager.detectInstalledBankApps(apps)
            val airbnb = accountsManager.isAirbnbAppInstalled()
            val websites = connector.getConnectedWebsites()
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    detectedBankApps = bankApps,
                    airbnbInstalled = airbnb,
                    connectedWebsites = websites
                )
            }
        }
    }
    fun launchInstalledApp(packageName: String) { connector.launchApp(packageName) }
    fun togglePinApp(packageName: String) {
        connector.togglePinApp(packageName)
        refreshConnectors()
    }
    fun addAndConnectWebsite(title: String, rawUrl: String) {
        if (rawUrl.isBlank()) return
        val entry = connector.saveWebsite(title, rawUrl)
        refreshConnectors()
        if (taskManager.canExecuteOnlineNow()) {
            connector.openWebsite(entry.url)
        } else {
            viewModelScope.launch {
                taskManager.enqueuePendingTask(
                    prompt = "Connect to ${entry.url}",
                    taskType = TaskType.WEB_CONNECT,
                    targetValue = entry.url
                )
            }
        }
    }
    fun removeWebsite(url: String) {
        connector.removeWebsite(url)
        refreshConnectors()
    }

    // Queue actions
    fun flushQueueNow() = taskManager.triggerPendingFlush()
    fun retryQueueTask(id: Long) { viewModelScope.launch { taskManager.retryTask(id) } }
    fun promoteQueueTaskPriority(id: Long) { viewModelScope.launch { taskManager.promotePriority(id) } }
    fun cancelQueueTask(id: Long) { viewModelScope.launch { taskManager.cancelTask(id) } }
    fun deleteQueueTask(id: Long) { viewModelScope.launch { taskManager.deleteTask(id) } }
    fun clearCompletedTasks() { viewModelScope.launch { taskManager.clearCompleted() } }
    fun dismissVoiceNotice() { _uiState.update { it.copy(voiceNotice = null) } }

    override fun onCleared() {
        // The engine belongs to the foreground service now — just unbind.
        // The service keeps listening in the background when wake word is on.
        runCatching {
            if (voiceServiceBound) appContext.unbindService(voiceConnection)
        }
        voiceServiceBound = false
        voiceService = null
        smartHomeManager.release()
        taskManager.release()
        bluetoothManager.release()
        wifiManager.release()
        phoneControlManager.release()
        super.onCleared()
    }

    companion object {
        private const val TAG = "JarvisAgentViewModel"
        private const val KEY_CURRENT_CONVERSATION = "current_conversation_id"
        private const val KEY_MORNING_BRIEFING = "morning_briefing_enabled"
        private const val KEY_MORNING_BRIEFING_HOUR = "morning_briefing_hour"
        private const val KEY_MORNING_BRIEFING_MINUTE = "morning_briefing_minute"

        fun provideFactory(
            application: Application,
            currentUserId: String,
            creationsRepository: JarvisCreationsRepository,
            userDisplayName: String? = null,
            userEmail: String? = null,
            userPhotoUrl: String? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(JarvisAgentViewModel::class.java)) {
                    return JarvisAgentViewModel(
                        application = application,
                        currentUserId = currentUserId,
                        creationsRepository = creationsRepository,
                        userDisplayName = userDisplayName,
                        userEmail = userEmail,
                        userPhotoUrl = userPhotoUrl
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}

