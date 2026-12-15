package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agent.AgentRoute
import com.example.agent.JarvisAgentUiState
import com.example.agent.MessageSender
import com.example.avatar.JarvisAvatarState
import com.example.data.SmartReminderEntity
import com.example.settings.JarvisSettings
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBrightCyan
import com.example.ui.theme.JarvisCrimsonAlarm
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDim
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTheme
import com.example.voice.VoicePhase
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun JarvisLiveVoiceScreen(
    uiState: JarvisAgentUiState,
    voiceRmsProvider: () -> Float,
    onToggleLiveVoiceOrBargeIn: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onAddSmartReminder: (title: String, hoursFromNow: Int, isExamOrDeadline: Boolean) -> Unit,
    onConfirmReminderConflict: () -> Unit,
    onDismissReminderConflict: () -> Unit,
    onDeleteReminder: (String) -> Unit,
    onNavigateRoute: (AgentRoute) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var elapsedSec by remember { mutableIntStateOf(0) }
    var reminderTitle by rememberSaveable { mutableStateOf("") }
    var reminderHours by rememberSaveable { mutableIntStateOf(6) }
    var isExamOrDeadline by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.voicePhase, uiState.isProcessing) {
        if (uiState.voicePhase != VoicePhase.IDLE || uiState.isProcessing) {
            while (true) {
                delay(1000L)
                elapsedSec++
            }
        } else {
            elapsedSec = 0
        }
    }

    val latestAssistant = remember(uiState.messages) {
        uiState.messages.lastOrNull { it.sender == MessageSender.ASSISTANT }
    }
    val hasAlert = uiState.guardState.latestAlertBanner != null
    val activeStepIdx = when {
        uiState.isProcessing && latestAssistant?.agentSteps?.isNotEmpty() == true -> 2
        uiState.isProcessing -> 0
        latestAssistant?.agentSteps?.isNotEmpty() == true && latestAssistant.isError -> 3
        latestAssistant?.agentSteps?.isNotEmpty() == true -> 2
        uiState.voicePhase == VoicePhase.COMMAND_LISTENING -> 0
        else -> -1
    }

    val displayName = remember(uiState.signedInDisplayName, uiState.settings.addressName) {
        uiState.signedInDisplayName?.takeIf { it.isNotBlank() } ?: uiState.settings.addressName
    }
    val timeGreeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "$timeGreeting, $displayName",
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                val currentAvatarState = uiState.avatarState
                val heroContainerSize = when (uiState.settings.avatarSize) {
                    com.example.avatar.AvatarSizeOption.SMALL -> 176.dp
                    com.example.avatar.AvatarSizeOption.MEDIUM -> 204.dp
                    com.example.avatar.AvatarSizeOption.LARGE -> 232.dp
                }

                // Centered Unified Hero Avatar (Orb / Robot-Head / Orb + Robot-Head)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(heroContainerSize)
                        .clip(CircleShape)
                        .clickable {
                            if (!uiState.micPermissionGranted) onRequestMicPermission()
                            else onToggleLiveVoiceOrBargeIn()
                        }
                        .testTag("live_voice_orb_barge_in")
                ) {
                    JarvisUnifiedAvatar(
                        state = currentAvatarState,
                        baseSize = 188.dp,
                        avatarStyle = uiState.settings.avatarStyle,
                        robotShape = uiState.settings.robotHeadShape,
                        animationMode = uiState.settings.avatarAnimationMode,
                        sizeOption = uiState.settings.avatarSize,
                        voiceRmsProvider = voiceRmsProvider
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Glowing 9-State Status Pill
                val statusAccent = when {
                    hasAlert -> JarvisCrimsonAlarm
                    else -> avatarAccentForState(currentAvatarState)
                }
                val statusLabel = when (currentAvatarState) {
                    JarvisAvatarState.ERROR -> if (hasAlert) "SECURITY ALERT ACTIVE" else "ATTENTION NEEDED"
                    JarvisAvatarState.SPEAKING -> "SPEAKING..."
                    JarvisAvatarState.LISTENING -> if (uiState.voicePhase == VoicePhase.WAKE_LISTENING) {
                        "WAKE ARMED (${uiState.settings.wakeWord.uppercase()})"
                    } else {
                        "LISTENING..."
                    }
                    JarvisAvatarState.WORKING -> "WORKING..."
                    JarvisAvatarState.SEARCHING -> "SEARCHING LIVE WEB..."
                    JarvisAvatarState.THINKING -> "THINKING..."
                    JarvisAvatarState.HAPPY -> "COMPLETE"
                    JarvisAvatarState.SLEEPING -> "SLEEPING"
                    JarvisAvatarState.IDLE -> "IDLE • ${String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)}"
                }
                Surface(
                    color = JarvisSurface,
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusAccent)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = statusAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                val captionText = when {
                    uiState.liveTranscript.isNotBlank() -> "“${uiState.liveTranscript}”"
                    currentAvatarState == JarvisAvatarState.SPEAKING && latestAssistant != null ->
                        latestAssistant.text.take(110)
                    currentAvatarState == JarvisAvatarState.SEARCHING -> "Searching live web & verifying links…"
                    currentAvatarState == JarvisAvatarState.WORKING -> "Executing autonomous agent steps…"
                    currentAvatarState == JarvisAvatarState.THINKING -> "Reasoning through your request…"
                    currentAvatarState == JarvisAvatarState.ERROR -> "Check Security Shield, License Gate, or API key"
                    currentAvatarState == JarvisAvatarState.SLEEPING -> "Standby sleep mode — tap avatar or Mic to wake"
                    uiState.voicePhase == VoicePhase.COMMAND_LISTENING -> "Speak in বাংলা, हिंदी, or English…"
                    else -> "Tap the Avatar or Mic below to speak"
                }
                Text(
                    text = captionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.liveTranscript.isNotBlank() || currentAvatarState == JarvisAvatarState.SPEAKING) JarvisTextPrimary else JarvisTextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Wide Obsidian Telemetry Glass Card (Image 1 Weather/Status Card style)
                val shieldScore = uiState.shieldState.report.overallScore
                val threatCount = uiState.shieldState.report.highRiskApps.size
                Surface(
                    color = JarvisSurface,
                    border = BorderStroke(1.dp, if (threatCount > 0) JarvisCrimsonAlarm.copy(alpha = 0.6f) else JarvisBorder),
                    shape = RoundedCornerShape(22.dp),
                    onClick = { onNavigateRoute(AgentRoute.SECURITY) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "$shieldScore%",
                            style = MaterialTheme.typography.headlineMedium,
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (threatCount > 0) "$threatCount Threats Found • Security Shield" else "System Clear • ${uiState.licenseState.tier.displayName} Core",
                                style = MaterialTheme.typography.titleSmall,
                                color = JarvisTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (uiState.isOnline) "Online" else "Offline"} • ${uiState.reminders.size} Reminders • ${uiState.pendingTaskCount} Queued",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Security Shield Status",
                            tint = if (threatCount > 0) JarvisCrimsonAlarm else JarvisBrightCyan,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3-Column Rounded Glass Shortcut Tiles (Image 1: Screen / Watch / Memories)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HudQuickActionTile(
                        icon = Icons.Filled.DesktopWindows,
                        title = "Screen",
                        subtitle = if (uiState.settings.alarmGuardArmed) "Guard Armed" else "Family Guard",
                        accent = JarvisEmerald,
                        onClick = { onNavigateRoute(AgentRoute.FAMILY_GUARD) },
                        modifier = Modifier.weight(1f)
                    )
                    val watchLinked = uiState.wearableState.connectedWearable
                    val watchSub = when {
                        watchLinked != null && uiState.wearableState.vitals.heartRateBpm != null ->
                            "${uiState.wearableState.vitals.heartRateBpm} BPM"
                        watchLinked != null -> watchLinked.name.take(12)
                        else -> "Connect BLE"
                    }
                    HudQuickActionTile(
                        icon = Icons.Filled.Watch,
                        title = "Watch Hub",
                        subtitle = watchSub,
                        accent = JarvisBrightCyan,
                        onClick = { onNavigateRoute(AgentRoute.WATCH_HUB) },
                        modifier = Modifier.weight(1f)
                    )
                    HudQuickActionTile(
                        icon = Icons.Filled.Layers,
                        title = "Memories",
                        subtitle = "${uiState.memories.size} Saved",
                        accent = JarvisCyanDim,
                        onClick = { onNavigateRoute(AgentRoute.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (!uiState.micPermissionGranted) onRequestMicPermission()
                            else onToggleLiveVoiceOrBargeIn()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (uiState.voicePhase) {
                                VoicePhase.SPEAKING -> JarvisCrimsonAlarm
                                VoicePhase.COMMAND_LISTENING -> JarvisGold
                                else -> JarvisCyan
                            },
                            contentColor = if (uiState.voicePhase == VoicePhase.SPEAKING) Color.White else JarvisNavy
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("live_voice_primary_button")
                    ) {
                        Icon(
                            imageVector = when (uiState.voicePhase) {
                                VoicePhase.SPEAKING -> Icons.Filled.Stop
                                VoicePhase.COMMAND_LISTENING -> Icons.Filled.GraphicEq
                                else -> Icons.Filled.Mic
                            },
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (uiState.voicePhase) {
                                VoicePhase.SPEAKING -> "Interrupt & Listen"
                                VoicePhase.COMMAND_LISTENING -> "Stop Listening"
                                else -> "Talk Live"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { onToggleWakeWord(!uiState.settings.wakeWordEnabled) },
                        border = BorderStroke(1.dp, if (uiState.settings.wakeWordEnabled) JarvisEmerald else JarvisBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(50.dp).testTag("live_voice_wake_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.settings.wakeWordEnabled) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = null,
                            tint = if (uiState.settings.wakeWordEnabled) JarvisEmerald else JarvisTextMuted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.settings.wakeWordEnabled) "Wake On" else "Wake Off",
                            color = if (uiState.settings.wakeWordEnabled) JarvisEmerald else JarvisTextMuted
                        )
                    }
                }
            }
        }

        // 4-Step Autonomous Agent Execution Tracker
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                border = BorderStroke(1.dp, JarvisBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Agent Execution Pipeline", style = MaterialTheme.typography.titleSmall, color = JarvisBrightCyan)
                    val stages = listOf("1. Plan", "2. Tool Use", "3. Verify", "4. Re-plan")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stages.forEachIndexed { idx, label ->
                            val highlighted = idx <= activeStepIdx
                            Surface(
                                color = if (highlighted) JarvisGold.copy(alpha = 0.18f) else JarvisSurfaceElevated,
                                border = BorderStroke(1.dp, if (highlighted) JarvisGold else JarvisBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (highlighted) JarvisGold else JarvisTextMuted,
                                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                    latestAssistant?.let { reply ->
                        Text(
                            text = reply.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextPrimary,
                            maxLines = 4
                        )
                        OutlinedButton(
                            onClick = { onSpeakText(reply.text) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Replay Voice", color = JarvisCyan)
                        }
                    }
                }
            }
        }

        // Butler Schedule Conflict Prompt (if triggered)
        uiState.pendingReminderConflict?.let { conflict ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisGold.copy(alpha = 0.14f)),
                    border = BorderStroke(1.5.dp, JarvisGold),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("smart_reminder_conflict_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = "Schedule conflict", tint = JarvisGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Schedule Conflict Check", style = MaterialTheme.typography.titleSmall, color = JarvisGold, fontWeight = FontWeight.Bold)
                        }
                        Text(conflict.butlerWarning, style = MaterialTheme.typography.bodySmall, color = JarvisTextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onConfirmReminderConflict,
                                colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("reminder_conflict_confirm_button")
                            ) {
                                Text("Confirm Anyway", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onDismissReminderConflict,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("reminder_conflict_cancel_button")
                            ) {
                                Text("Cancel Plan", color = JarvisTextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Smart Reminders & Conflict-Aware Scheduler
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                border = BorderStroke(1.dp, JarvisBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AlarmAdd, contentDescription = null, tint = JarvisGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Smart Reminders & Exam Guard", style = MaterialTheme.typography.titleSmall, color = JarvisTextPrimary)
                    }
                    OutlinedTextField(
                        value = reminderTitle,
                        onValueChange = { reminderTitle = it },
                        label = { Text("Event (e.g. Physics Exam / Movie with friends)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("live_reminder_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 6, 24).forEach { hrs ->
                            FilterChip(
                                selected = reminderHours == hrs,
                                onClick = { reminderHours = hrs },
                                label = { Text("In ${hrs}h") }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Critical Exam / Deadline", style = MaterialTheme.typography.bodySmall, color = JarvisTextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = isExamOrDeadline, onCheckedChange = { isExamOrDeadline = it })
                    }
                    Button(
                        onClick = {
                            if (reminderTitle.isNotBlank()) {
                                onAddSmartReminder(reminderTitle.trim(), reminderHours, isExamOrDeadline)
                                reminderTitle = ""
                            }
                        },
                        enabled = reminderTitle.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("live_add_reminder_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Smart Reminder", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(uiState.reminders, key = { it.id }) { rem ->
            ReminderRow(reminder = rem, onDelete = { onDeleteReminder(rem.id) })
        }
    }
}

@Composable
private fun ReminderRow(reminder: SmartReminderEntity, onDelete: () -> Unit) {
    val timeText = remember(reminder.dueAtMillis) {
        SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(reminder.dueAtMillis))
    }
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, if (reminder.isExamOrDeadline) JarvisGold.copy(alpha = 0.6f) else JarvisBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(reminder.title, style = MaterialTheme.typography.titleSmall, color = JarvisTextPrimary)
                Text(
                    text = if (reminder.isExamOrDeadline) "CRITICAL DEADLINE • $timeText" else timeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (reminder.isExamOrDeadline) JarvisGold else JarvisTextMuted
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = JarvisCrimsonAlarm)
            }
        }
    }
}

@Composable
private fun HudQuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick,
        modifier = modifier.height(82.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412, heightDp = 892, name = "Agent Mode - Light")
@Composable
fun JarvisAgentModeLightPreview() {
    JarvisTheme(themeMode = com.example.settings.AppThemeMode.LIGHT) {
        val previewState = JarvisAgentUiState(
            signedInDisplayName = "Arafat",
            isOnline = true,
            micPermissionGranted = true,
            licenseState = com.example.license.LicenseStateSnapshot(isUnlocked = true),
            settings = JarvisSettings(addressName = "Sir", themeMode = com.example.settings.AppThemeMode.LIGHT)
        )
        JarvisLiveVoiceScreen(
            uiState = previewState,
            voiceRmsProvider = { 0.35f },
            onToggleLiveVoiceOrBargeIn = {},
            onRequestMicPermission = {},
            onToggleWakeWord = {},
            onSpeakText = {},
            onAddSmartReminder = { _, _, _ -> },
            onConfirmReminderConflict = {},
            onDismissReminderConflict = {},
            onDeleteReminder = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, widthDp = 412, heightDp = 892, name = "Agent Mode - Dark")
@Composable
fun JarvisAgentModePreview() {
    JarvisTheme(themeMode = com.example.settings.AppThemeMode.DARK) {
        val previewState = JarvisAgentUiState(
            signedInDisplayName = "Arafat",
            isOnline = true,
            micPermissionGranted = true,
            licenseState = com.example.license.LicenseStateSnapshot(isUnlocked = true),
            settings = JarvisSettings(addressName = "Sir", themeMode = com.example.settings.AppThemeMode.DARK)
        )
        JarvisLiveVoiceScreen(
            uiState = previewState,
            voiceRmsProvider = { 0.35f },
            onToggleLiveVoiceOrBargeIn = {},
            onRequestMicPermission = {},
            onToggleWakeWord = {},
            onSpeakText = {},
            onAddSmartReminder = { _, _, _ -> },
            onConfirmReminderConflict = {},
            onDismissReminderConflict = {},
            onDeleteReminder = {}
        )
    }
}

