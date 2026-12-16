package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.agent.AgentMessage
import com.example.data.isCompleted
import com.example.data.remindAtMillis
import com.example.data.text
import com.example.agent.JarvisAgentUiState
import com.example.agent.MessageSender
import com.example.agent.estimateTaskTime
import com.example.queue.TaskStatus
import com.example.voice.VoicePhase
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

/**
 * Agent Mode (2026-11-30 spec) — the first screen after setup.
 *
 * Top: the Jarvis orb (it moves while Jarvis speaks). Below it, on the
 * LEFT a box with tasks + schedule; on the RIGHT Jarvis's name and below
 * it what it is doing. In the remaining space below, live captions:
 * what the USER says on the LEFT, what JARVIS says on the RIGHT
 * (latest instruction, 2026-11-30 — the older NUSU spec had it reversed).
 */
@Composable
fun JarvisAgentModeScreen(
    uiState: JarvisAgentUiState,
    onToggleLiveVoice: () -> Unit,
    onSendCommand: (String) -> Unit,
    onNavigateToChat: () -> Unit,
    voiceRmsProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val isSpeaking = uiState.voicePhase == VoicePhase.SPEAKING
    val isWorking = uiState.isProcessing ||
        uiState.voicePhase == VoicePhase.COMMAND_LISTENING || isSpeaking
    // The orb bobs gently while Jarvis speaks, so it feels alive.
    val bobTransition = rememberInfiniteTransition(label = "orb-bob")
    val bob by bobTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (isSpeaking) -10f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb-bob-y"
    )
    val statusText = when {
        uiState.isProcessing -> "Working…"
        uiState.voicePhase == VoicePhase.COMMAND_LISTENING -> "Listening…"
        isSpeaking -> "Speaking…"
        !uiState.isOnline || uiState.settings.offlineIsolationMode -> "Offline"
        else -> "Ready, Sir"
    }
    val sessionStart = uiState.messages.firstOrNull()?.timestampMillis ?: 0L
    var elapsedSeconds by remember { mutableStateOf(0L) }
    var showRadial by remember { mutableStateOf(false) }
    LaunchedEffect(sessionStart) {
        while (true) {
            elapsedSeconds = if (sessionStart > 0) {
                (System.currentTimeMillis() - sessionStart) / 1000
            } else 0L
            delay(1000)
        }
    }
    val timerText = String.format(
        Locale.getDefault(), "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Orb on top.
        Box(modifier = Modifier.offset(y = bob.dp)) {
            JarvisHologramOrb(
                size = 150.dp,
                activeGold = isWorking,
                animate = isWorking,
                voiceRmsProvider = voiceRmsProvider
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = timerText,
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisTextMuted
        )
        Spacer(modifier = Modifier.height(12.dp))

        // LEFT: tasks + schedule box. RIGHT: name + what it is doing.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = JarvisSurface,
                border = BorderStroke(1.dp, JarvisBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.2f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tasks & Schedule",
                        style = MaterialTheme.typography.titleSmall,
                        color = JarvisCyan,
                        fontWeight = FontWeight.Bold
                    )
                    val pending = uiState.tasks.filter {
                        it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING
                    }
                    if (pending.isEmpty() && uiState.reminders.isEmpty()) {
                        Text("Nothing scheduled, Sir.", color = JarvisTextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    pending.take(4).forEach { task ->
                        Text(
                            text = "• ${task.prompt.take(50)} — ${estimateTaskTime(task)}",
                            color = JarvisTextPrimary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    uiState.reminders.filter { !it.isCompleted }.take(3).forEach { reminder ->
                        val whenText = SimpleDateFormat("h:mm a", Locale.getDefault())
                            .format(Date(reminder.remindAtMillis))
                        Text(
                            text = "• ${reminder.text.take(50)} — $whenText",
                            color = JarvisTextPrimary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "Jarvis",
                    style = MaterialTheme.typography.headlineMedium,
                    color = JarvisGold,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextMuted,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.settings.addressName,
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisCyan,
                    textAlign = TextAlign.End
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live captions: user LEFT, Jarvis RIGHT.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val captions = uiState.messages.takeLast(10)
            if (captions.isEmpty()) {
                Text(
                    text = "Say \"Jarvis\" — or tap the mic — and talk, Sir.",
                    color = JarvisTextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            captions.forEach { message ->
                AgentCaptionBubble(message = message)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleLiveVoice,
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        if (isWorking) JarvisGold else JarvisCyan,
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Talk to Jarvis",
                    tint = JarvisNavy,
                    modifier = Modifier.size(28.dp)
                )
            }
            OutlinedButton(
                onClick = onNavigateToChat,
                border = BorderStroke(1.dp, JarvisCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Open Chat", color = JarvisCyan)
            }
            OutlinedButton(
                onClick = { onSendCommand("Give me this morning's briefing.") },
                border = BorderStroke(1.dp, JarvisCyan),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Briefing", color = JarvisCyan)
            }
            // M15 — radial quick-menu trigger.
            IconButton(
                onClick = { showRadial = true },
                modifier = Modifier
                    .size(48.dp)
                    .background(JarvisSurfaceElevated, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = "Quick menu",
                    tint = JarvisCyan,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
        if (showRadial) {
            JarvisRadialMenu(
                onDismiss = { showRadial = false },
                onAction = { action ->
                    showRadial = false
                    when (action) {
                        RadialAction.CHAT -> onNavigateToChat()
                        RadialAction.BRIEFING -> onSendCommand("Give me this morning's briefing.")
                        RadialAction.SLEEP -> onSendCommand("Go to sleep")
                        RadialAction.TIMER -> onSendCommand("Set a timer for 5 minutes")
                        RadialAction.NEWS -> onSendCommand("Give me today's news.")
                        RadialAction.VOICE -> onToggleLiveVoice()
                    }
                }
            )
        }
    }
}

private enum class RadialAction { CHAT, BRIEFING, SLEEP, TIMER, NEWS, VOICE }

/** Radial quick-menu (M15): actions arranged in a circle around the orb. */
@Composable
private fun JarvisRadialMenu(
    onDismiss: () -> Unit,
    onAction: (RadialAction) -> Unit
) {
    val actions = listOf(
        RadialAction.CHAT to Icons.Filled.Chat,
        RadialAction.BRIEFING to Icons.Filled.Newspaper,
        RadialAction.SLEEP to Icons.Filled.Bedtime,
        RadialAction.TIMER to Icons.Filled.Timer,
        RadialAction.NEWS to Icons.Filled.Article,
        RadialAction.VOICE to Icons.Filled.Mic
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisNavy.copy(alpha = 0.88f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "JARVIS",
            style = MaterialTheme.typography.headlineMedium,
            color = JarvisGold,
            fontWeight = FontWeight.Bold
        )
        actions.forEachIndexed { index, (action, icon) ->
            val angleRad = Math.toRadians(-90.0 + index * 60.0)
            val dx = (120f * cos(angleRad)).dp
            val dy = (120f * sin(angleRad)).dp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(dx, dy)
                    .clickable { onAction(action) }
            ) {
                Surface(
                    color = JarvisSurfaceElevated,
                    border = BorderStroke(1.dp, JarvisGold.copy(alpha = 0.6f)),
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = action.name,
                            tint = JarvisGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = action.name.lowercase().replaceFirstChar { it.uppercase() },
                    color = JarvisTextPrimary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun AgentCaptionBubble(message: AgentMessage) {
    val isUser = message.sender == MessageSender.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            color = if (isUser) JarvisSurfaceElevated else JarvisGold.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, if (isUser) JarvisBorder else JarvisGold.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(0.82f)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = if (isUser) "YOU" else "JARVIS",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUser) JarvisCyan else JarvisGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary
                )
            }
        }
    }
}
