package com.example.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.guard.JarvisGuardCoordinator
import com.example.permissions.PermissionHelper
import com.example.settings.JarvisSettingsRepository
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBrightCyan
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTheme
import com.example.voice.JarvisVoiceEngine
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.sin

private const val STEP_MEET_JARVIS = 0
private const val STEP_JUST_SAY_JARVIS = 1
private const val STEP_GETS_THINGS_DONE = 2
private const val STEP_PERMISSIONS = 3

private data class SetupCapabilityItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun JarvisSetupScreen(
    initialAgreementAccepted: Boolean,
    onContinueToSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    previewStepOverride: Int? = null
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settingsRepo = remember(context, isInPreview) {
        if (isInPreview) null else runCatching { JarvisSettingsRepository(context) }.getOrNull()
    }
    val initialAddress = remember(settingsRepo) {
        settingsRepo?.settings?.value?.addressName ?: "Sir"
    }

    var wizardStep by rememberSaveable { mutableIntStateOf(previewStepOverride ?: STEP_MEET_JARVIS) }
    var refreshTick by remember { mutableIntStateOf(0) }

    // Address selection state (Step 2)
    var addressSelectionMode by rememberSaveable {
        mutableStateOf(
            when {
                initialAddress.equals("Sir", ignoreCase = true) -> "Sir"
                initialAddress.equals("Arafat", ignoreCase = true) -> "Arafat"
                else -> "By name"
            }
        )
    }
    var customAddressInput by rememberSaveable {
        mutableStateOf(
            if (initialAddress.equals("Sir", ignoreCase = true) ||
                initialAddress.equals("Arafat", ignoreCase = true)
            ) "" else initialAddress
        )
    }

    // Wake-word live demo state (Step 2)
    var wakeDemoListening by remember { mutableStateOf(false) }
    var wakeDemoRms by remember { mutableFloatStateOf(0f) }
    var wakeDemoCaption by remember { mutableStateOf("Tap below and say \"Jarvis\"") }
    var wakeDemoMatched by remember { mutableStateOf(false) }
    var pendingStartDemoAfterMic by remember { mutableStateOf(false) }

    BackHandler(enabled = wizardStep > STEP_MEET_JARVIS) {
        wakeDemoListening = false
        wizardStep--
    }

    // Defer TTS setup slightly past first frame commit so SurfaceSyncGroup finishes immediately
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var lastSpokenStep by rememberSaveable { mutableIntStateOf(-1) }

    if (!isInPreview) {
        DisposableEffect(context) {
            var disposed = false
            val handler = Handler(Looper.getMainLooper())
            val initRunnable = Runnable {
                if (disposed) return@Runnable
                val tts = TextToSpeech(context.applicationContext) { status ->
                    if (!disposed && status == TextToSpeech.SUCCESS) {
                        ttsInstance?.language = Locale.US
                        ttsReady = true
                    }
                }
                ttsInstance = tts
            }
            handler.postDelayed(initRunnable, 280L)
            onDispose {
                disposed = true
                handler.removeCallbacks(initRunnable)
                runCatching {
                    ttsInstance?.stop()
                    ttsInstance?.shutdown()
                }
                ttsInstance = null
                ttsReady = false
            }
        }

        LaunchedEffect(wizardStep, ttsReady) {
            if (!ttsReady || ttsInstance == null) return@LaunchedEffect
            if (lastSpokenStep == wizardStep) return@LaunchedEffect
            val spokenPhrase = when (wizardStep) {
                STEP_MEET_JARVIS -> "Setup your Jarvis, please setup your Jarvis"
                STEP_JUST_SAY_JARVIS -> "Please access your microphone"
                STEP_GETS_THINGS_DONE -> "Jarvis gets things done. I can open apps, handle calls and messages, generate images and videos, build apps and websites, and connect to your smartwatch."
                else -> null
            }
            if (spokenPhrase != null) {
                lastSpokenStep = wizardStep
                runCatching {
                    ttsInstance?.language = Locale.US
                    ttsInstance?.speak(
                        spokenPhrase,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "jarvis_setup_step_$wizardStep"
                    )
                }
            } else {
                runCatching { ttsInstance?.stop() }
            }
        }
    }

    if (!isInPreview) {
        DisposableEffect(lifecycleOwner) {
            val obs = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) refreshTick++
            }
            lifecycleOwner.lifecycle.addObserver(obs)
            onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
        }
    }

    // Live SpeechRecognizer for Step 2 wake-word demo (isolated, cleaned up on step change)
    if (!isInPreview) {
        DisposableEffect(wakeDemoListening, wizardStep) {
            var recognizer: SpeechRecognizer? = null
            if (wakeDemoListening && wizardStep == STEP_JUST_SAY_JARVIS) {
                if (!PermissionHelper.hasMicrophonePermission(context)) {
                    wakeDemoListening = false
                    wakeDemoCaption = "Allow microphone access to test \"Jarvis\""
                } else if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                    wakeDemoListening = false
                    wakeDemoCaption = "Speech recognition service unavailable on this device"
                } else {
                    wakeDemoMatched = false
                    wakeDemoCaption = "Listening… say \"Jarvis\""
                    recognizer = runCatching {
                        SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                    }.getOrNull()

                    recognizer?.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            wakeDemoCaption = "Listening… say \"Jarvis\""
                        }

                        override fun onBeginningOfSpeech() {}

                        override fun onRmsChanged(rmsdB: Float) {
                            wakeDemoRms = JarvisVoiceEngine.normalizeRmsDb(rmsdB)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            wakeDemoRms = 0f
                        }

                        override fun onError(error: Int) {
                            wakeDemoRms = 0f
                            wakeDemoListening = false
                            if (!wakeDemoMatched) {
                                wakeDemoCaption = when (error) {
                                    SpeechRecognizer.ERROR_NO_MATCH,
                                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch \"Jarvis\" — tap to try again"
                                    else -> JarvisVoiceEngine.mapRecognitionError(error)
                                }
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            wakeDemoRms = 0f
                            wakeDemoListening = false
                            val text = results
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            if (text.isNotEmpty()) {
                                val matched = JarvisSettingsRepository.matchesWakeWord(text, "Jarvis")
                                wakeDemoMatched = matched
                                wakeDemoCaption = if (matched) {
                                    "Detected \"$text\" — Ready for hands-free wake!"
                                } else {
                                    "Heard: \"$text\" (say \"Jarvis\")"
                                }
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            if (partial.isNotEmpty()) {
                                val matched = JarvisSettingsRepository.matchesWakeWord(partial, "Jarvis")
                                if (matched) wakeDemoMatched = true
                                wakeDemoCaption = if (matched) {
                                    "Detected: \"$partial\""
                                } else {
                                    "\"$partial\""
                                }
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })

                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    }
                    runCatching { recognizer?.startListening(intent) }
                        .onFailure {
                            wakeDemoListening = false
                            wakeDemoCaption = "Unable to start microphone demo"
                        }
                }
            } else {
                wakeDemoRms = 0f
            }

            onDispose {
                runCatching {
                    recognizer?.cancel()
                    recognizer?.destroy()
                }
            }
        }
    }

    // Permissions snapshot for Step 4 & Step 2 mic trigger
    val micGranted = remember(refreshTick, isInPreview) {
        if (isInPreview) false else PermissionHelper.hasMicrophonePermission(context)
    }
    val cameraGranted = remember(refreshTick, isInPreview) {
        if (isInPreview) false else PermissionHelper.hasCameraPermission(context)
    }
    val contactsGranted = remember(refreshTick, isInPreview) {
        if (isInPreview) false else PermissionHelper.hasContactsPermission(context)
    }
    val phoneCallsGranted = remember(refreshTick, isInPreview) {
        if (isInPreview) false else PermissionHelper.hasPhoneCallPermission(context)
    }
    val notificationsGranted = remember(refreshTick, isInPreview) {
        if (isInPreview) Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        else PermissionHelper.hasNotificationPermission(context)
    }
    val notificationAccessGranted = remember(refreshTick, isInPreview) {
        if (isInPreview) false else JarvisGuardCoordinator.isNotificationListenerEnabled(context)
    }
    val callAccessGranted = remember(refreshTick, isInPreview) {
        if (isInPreview) false
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            JarvisGuardCoordinator.isCallScreeningRoleHeld(context)
        } else {
            PermissionHelper.hasPhoneStatePermission(context)
        }
    }

    val singleOrGroupPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        refreshTick++
        if (pendingStartDemoAfterMic) {
            pendingStartDemoAfterMic = false
            val granted = results[Manifest.permission.RECORD_AUDIO] == true ||
                PermissionHelper.hasMicrophonePermission(context)
            if (granted && wizardStep == STEP_JUST_SAY_JARVIS) {
                wakeDemoListening = true
            } else {
                wakeDemoCaption = "Microphone access denied — tap to grant"
            }
        }
    }

    val callRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { refreshTick++ }

    fun persistChosenAddress() {
        val finalName = when (addressSelectionMode) {
            "Sir" -> "Sir"
            "Arafat" -> "Arafat"
            else -> customAddressInput.trim().ifBlank { "Sir" }
        }
        settingsRepo?.setAddressName(finalName)
        settingsRepo?.setWakeWord("Jarvis")
        if (PermissionHelper.hasMicrophonePermission(context)) {
            settingsRepo?.setWakeWordEnabled(true)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle 4-step indicator header
            item(key = "wizard_progress_header") {
                SetupWizardStepIndicator(
                    currentStep = wizardStep,
                    totalSteps = 4,
                    onSelectStep = { target ->
                        wakeDemoListening = false
                        wizardStep = target
                    }
                )
            }

            // Hero Orb / Morphing Visual
            item(key = "wizard_hero_visual") {
                var dropped by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                androidx.compose.runtime.LaunchedEffect(Unit) { dropped = true }
                val dropOffset by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (dropped) 0.dp else (-420).dp,
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.55f, stiffness = 120f), label = "splashDrop")
                val heroSize = if (wizardStep == STEP_PERMISSIONS) 96.dp else 138.dp
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = dropOffset)
                        .padding(top = if (wizardStep == STEP_PERMISSIONS) 2.dp else 8.dp)
                        .testTag("setup_hero_visual")
                ) {
                    AnimatedContent(
                        targetState = wizardStep,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.78f, animationSpec = tween(260)))
                                .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 0.78f))
                        },
                        label = "setup_orb_morph"
                    ) { step ->
                        when (step) {
                            STEP_JUST_SAY_JARVIS -> {
                                SetupMorphOrbIconBadge(
                                    size = heroSize,
                                    icon = Icons.Filled.Mic,
                                    contentDescription = "Microphone voice wake setup",
                                    isActiveGold = wakeDemoListening || wakeDemoMatched,
                                    rmsLevel = wakeDemoRms,
                                    modifier = Modifier.testTag("setup_morph_mic_badge")
                                )
                            }
                            STEP_GETS_THINGS_DONE -> {
                                SetupMorphOrbIconBadge(
                                    size = heroSize,
                                    icon = Icons.Filled.CameraAlt,
                                    contentDescription = "Camera and Jarvis multimodal actions",
                                    isActiveGold = true,
                                    rmsLevel = 0f,
                                    modifier = Modifier.testTag("setup_morph_camera_badge")
                                )
                            }
                            else -> {
                                // Golden Orb logo (Step 1: Meet Jarvis, Step 4: Permissions)
                                JarvisHologramOrb(
                                    size = heroSize,
                                    activeGold = false,
                                    idleCyan = false,
                                    animateMotion = !isInPreview
                                )
                            }
                        }
                    }
                }
            }

            // One-line large heading + short sub-line
            item(key = "wizard_heading_block") {
                val (heading, subline) = when (wizardStep) {
                    STEP_MEET_JARVIS -> "Meet Jarvis" to
                        "Understands বাংলা, हिंदी & English automatically"
                    STEP_JUST_SAY_JARVIS -> "Just say 'Jarvis'" to
                        "Test your wake word and choose how Jarvis addresses you"
                    STEP_GETS_THINGS_DONE -> "Jarvis gets things done" to
                        "Voice control, creations, coding, and your watch in sync"
                    else -> "Permissions" to
                        "Allow access once so Jarvis can act hands-free"
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = JarvisTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("setup_step_heading")
                    )
                    Text(
                        text = subline,
                        style = MaterialTheme.typography.bodyLarge,
                        color = JarvisBrightCyan,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .testTag("setup_step_subline")
                    )
                }
            }

            // Step-specific content
            when (wizardStep) {
                STEP_MEET_JARVIS -> {
                    item(key = "step1_spoken_pill") {
                        Surface(
                            color = JarvisSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, JarvisGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = "Voice greeting active",
                                    tint = JarvisGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "\"Setup your Jarvis, please setup your Jarvis\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisGold,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    item(key = "step1_primary_cta") {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { wizardStep = STEP_JUST_SAY_JARVIS },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisNavy
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("setup_get_started_button")
                        ) {
                            Text("Get Started", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }

                STEP_JUST_SAY_JARVIS -> {
                    item(key = "step2_wake_word_demo") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    wakeDemoMatched -> JarvisEmerald.copy(alpha = 0.75f)
                                    wakeDemoListening -> JarvisGold.copy(alpha = 0.75f)
                                    else -> JarvisCyan.copy(alpha = 0.45f)
                                }
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LiveWakeWaveform(
                                    isListening = wakeDemoListening,
                                    rmsLevel = wakeDemoRms,
                                    matched = wakeDemoMatched,
                                    animateMotion = !isInPreview,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("setup_wake_waveform")
                                )

                                // Live captions box
                                Surface(
                                    color = JarvisSurfaceElevated,
                                    border = BorderStroke(1.dp, JarvisBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = wakeDemoCaption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (wakeDemoMatched) JarvisEmerald else JarvisTextPrimary,
                                        fontWeight = if (wakeDemoMatched) FontWeight.SemiBold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("setup_wake_caption")
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (wakeDemoListening) {
                                            wakeDemoListening = false
                                        } else if (PermissionHelper.hasMicrophonePermission(context)) {
                                            wakeDemoListening = true
                                        } else {
                                            pendingStartDemoAfterMic = true
                                            singleOrGroupPermLauncher.launch(PermissionHelper.microphonePermissions())
                                        }
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (wakeDemoListening) JarvisGold else JarvisCyan
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("setup_wake_demo_button")
                                ) {
                                    Icon(
                                        imageVector = if (wakeDemoListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = if (wakeDemoListening) JarvisGold else JarvisCyan
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            wakeDemoListening -> "Stop Listening"
                                            micGranted -> "Test Say \"Jarvis\""
                                            else -> "Allow Mic & Say \"Jarvis\""
                                        },
                                        color = if (wakeDemoListening) JarvisGold else JarvisCyan,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    item(key = "step2_address_choice") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                            border = BorderStroke(1.dp, JarvisBorder),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "How should Jarvis address you?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf("Sir", "Arafat", "By name").forEach { option ->
                                        val selected = addressSelectionMode == option
                                        FilterChip(
                                            selected = selected,
                                            onClick = { addressSelectionMode = option },
                                            label = {
                                                Text(
                                                    text = option,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = JarvisGold.copy(alpha = 0.18f),
                                                selectedLabelColor = JarvisGold,
                                                containerColor = JarvisSurfaceElevated,
                                                labelColor = JarvisTextPrimary
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                selectedBorderColor = JarvisGold,
                                                borderColor = JarvisBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("setup_address_choice_${option.lowercase(Locale.US).replace(" ", "_")}")
                                        )
                                    }
                                }
                                AnimatedVisibility(visible = addressSelectionMode == "By name") {
                                    OutlinedTextField(
                                        value = customAddressInput,
                                        onValueChange = { customAddressInput = it.take(36) },
                                        label = { Text("Enter your name") },
                                        placeholder = { Text("e.g. Captain, Boss, Alex") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = JarvisGold,
                                            unfocusedBorderColor = JarvisBorder,
                                            focusedTextColor = JarvisTextPrimary,
                                            unfocusedTextColor = JarvisTextPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("setup_custom_name_input")
                                    )
                                }
                            }
                        }
                    }

                    item(key = "step2_primary_cta") {
                        Button(
                            onClick = {
                                wakeDemoListening = false
                                persistChosenAddress()
                                wizardStep = STEP_GETS_THINGS_DONE
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisNavy
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("setup_step2_continue_button")
                        ) {
                            Text("Continue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }

                STEP_GETS_THINGS_DONE -> {
                    item(key = "step3_capabilities_grid") {
                        val capPrimaryInk = JarvisCyan
                        val capSecondaryInk = JarvisEmerald
                        val capabilities = remember(capPrimaryInk, capSecondaryInk) {
                            listOf(
                                SetupCapabilityItem(
                                    title = "App opening",
                                    subtitle = "Launch any installed app by voice",
                                    icon = Icons.Filled.Launch,
                                    tint = capPrimaryInk
                                ),
                                SetupCapabilityItem(
                                    title = "Calls",
                                    subtitle = "Dial contacts & screen scam calls",
                                    icon = Icons.Filled.Call,
                                    tint = capSecondaryInk
                                ),
                                SetupCapabilityItem(
                                    title = "Messages",
                                    subtitle = "Read, summarize & reply hands-free",
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    tint = capPrimaryInk
                                ),
                                SetupCapabilityItem(
                                    title = "Image & video generation",
                                    subtitle = "Create artwork, voiceovers & MP4 clips",
                                    icon = Icons.Filled.AutoAwesome,
                                    tint = capSecondaryInk
                                ),
                                SetupCapabilityItem(
                                    title = "App & website building",
                                    subtitle = "Generate live web apps & code snippets",
                                    icon = Icons.Filled.Code,
                                    tint = capPrimaryInk
                                ),
                                SetupCapabilityItem(
                                    title = "Wearable HUD",
                                    subtitle = "Sync smartwatch vitals, dials & remote",
                                    icon = Icons.Filled.Watch,
                                    tint = capSecondaryInk
                                )
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            capabilities.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    pair.forEach { item ->
                                        SetupCapabilityTile(
                                            item = item,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "step3_primary_cta") {
                        Button(
                            onClick = { wizardStep = STEP_PERMISSIONS },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisNavy
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("setup_step3_continue_button")
                        ) {
                            Text("Continue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }

                STEP_PERMISSIONS -> {
                    item(key = "step4_permissions_list") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                            border = BorderStroke(1.dp, JarvisBorder),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SetupPermissionRow(
                                    icon = Icons.Filled.Mic,
                                    title = "Microphone",
                                    subtitle = "Wake word & live voice chat",
                                    granted = micGranted,
                                    testTag = "setup_allow_microphone_button",
                                    onAllow = {
                                        singleOrGroupPermLauncher.launch(PermissionHelper.microphonePermissions())
                                    }
                                )
                                SetupPermissionRow(
                                    icon = Icons.Filled.CameraAlt,
                                    title = "Camera",
                                    subtitle = "Live vision & face guard",
                                    granted = cameraGranted,
                                    testTag = "setup_allow_camera_button",
                                    onAllow = {
                                        singleOrGroupPermLauncher.launch(PermissionHelper.cameraPermissions())
                                    }
                                )
                                SetupPermissionRow(
                                    icon = Icons.Filled.Contacts,
                                    title = "Contacts",
                                    subtitle = "Find contacts when calling or messaging",
                                    granted = contactsGranted,
                                    testTag = "setup_allow_contacts_button",
                                    onAllow = {
                                        singleOrGroupPermLauncher.launch(PermissionHelper.contactsPermissions())
                                    }
                                )
                                SetupPermissionRow(
                                    icon = Icons.Filled.Call,
                                    title = "Phone calls",
                                    subtitle = "Place calls & detect call state",
                                    granted = phoneCallsGranted,
                                    testTag = "setup_allow_phone_calls_button",
                                    onAllow = {
                                        singleOrGroupPermLauncher.launch(PermissionHelper.phoneCallPermissions())
                                    }
                                )
                                SetupPermissionRow(
                                    icon = Icons.Filled.Notifications,
                                    title = "Notifications",
                                    subtitle = "Security alerts & reminders",
                                    granted = notificationsGranted,
                                    testTag = "setup_allow_notifications_button",
                                    onAllow = {
                                        val perms = PermissionHelper.notificationPermissions()
                                        if (perms.isNotEmpty()) {
                                            singleOrGroupPermLauncher.launch(perms)
                                        }
                                    }
                                )
                                SetupPermissionRow(
                                    icon = Icons.Filled.NotificationsActive,
                                    title = "Notification access",
                                    subtitle = "Read & guard incoming notifications",
                                    granted = notificationAccessGranted,
                                    testTag = "setup_allow_notification_access_button",
                                    onAllow = {
                                        runCatching {
                                            context.startActivity(
                                                JarvisGuardCoordinator.createNotificationListenerSettingsIntent()
                                            )
                                        }
                                    }
                                )
                                SetupPermissionRow(
                                    icon = Icons.Filled.PhoneInTalk,
                                    title = "Call access",
                                    subtitle = "Real-time scam & call-waiting guard",
                                    granted = callAccessGranted,
                                    testTag = "setup_allow_call_access_button",
                                    onAllow = {
                                        val roleIntent = JarvisGuardCoordinator.createCallScreeningRoleIntent(context)
                                        if (roleIntent != null) {
                                            runCatching { callRoleLauncher.launch(roleIntent) }
                                        } else {
                                            singleOrGroupPermLauncher.launch(PermissionHelper.phoneStatePermissions())
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (!notificationAccessGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item(key = "step4_restricted_settings_tip") {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                                    }
                                },
                                modifier = Modifier.testTag("setup_restricted_settings_help_button")
                            ) {
                                Text(
                                    text = "Android 13–16: Open App Info → ⋮ Allow restricted settings for Notification access",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JarvisGold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    item(key = "step4_privacy_notice_and_actions") {
                        val allRuntimeReady = micGranted && cameraGranted && contactsGranted &&
                            phoneCallsGranted && notificationsGranted

                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = JarvisSurfaceElevated.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, JarvisBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = JarvisCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Your license key, API keys, chats and settings stay on this phone",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JarvisTextPrimary,
                                        modifier = Modifier.testTag("setup_local_privacy_line")
                                    )
                                }
                            }

                            if (allRuntimeReady) {
                                Button(
                                    onClick = {
                                        persistChosenAddress()
                                        onContinueToSignIn()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = JarvisGold,
                                        contentColor = JarvisNavy
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("setup_step4_continue_button")
                                ) {
                                    Text("Continue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        persistChosenAddress()
                                        onContinueToSignIn()
                                    },
                                    border = BorderStroke(1.dp, JarvisBorder),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("setup_not_now_button")
                                ) {
                                    Text("Not now", color = JarvisTextMuted, fontWeight = FontWeight.SemiBold)
                                }

                                Button(
                                    onClick = {
                                        val missingRuntime = buildSet {
                                            addAll(PermissionHelper.microphonePermissions())
                                            addAll(PermissionHelper.cameraPermissions())
                                            addAll(PermissionHelper.contactsPermissions())
                                            addAll(PermissionHelper.phoneCallPermissions())
                                            addAll(PermissionHelper.notificationPermissions())
                                        }.filterNot { PermissionHelper.isPermissionGranted(context, it) }

                                        if (missingRuntime.isNotEmpty()) {
                                            singleOrGroupPermLauncher.launch(missingRuntime.toTypedArray())
                                        } else if (!notificationAccessGranted) {
                                            runCatching {
                                                context.startActivity(
                                                    JarvisGuardCoordinator.createNotificationListenerSettingsIntent()
                                                )
                                            }
                                        } else if (!callAccessGranted) {
                                            val roleIntent = JarvisGuardCoordinator.createCallScreeningRoleIntent(context)
                                            if (roleIntent != null) {
                                                runCatching { callRoleLauncher.launch(roleIntent) }
                                            }
                                        } else {
                                            persistChosenAddress()
                                            onContinueToSignIn()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = JarvisCyan,
                                        contentColor = JarvisNavy
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(50.dp)
                                        .testTag("setup_allow_all_button")
                                ) {
                                    Text("Allow all", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupWizardStepIndicator(
    currentStep: Int,
    totalSteps: Int,
    onSelectStep: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        for (idx in 0 until totalSteps) {
            val active = idx == currentStep
            val completed = idx < currentStep
            val barColor = when {
                active -> JarvisGold
                completed -> JarvisCyan
                else -> JarvisBorder
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectStep(idx) }
                    .testTag("setup_step_indicator_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
private fun SetupMorphOrbIconBadge(
    size: androidx.compose.ui.unit.Dp,
    icon: ImageVector,
    contentDescription: String,
    isActiveGold: Boolean,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val ringColor = if (isActiveGold) JarvisGold else JarvisCyan
    val pulse by animateFloatAsState(
        targetValue = 1f + rmsLevel.coerceIn(0f, 1f) * 0.14f,
        animationSpec = tween(durationMillis = 80),
        label = "setup_morph_rms"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        JarvisHologramOrb(
            size = size,
            activeGold = isActiveGold,
            idleCyan = !isActiveGold,
            voiceRmsLevel = rmsLevel,
            animateMotion = !LocalInspectionMode.current
        )
        Surface(
            color = JarvisNavy.copy(alpha = 0.90f),
            border = BorderStroke(2.dp, ringColor),
            shape = CircleShape,
            modifier = Modifier.size((size.value * 0.56f * pulse).dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = ringColor,
                    modifier = Modifier.size(size * 0.28f)
                )
            }
        }
    }
}

@Composable
private fun LiveWakeWaveform(
    isListening: Boolean,
    rmsLevel: Float,
    matched: Boolean,
    animateMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wake_waveform")
    val wavePhase = if (animateMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.2831855f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        remember { mutableFloatStateOf(0.8f) }
    }

    val barColor = when {
        matched -> JarvisEmerald
        isListening -> JarvisGold
        else -> JarvisCyan
    }

    Canvas(modifier = modifier) {
        val barCount = 18
        val barWidth = (size.width / (barCount * 2.1f)).coerceAtLeast(4f)
        val gap = (size.width - barCount * barWidth) / (barCount + 1)
        val centerY = size.height / 2f
        val maxHalfH = (size.height * 0.45f).coerceAtLeast(6f)
        val phase = wavePhase.value
        val activeGain = if (isListening) (0.35f + rmsLevel.coerceIn(0f, 1f) * 0.65f) else 0.16f

        for (i in 0 until barCount) {
            val env = 0.5f + 0.5f * sin(phase + i * 0.55f)
            val halfH = (maxHalfH * (0.18f + env * activeGain)).coerceIn(3f, maxHalfH)
            val left = gap + i * (barWidth + gap)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, centerY - halfH),
                size = Size(barWidth, halfH * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun SetupCapabilityTile(
    item: SetupCapabilityItem,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, item.tint.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = item.tint.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SetupPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    testTag: String,
    onAllow: () -> Unit
) {
    Surface(
        color = JarvisSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (granted) JarvisEmerald.copy(alpha = 0.55f) else JarvisBorder
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                color = (if (granted) JarvisEmerald else JarvisCyan).copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) JarvisEmerald else JarvisCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = JarvisTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (granted) {
                Surface(
                    color = JarvisEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, JarvisEmerald.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "$title allowed",
                            tint = JarvisEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Allowed",
                            style = MaterialTheme.typography.labelMedium,
                            color = JarvisEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAllow,
                    border = BorderStroke(1.dp, JarvisCyan),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag)
                ) {
                    Text(
                        text = "Allow",
                        style = MaterialTheme.typography.labelLarge,
                        color = JarvisCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, name = "Step 1 Meet Jarvis - Light")
@Composable
fun JarvisSetupWizardLightPreview() {
    JarvisTheme(themeMode = com.example.settings.AppThemeMode.LIGHT) {
        JarvisSetupScreen(
            initialAgreementAccepted = false,
            onContinueToSignIn = {},
            previewStepOverride = STEP_MEET_JARVIS
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, name = "Step 1 Meet Jarvis - Dark")
@Composable
fun JarvisSetupWizardPreview() {
    JarvisTheme(themeMode = com.example.settings.AppThemeMode.DARK) {
        JarvisSetupScreen(
            initialAgreementAccepted = false,
            onContinueToSignIn = {},
            previewStepOverride = STEP_MEET_JARVIS
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, name = "Step 4 Permissions - Light")
@Composable
fun JarvisSetupWizardPermissionsLightPreview() {
    JarvisTheme(themeMode = com.example.settings.AppThemeMode.LIGHT) {
        JarvisSetupScreen(
            initialAgreementAccepted = false,
            onContinueToSignIn = {},
            previewStepOverride = STEP_PERMISSIONS
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, name = "Step 4 Permissions - Dark")
@Composable
fun JarvisSetupWizardPermissionsPreview() {
    JarvisTheme(themeMode = com.example.settings.AppThemeMode.DARK) {
        JarvisSetupScreen(
            initialAgreementAccepted = false,
            onContinueToSignIn = {},
            previewStepOverride = STEP_PERMISSIONS
        )
    }
}
