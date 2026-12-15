package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.agent.AgentActionShortcut
import com.example.agent.AgentMessage
import com.example.agent.AgentRoute
import com.example.agent.JarvisAgentUiState
import com.example.agent.MessageSender
import com.example.ai.AiEngineRoute
import com.example.ai.JarvisMediaComposer
import com.example.avatar.JarvisAvatarState
import com.example.settings.AppThemeMode
import com.example.settings.JarvisSettings
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDim
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisMuseBlue
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisOnAccent
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTheme
import com.example.voice.VoicePhase
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisChatScreen(
    uiState: JarvisAgentUiState,
    onSendMessage: (String, Bitmap?) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onToggleLiveVoice: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleEdgeBorder: () -> Unit,
    onNavigateRoute: (AgentRoute) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRequestWirelessPermissions: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestCameraAndMicPermission: () -> Unit,
    onDismissVoiceNotice: () -> Unit,
    onDismissGuardBanner: () -> Unit = {},
    modifier: Modifier = Modifier,
    voiceRmsProvider: (() -> Float)? = null
) {
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var replyQuote by remember { mutableStateOf<AgentMessage?>(null) }
    var showQuickToolsSheet by remember { mutableStateOf(false) }
    var artifactPreviewContent by remember { mutableStateOf<String?>(null) }
    var actionTargetMessage by remember { mutableStateOf<AgentMessage?>(null) }
    val messageReactions = remember { mutableStateMapOf<String, String>() }

    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val effectiveRmsProvider: () -> Float = voiceRmsProvider ?: { uiState.voiceRmsLevel }

    val showScrollToBottom by remember {
        derivedStateOf { listState.canScrollForward && uiState.messages.isNotEmpty() }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                JarvisMediaComposer.decodeSampledBitmapFromUri(context, uri)?.let {
                    attachedBitmap = it
                }
            }
        }
    }

    val cameraSnapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) attachedBitmap = bmp
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    fun dispatchInput() {
        if (inputText.isNotBlank() || attachedBitmap != null) {
            val payload = if (replyQuote != null) {
                "Replying to \"${replyQuote!!.text.take(70)}\": ${inputText.trim()}"
            } else {
                inputText
            }
            onSendMessage(payload, attachedBitmap)
            inputText = ""
            attachedBitmap = null
            replyQuote = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (uiState.voicePhase != VoicePhase.IDLE ||
            uiState.settings.wakeWordEnabled ||
            uiState.liveTranscript.isNotBlank() ||
            uiState.voiceNotice != null
        ) {
            LiveVoiceHudStrip(
                voicePhase = uiState.voicePhase,
                wakeWord = uiState.settings.wakeWord,
                wakeWordEnabled = uiState.settings.wakeWordEnabled,
                liveTranscript = uiState.liveTranscript,
                rmsProvider = effectiveRmsProvider,
                voiceNotice = uiState.voiceNotice,
                onTapInterrupt = onToggleLiveVoice,
                onDismissNotice = onDismissVoiceNotice
            )
        }

        uiState.guardState.latestAlertBanner?.let { guardAlert ->
            Surface(
                color = JarvisAlertRed.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, JarvisAlertRed),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .clickable { onNavigateRoute(AgentRoute.SECURITY) }
                    .testTag("chat_guard_alert_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Security warning",
                        tint = JarvisAlertRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${guardAlert.sourceType}: ${guardAlert.summary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissGuardBanner, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss guard alert", tint = JarvisTextMuted)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (uiState.messages.isEmpty()) {
                JarvisMuseWelcomeCanvas(
                    uiState = uiState,
                    voiceRmsProvider = effectiveRmsProvider,
                    onPromptClick = { onSendMessage(it, null) },
                    onOrbTap = {
                        if (!uiState.micPermissionGranted) onRequestMicPermission() else onToggleLiveVoice()
                    },
                    onToggleWakeWord = {
                        if (!uiState.micPermissionGranted && !uiState.settings.wakeWordEnabled) {
                            onRequestMicPermission()
                        } else {
                            onToggleWakeWord(!uiState.settings.wakeWordEnabled)
                        }
                    },
                    onToggleEdgeBorder = onToggleEdgeBorder,
                    onNavigateRoute = onNavigateRoute,
                    onGrantPermissions = onRequestWirelessPermissions,
                    onGrantCameraAndMic = onRequestCameraAndMicPermission
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 72.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        JarvisMuseChatMessageItem(
                            message = msg,
                            settings = uiState.settings,
                            globalAvatarState = uiState.avatarState,
                            reaction = messageReactions[msg.id],
                            onDoubleTapHeart = {
                                if (msg.sender == MessageSender.ASSISTANT) {
                                    if (messageReactions[msg.id] == "❤️") {
                                        messageReactions.remove(msg.id)
                                    } else {
                                        messageReactions[msg.id] = "❤️"
                                    }
                                }
                            },
                            onLongPress = { actionTargetMessage = msg },
                            onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                            onSpeak = { onSpeakMessage(msg.text) },
                            onReply = { replyQuote = msg },
                            onQuickPrompt = { followUp -> onSendMessage(followUp, null) },
                            onOpenUrl = onOpenUrl,
                            onOpenArtifact = { artifactPreviewContent = it },
                            onShortcut = { shortcut ->
                                if (shortcut.requestPermissions) {
                                    onRequestWirelessPermissions()
                                } else {
                                    shortcut.route?.let(onNavigateRoute)
                                }
                            }
                        )
                    }
                }
            }

            // Floating Muse Blue Scroll-to-Bottom Button (↓)
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToBottom,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Surface(
                    color = JarvisMuseBlue,
                    shape = CircleShape,
                    shadowElevation = 6.dp,
                    onClick = {
                        scope.launch {
                            if (uiState.messages.isNotEmpty()) {
                                listState.animateScrollToItem(uiState.messages.lastIndex)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_scroll_to_bottom_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = "Scroll to latest message",
                            tint = JarvisOnAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Quick Suggestion Chips (Section 12.7) when chat is empty
        if (uiState.messages.isEmpty()) {
            Row(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                JarvisQuickChip("Family Guard", Icons.Filled.Face) { onNavigateRoute(AgentRoute.FAMILY_GUARD) }
                JarvisQuickChip("Scan Object", Icons.Filled.QrCodeScanner) { onNavigateRoute(AgentRoute.VISION_SCANNER) }
                JarvisQuickChip("Watch Hub", Icons.Filled.Watch) { onNavigateRoute(AgentRoute.WATCH_HUB) }
                JarvisQuickChip("Call & Link Security", Icons.Filled.Shield) { onNavigateRoute(AgentRoute.SECURITY) }
                JarvisQuickChip("Smart Reminder", Icons.Filled.AlarmAdd) { onNavigateRoute(AgentRoute.LIVE_VOICE) }
                JarvisQuickChip("AI Studio", Icons.Filled.AutoAwesome) { onNavigateRoute(AgentRoute.STUDIO) }
            }
        }

        // Muse Pill Composer (+ | Message Jarvis | Mic | Live Waveform / Blue Send)
        Surface(
            color = JarvisSurface,
            border = BorderStroke(
                1.dp,
                when {
                    uiState.voicePhase == VoicePhase.COMMAND_LISTENING -> JarvisGold
                    attachedBitmap != null -> JarvisMuseBlue
                    else -> JarvisBorder
                }
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                replyQuote?.let { quoted ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(JarvisSurfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = null,
                            tint = JarvisMuseBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = quoted.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyQuote = null }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel reply", tint = JarvisTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                attachedBitmap?.let { bmp ->
                    val attachedImage = remember(bmp) { bmp.asImageBitmap() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp)
                    ) {
                        Image(
                            bitmap = attachedImage,
                            contentDescription = "Attached photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Image attached (Jarvis Vision)",
                            style = MaterialTheme.typography.labelMedium,
                            color = JarvisCyan,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { attachedBitmap = null }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove image", tint = JarvisTextMuted)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left "+" Tools Sheet Button
                    Surface(
                        color = JarvisSurfaceElevated,
                        shape = CircleShape,
                        onClick = { showQuickToolsSheet = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("chat_tools_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.chat_tools),
                                tint = JarvisTextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Middle "Message Jarvis" Pill TextField
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = "Message Jarvis",
                                color = JarvisTextMuted,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        },
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { dispatchInput() }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            cursorColor = JarvisMuseBlue
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    val isVoiceLive = uiState.voicePhase == VoicePhase.COMMAND_LISTENING ||
                        uiState.voicePhase == VoicePhase.SPEAKING

                    // Dictation Mic Button (Auto-detect Bangla / Hindi / English)
                    IconButton(
                        onClick = {
                            if (!uiState.micPermissionGranted) onRequestMicPermission() else onToggleLiveVoice()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("chat_voice_button")
                    ) {
                        Icon(
                            imageVector = if (isVoiceLive) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.chat_voice_input),
                            tint = if (isVoiceLive) JarvisGold else JarvisTextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Right Action: Muse Blue Send Circle when text/image present, or Live Voice Waveform button
                    val canSend = inputText.isNotBlank() || attachedBitmap != null
                    Surface(
                        shape = CircleShape,
                        color = when {
                            canSend -> JarvisMuseBlue
                            isVoiceLive -> JarvisGold
                            else -> JarvisSurfaceElevated
                        },
                        onClick = {
                            if (canSend) {
                                dispatchInput()
                            } else {
                                onNavigateRoute(AgentRoute.LIVE_VOICE)
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("chat_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (canSend) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.chat_send),
                                    tint = JarvisOnAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = "Open Live Agent Mode",
                                    tint = if (isVoiceLive) JarvisNavy else JarvisTextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Composer "+" Tools Sheet (Section 12.4)
    if (showQuickToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickToolsSheet = false },
            containerColor = JarvisSurface,
            contentColor = JarvisTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Jarvis Tools & Vision",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                QuickSheetItem(Icons.Filled.QrCodeScanner, "Camera Vision (Product, Food & Label Scan)") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.VISION_SCANNER)
                }
                QuickSheetItem(Icons.Filled.Face, "Family Identity Guard & Alarm") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.FAMILY_GUARD)
                }
                QuickSheetItem(Icons.Filled.PhotoLibrary, "Upload Photo / Document for Vision") {
                    showQuickToolsSheet = false
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                QuickSheetItem(Icons.Filled.CameraAlt, "Snap Camera Photo for Chat") {
                    showQuickToolsSheet = false
                    cameraSnapLauncher.launch(null)
                }
                QuickSheetItem(Icons.Filled.AutoAwesome, "App/Web Builder & Media Studio") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.STUDIO)
                }
                QuickSheetItem(Icons.Filled.RecordVoiceOver, "Live Agent Mode & Smart Reminders") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.LIVE_VOICE)
                }
                QuickSheetItem(Icons.Filled.Watch, "Universal Watch & Fitband Hub") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.WATCH_HUB)
                }
                QuickSheetItem(Icons.Filled.PhoneAndroid, "Full Phone Control & Live CameraX") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.PHONE_CONTROL)
                }
                QuickSheetItem(Icons.Filled.AccountBalance, "Airbnb & Bank Account Vault") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.CONNECTORS)
                }
                QuickSheetItem(Icons.Filled.Home, "Google Home & Smart Appliances") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.SMART_HOME)
                }
                QuickSheetItem(Icons.Filled.Shield, "Cybersecurity, Call & Notification Guard") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.SECURITY)
                }
                QuickSheetItem(Icons.Filled.Queue, "Tasks & Offline Queue (${uiState.pendingTaskCount})") {
                    showQuickToolsSheet = false
                    onNavigateRoute(AgentRoute.QUEUE)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Long-Press Reaction & Message Actions Sheet (Section 2 & 8)
    actionTargetMessage?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { actionTargetMessage = null },
            containerColor = JarvisSurface,
            contentColor = JarvisTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("❤️", "👍", "🔥", "👏", "🤯").forEach { emoji ->
                        val active = messageReactions[target.id] == emoji
                        Surface(
                            color = if (active) JarvisMuseBlue.copy(alpha = 0.25f) else JarvisSurfaceElevated,
                            border = BorderStroke(1.dp, if (active) JarvisMuseBlue else JarvisBorder),
                            shape = CircleShape,
                            onClick = {
                                if (active) messageReactions.remove(target.id) else messageReactions[target.id] = emoji
                                actionTargetMessage = null
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }
                QuickSheetItem(Icons.AutoMirrored.Filled.Reply, "Reply") {
                    replyQuote = target
                    actionTargetMessage = null
                }
                QuickSheetItem(Icons.Filled.ContentCopy, "Copy Text") {
                    clipboard.setText(AnnotatedString(target.text))
                    actionTargetMessage = null
                }
                QuickSheetItem(Icons.AutoMirrored.Filled.VolumeUp, "Read Aloud") {
                    onSpeakMessage(target.text)
                    actionTargetMessage = null
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    artifactPreviewContent?.let { artifactCode ->
        ModalBottomSheet(
            onDismissRequest = { artifactPreviewContent = null },
            containerColor = JarvisSurface,
            contentColor = JarvisTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Code, contentDescription = null, tint = JarvisCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Artifact Preview", style = MaterialTheme.typography.titleMedium, color = JarvisTextPrimary, modifier = Modifier.weight(1f))
                    Button(
                        onClick = { clipboard.setText(AnnotatedString(artifactCode)) },
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Copy Code")
                    }
                }
                Surface(
                    color = JarvisSurfaceElevated,
                    border = BorderStroke(1.dp, JarvisBorder),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    Text(
                        text = artifactCode,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextPrimary,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JarvisMuseWelcomeCanvas(
    uiState: JarvisAgentUiState,
    voiceRmsProvider: () -> Float,
    onPromptClick: (String) -> Unit,
    onOrbTap: () -> Unit,
    onToggleWakeWord: () -> Unit,
    onToggleEdgeBorder: () -> Unit,
    onNavigateRoute: (AgentRoute) -> Unit,
    onGrantPermissions: () -> Unit,
    onGrantCameraAndMic: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOrbTap)
                        .testTag("welcome_jarvis_orb")
                ) {
                    JarvisUnifiedAvatar(
                        state = uiState.avatarState,
                        baseSize = 96.dp,
                        avatarStyle = uiState.settings.avatarStyle,
                        robotShape = uiState.settings.robotHeadShape,
                        animationMode = uiState.settings.avatarAnimationMode,
                        sizeOption = uiState.settings.avatarSize,
                        voiceRmsProvider = {
                            if (uiState.voicePhase == VoicePhase.COMMAND_LISTENING ||
                                uiState.voicePhase == VoicePhase.SPEAKING
                            ) {
                                voiceRmsProvider()
                            } else 0f
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val greetingName = uiState.signedInDisplayName
                    ?.trim()
                    ?.split(" ")
                    ?.firstOrNull()
                    ?.takeIf { it.isNotBlank() }
                Text(
                    text = if (greetingName != null) "Hello, $greetingName" else stringResource(R.string.chat_welcome_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your personal AI agent is ready to plan and act, ${uiState.settings.addressName}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextMuted
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HudStatusChip(
                    text = if (uiState.isOnline && !uiState.settings.offlineIsolationMode) "Online Core" else "Offline Core",
                    color = if (uiState.isOnline) JarvisEmerald else JarvisCyan
                )
                HudStatusChip(
                    text = "Wake \"${uiState.settings.wakeWord}\" ${if (uiState.settings.wakeWordEnabled) "ON" else "OFF"}",
                    color = if (uiState.settings.wakeWordEnabled) JarvisEmerald else JarvisTextMuted,
                    onClick = onToggleWakeWord
                )
                HudStatusChip(
                    text = if (uiState.edgeBorderMode) "Edge Light: ON" else "Edge Light: Auto",
                    color = if (uiState.edgeBorderMode) JarvisGold else JarvisTextMuted,
                    onClick = onToggleEdgeBorder
                )
                val threatCount = uiState.shieldState.report.highRiskApps.size
                HudStatusChip(
                    text = if (threatCount > 0) "Threat Alert: $threatCount" else "Shield: ${uiState.shieldState.report.overallScore}%",
                    color = if (threatCount > 0) JarvisAlertRed else JarvisEmerald,
                    onClick = { onNavigateRoute(AgentRoute.SECURITY) }
                )
                HudStatusChip(
                    text = "Tasks (${uiState.pendingTaskCount})",
                    color = if (uiState.pendingTaskCount > 0) JarvisMuseBlue else JarvisTextMuted,
                    onClick = { onNavigateRoute(AgentRoute.QUEUE) }
                )
            }
        }

        if (!uiState.cameraPermissionGranted || !uiState.micPermissionGranted) {
            item {
                    Button(
                    onClick = onGrantCameraAndMic,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("welcome_grant_camera_mic_button")
                ) {
                    Text("Grant Camera & Microphone Access", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!uiState.wirelessPermissionsGranted) {
            item {
                OutlinedButton(
                    onClick = onGrantPermissions,
                    border = BorderStroke(1.dp, JarvisBorder),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("welcome_grant_permissions_button")
                ) {
                    Text(
                        text = stringResource(R.string.chat_grant_wireless),
                        color = JarvisCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                JarvisSuggestionRow(
                    icon = Icons.Filled.Shield,
                    title = "Scan phone for threats, phishing links & battery health",
                    onClick = { onPromptClick("Scan phone for virus and check battery") }
                )
                JarvisSuggestionRow(
                    icon = Icons.Filled.Watch,
                    title = "Open Universal Watch & Fitband Hub (Vitals & Remote)",
                    onClick = { onNavigateRoute(AgentRoute.WATCH_HUB) }
                )
                JarvisSuggestionRow(
                    icon = Icons.Filled.Face,
                    title = "Family Identity Guard & Intruder Alarm",
                    onClick = { onNavigateRoute(AgentRoute.FAMILY_GUARD) }
                )
                JarvisSuggestionRow(
                    icon = Icons.Filled.QrCodeScanner,
                    title = "Product, Food & Medicine Vision Scanner",
                    onClick = { onNavigateRoute(AgentRoute.VISION_SCANNER) }
                )
                JarvisSuggestionRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Generate studio image, video or interactive website",
                    onClick = { onNavigateRoute(AgentRoute.STUDIO) }
                )
            }
        }
    }
}

@Composable
private fun JarvisSuggestionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = JarvisSurfaceElevated,
                shape = CircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = JarvisMuseBlue, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = JarvisTextPrimary)
        }
    }
}

@Composable
private fun JarvisQuickChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(999.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun JarvisMuseChatMessageItem(
    message: AgentMessage,
    settings: JarvisSettings,
    globalAvatarState: JarvisAvatarState,
    reaction: String?,
    onDoubleTapHeart: () -> Unit,
    onLongPress: () -> Unit,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onReply: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenArtifact: (String) -> Unit,
    onShortcut: (AgentActionShortcut) -> Unit
) {
    var traceExpanded by remember(message.id) { mutableStateOf(false) }
    val context = LocalContext.current

    if (message.sender == MessageSender.USER) {
        // Muse Right-Aligned Blue User Bubble with Optional Corner Reaction Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    color = JarvisMuseBlue,
                    shape = RoundedCornerShape(24.dp, 24.dp, 6.dp, 24.dp),
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .padding(bottom = if (reaction != null) 8.dp else 0.dp)
                        .clip(RoundedCornerShape(24.dp, 24.dp, 6.dp, 24.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onLongPress
                        )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        message.attachedBitmap?.let { bmp ->
                            val userImage = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = userImage,
                                contentDescription = "User uploaded image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = JarvisOnAccent
                        )
                    }
                }
                if (reaction != null) {
                    ReactionCornerBadge(reaction = reaction)
                }
            }
        }
    } else {
        // Muse Full-Width Dark Gray Rounded Agent Card (24dp corners)
        val isSecurityAlert = message.isError ||
            message.text.contains("phishing", ignoreCase = true) ||
            message.text.contains("intruder", ignoreCase = true) ||
            message.text.contains("scam", ignoreCase = true)
        val cardBorderColor = if (isSecurityAlert) JarvisAlertRed.copy(alpha = 0.75f) else JarvisBorder
        val msgAvatarState = when {
            isSecurityAlert -> JarvisAvatarState.ERROR
            message.isStreaming && message.agentSteps.isNotEmpty() -> JarvisAvatarState.WORKING
            message.isStreaming && (message.engineRoute == AiEngineRoute.GEMINI_RESEARCH || message.engineRoute == AiEngineRoute.LIVE_DISCOVERY) ->
                JarvisAvatarState.SEARCHING
            message.isStreaming -> JarvisAvatarState.THINKING
            else -> globalAvatarState
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = JarvisSurface,
                border = BorderStroke(1.dp, cardBorderColor),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (reaction != null) 8.dp else 0.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = onDoubleTapHeart,
                        onLongClick = onLongPress
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        JarvisUnifiedAvatar(
                            state = msgAvatarState,
                            baseSize = 22.dp,
                            avatarStyle = settings.avatarStyle,
                            robotShape = settings.robotHeadShape,
                            animationMode = settings.avatarAnimationMode,
                            sizeOption = settings.avatarSize,
                            voiceRmsProvider = { if (message.isStreaming) 0.45f else 0f }
                        )
                        Text(
                            text = "Jarvis",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSecurityAlert) JarvisAlertRed else JarvisTextPrimary
                        )
                        Surface(
                            color = JarvisSurfaceElevated,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (message.isStreaming) "${message.engineRoute.badgeLabel} • Working…" else message.engineRoute.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisTextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val videoPath = message.attachedVideoPath
                    if (!videoPath.isNullOrBlank()) {
                        JarvisVideoPlayerCard(
                            videoPath = videoPath,
                            title = message.mediaTitle ?: "Jarvis AI Video",
                            subtitle = null,
                            thumbnail = message.attachedBitmap,
                            onShare = {
                                JarvisMediaComposer.createShareFileIntent(context, videoPath, "video/mp4", message.mediaTitle ?: "AI Video")
                                    ?.let { context.startActivity(Intent.createChooser(it, "Share AI Video")) }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    } else {
                        message.attachedBitmap?.let { bmp ->
                            val generatedImage = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = generatedImage,
                                contentDescription = "Generated image",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    val audioPath = message.attachedAudioPath
                    if (!audioPath.isNullOrBlank()) {
                        JarvisAudioPlayerCard(
                            audioPath = audioPath,
                            title = message.mediaTitle ?: "Jarvis AI Audio",
                            subtitle = null,
                            onShare = {
                                JarvisMediaComposer.createShareFileIntent(context, audioPath, "audio/wav", message.mediaTitle ?: "AI Audio")
                                    ?.let { context.startActivity(Intent.createChooser(it, "Share AI Audio")) }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (message.agentSteps.isNotEmpty()) {
                        Surface(
                            color = JarvisSurfaceElevated,
                            border = BorderStroke(1.dp, JarvisBorder),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { traceExpanded = !traceExpanded },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .testTag("agent_steps_trace_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Thought Process / Steps (${message.agentSteps.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JarvisCyan,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (traceExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = "Toggle thought process",
                                        tint = JarvisCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                AnimatedVisibility(visible = traceExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        message.agentSteps.forEach { step ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = JarvisEmerald,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = step,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = JarvisTextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val boldColor = JarvisTextPrimary
                    val formattedText = remember(message.text, boldColor) {
                        formatMuseMarkdownText(message.text.ifBlank { "Working…" }, boldColor)
                    }
                    Text(
                        text = formattedText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (message.isError) JarvisAlertRed else JarvisTextPrimary
                    )

                    if (message.text.contains("```", ignoreCase = true) || message.text.contains("<html", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenArtifact(message.text) },
                            border = BorderStroke(1.dp, JarvisGold.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Inspect Code / Artifact", color = JarvisGold)
                        }
                    }

                    if (message.groundingLinks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            message.groundingLinks.forEachIndexed { idx, (title, url) ->
                                Surface(
                                    color = JarvisSurfaceElevated,
                                    border = BorderStroke(1.dp, JarvisBorder),
                                    shape = RoundedCornerShape(999.dp),
                                    onClick = { onOpenUrl(url) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "[${idx + 1}] ${title.take(26)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JarvisCyan
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open source link",
                                            tint = JarvisCyan,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Muse Options Widget Pill Buttons (one-tap contextual actions without blocking approvals)
                    message.actionShortcut?.let { shortcut ->
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onShortcut(shortcut) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JarvisMuseBlue,
                                    contentColor = JarvisOnAccent
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = { onQuickPrompt("Explain next steps for ${shortcut.label}") },
                                border = BorderStroke(1.dp, JarvisBorder),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Text("Explain more", color = JarvisTextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (!message.isStreaming && message.text.isNotBlank()) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.chat_copy),
                                    tint = JarvisTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(onClick = onSpeak, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.chat_speak),
                                    tint = JarvisTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(onClick = onReply, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Reply,
                                    contentDescription = "Reply to message",
                                    tint = JarvisTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (reaction != null) {
                ReactionCornerBadge(
                    reaction = reaction,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun ReactionCornerBadge(
    reaction: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurfaceElevated,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = CircleShape,
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Text(
            text = reaction,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

private fun formatMuseMarkdownText(raw: String, boldColor: Color): AnnotatedString = buildAnnotatedString {
    val normalized = raw
        .replace(Regex("(?m)^\\s*[-*]\\s+"), "• ")
    var idx = 0
    while (idx < normalized.length) {
        val boldStart = normalized.indexOf("**", idx)
        if (boldStart == -1) {
            append(normalized.substring(idx))
            break
        }
        val boldEnd = normalized.indexOf("**", boldStart + 2)
        if (boldEnd == -1) {
            append(normalized.substring(idx))
            break
        }
        if (boldStart > idx) {
            append(normalized.substring(idx, boldStart))
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
            append(normalized.substring(boldStart + 2, boldEnd))
        }
        idx = boldEnd + 2
    }
}

@Composable
private fun LiveVoiceHudStrip(
    voicePhase: VoicePhase,
    wakeWord: String,
    wakeWordEnabled: Boolean,
    liveTranscript: String,
    rmsProvider: () -> Float,
    voiceNotice: String?,
    onTapInterrupt: () -> Unit,
    onDismissNotice: () -> Unit
) {
    val label = when {
        voicePhase == VoicePhase.COMMAND_LISTENING && liveTranscript.isNotBlank() ->
            "Listening: \"$liveTranscript\""
        voicePhase == VoicePhase.COMMAND_LISTENING ->
            "Listening via SpeechRecognizer — Speak a command, Sir…"
        voiceNotice != null -> voiceNotice
        voicePhase == VoicePhase.SPEAKING -> "Speaking… Tap mic or orb to interrupt"
        voicePhase == VoicePhase.WAKE_LISTENING || wakeWordEnabled -> "Wake Word Active: Say \"$wakeWord\""
        else -> ""
    }
    if (label.isBlank()) return

    val tint = when (voicePhase) {
        VoicePhase.COMMAND_LISTENING -> JarvisGold
        VoicePhase.SPEAKING -> JarvisCyan
        VoicePhase.WAKE_LISTENING -> JarvisEmerald
        VoicePhase.IDLE -> JarvisCyan
    }

    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(18.dp),
        onClick = onTapInterrupt,
        modifier = Modifier
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .testTag("live_voice_hud_strip")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = label, style = MaterialTheme.typography.bodySmall, color = tint, modifier = Modifier.weight(1f))
                if (voiceNotice != null && voicePhase != VoicePhase.COMMAND_LISTENING) {
                    IconButton(onClick = onDismissNotice, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss notice", tint = JarvisTextMuted)
                    }
                }
            }
            if (voicePhase == VoicePhase.COMMAND_LISTENING) {
                Spacer(modifier = Modifier.height(6.dp))
                val waveTrackColor = JarvisSurfaceElevated
                val waveFillColor = JarvisGold
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    drawRect(color = waveTrackColor)
                    val fraction = (0.15f + rmsProvider() * 0.85f).coerceIn(0.15f, 1f)
                    drawRect(
                        color = waveFillColor,
                        size = size.copy(width = size.width * fraction)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickSheetItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = JarvisSurfaceElevated,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = JarvisMuseBlue)
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = JarvisTextPrimary)
        }
    }
}

@Composable
private fun HudStatusChip(
    text: String,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(999.dp),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412, heightDp = 892, name = "Chat - Light Mode")
@Composable
fun JarvisChatLightPreview() {
    JarvisTheme(themeMode = AppThemeMode.LIGHT) {
        val sampleState = JarvisAgentUiState(
            signedInDisplayName = "Arafat",
            isOnline = true,
            micPermissionGranted = true,
            cameraPermissionGranted = true,
            messages = listOf(
                AgentMessage(sender = MessageSender.USER, text = "Hey Jarvis, run a quick system check."),
                AgentMessage(sender = MessageSender.ASSISTANT, text = "All systems nominal, Sir. Monochrome Light theme active with purple robot telemetry.")
            ),
            settings = JarvisSettings(addressName = "Sir", themeMode = AppThemeMode.LIGHT)
        )
        JarvisChatScreen(
            uiState = sampleState,
            onSendMessage = { _, _ -> },
            onSpeakMessage = {},
            onToggleLiveVoice = {},
            onToggleWakeWord = {},
            onToggleEdgeBorder = {},
            onNavigateRoute = {},
            onOpenUrl = {},
            onRequestWirelessPermissions = {},
            onRequestMicPermission = {},
            onRequestCameraAndMicPermission = {},
            onDismissVoiceNotice = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, widthDp = 412, heightDp = 892, name = "Chat - Dark Mode")
@Composable
fun JarvisChatDarkPreview() {
    JarvisTheme(themeMode = AppThemeMode.DARK) {
        val sampleState = JarvisAgentUiState(
            signedInDisplayName = "Arafat",
            isOnline = true,
            micPermissionGranted = true,
            cameraPermissionGranted = true,
            messages = listOf(
                AgentMessage(sender = MessageSender.USER, text = "Hey Jarvis, run a quick system check."),
                AgentMessage(sender = MessageSender.ASSISTANT, text = "All systems nominal, Sir. Monochrome Dark theme active with purple robot telemetry.")
            ),
            settings = JarvisSettings(addressName = "Sir", themeMode = AppThemeMode.DARK)
        )
        JarvisChatScreen(
            uiState = sampleState,
            onSendMessage = { _, _ -> },
            onSpeakMessage = {},
            onToggleLiveVoice = {},
            onToggleWakeWord = {},
            onToggleEdgeBorder = {},
            onNavigateRoute = {},
            onOpenUrl = {},
            onRequestWirelessPermissions = {},
            onRequestMicPermission = {},
            onRequestCameraAndMicPermission = {},
            onDismissVoiceNotice = {}
        )
    }
}
