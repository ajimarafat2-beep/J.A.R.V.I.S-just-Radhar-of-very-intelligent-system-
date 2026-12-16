package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.agent.JarvisAgentUiState
import com.example.data.isCompleted
import com.example.data.text
import com.example.agent.MessageSender
import com.example.queue.OfflineTaskEntity
import com.example.queue.TaskStatus
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.voice.VoicePhase
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Agent board (live) screen — the NUSU-style home: a big particle-sphere orb
 * in Jarvis colours, a clean area below it, live conversation captions
 * (what you say on the RIGHT, what Jarvis says on the LEFT) and a timer
 * showing how long the live conversation has lasted.
 */
@Composable
fun JarvisAgentBoardScreen(
    uiState: JarvisAgentUiState,
    onToggleLiveVoice: () -> Unit,
    modifier: Modifier = Modifier,
    voiceRmsProvider: (() -> Float)? = null
) {
    JarvisAgentBoardScreen(
        uiState = uiState,
        onToggleLiveVoice = onToggleLiveVoice,
        onSendCommand = {},
        onRetryTask = {},
        onDeleteTask = {},
        onCancelTask = {},
        onRefreshNews = {},
        modifier = modifier,
        voiceRmsProvider = voiceRmsProvider
    )
}

/**
 * Full agent board — P1-10 / P2-12 status board (tabs: live / running /
 * done / failed, all from OfflineTaskManager), P1-11 quick-command chips,
 * P1-15 home cards (today's news + today's tasks) and the P1-23 live
 * transcript list.
 */
@Composable
fun JarvisAgentBoardScreen(
    uiState: JarvisAgentUiState,
    onToggleLiveVoice: () -> Unit,
    onSendCommand: (String) -> Unit,
    onRetryTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onCancelTask: (Long) -> Unit,
    onRefreshNews: () -> Unit,
    modifier: Modifier = Modifier,
    voiceRmsProvider: (() -> Float)? = null
) {
    val isLive = uiState.voicePhase != VoicePhase.IDLE
    var sessionStart by remember { mutableStateOf<Long?>(null) }
    var elapsedSeconds by remember { mutableStateOf(0L) }
    LaunchedEffect(uiState.voicePhase) {
        if (isLive && sessionStart == null) {
            sessionStart = System.currentTimeMillis()
        }
        if (!isLive) {
            sessionStart = null
            elapsedSeconds = 0L
        }
    }
    LaunchedEffect(sessionStart) {
        val start = sessionStart ?: return@LaunchedEffect
        while (true) {
            elapsedSeconds = (System.currentTimeMillis() - start) / 1000
            delay(1000)
        }
    }
    val statusText = when (uiState.voicePhase) {
        VoicePhase.WAKE_LISTENING -> "Listening for \"Jarvis\"…"
        VoicePhase.COMMAND_LISTENING -> "Listening…"
        VoicePhase.SPEAKING -> "Speaking…"
        VoicePhase.IDLE -> if (uiState.isProcessing) "Working…" else "Tap the orb or mic to talk"
    }

    val runningTasks = uiState.tasks.filter {
        it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING
    }
    val doneTasks = uiState.tasks.filter { it.status == TaskStatus.COMPLETED }
    val failedTasks = uiState.tasks.filter { it.status == TaskStatus.FAILED }
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    val tabTitles = listOf(
        "লাইভ",
        "চলমান (${runningTasks.size})",
        "শেষ (${doneTasks.size})",
        "ব্যর্থ (${failedTasks.size})"
    )

    // P1-15: load today's news summary once, when the board opens.
    LaunchedEffect(Unit) {
        if (uiState.todayNewsSummary == null) onRefreshNews()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .clickable { onToggleLiveVoice() }
                .testTag("agent_board_orb")
        ) {
            JarvisParticleOrb(
                size = 260.dp,
                active = isLive,
                voiceRmsProvider = voiceRmsProvider
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = JarvisTextPrimary
        )
        if (sessionStart != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatElapsed(elapsedSeconds),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = JarvisGold
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        // P1-11 — quick commands: one tap runs the command.
        if (selectedTab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickCommandChip("গান চালাও") { onSendCommand("গান চালাও") }
                QuickCommandChip("আজকের খবর") { onSendCommand("আজকের খবর") }
                QuickCommandChip("টর্চ জ্বালাও") { onSendCommand("টর্চ জ্বালাও") }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // P1-10 / P2-12 — status board tabs.
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth(),
            containerColor = JarvisNavy,
            contentColor = JarvisGold
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedTab == index) JarvisGold else JarvisTextMuted
                        )
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> LiveTranscriptList(
                    uiState = uiState,
                    modifier = Modifier.fillMaxSize()
                )
                1 -> TaskStatusList(
                    tasks = runningTasks,
                    emptyText = "কোনো চলমান টাস্ক নেই, Sir।",
                    onRetryTask = onRetryTask,
                    onDeleteTask = onDeleteTask,
                    onCancelTask = onCancelTask,
                    modifier = Modifier.fillMaxSize()
                )
                2 -> TaskStatusList(
                    tasks = doneTasks,
                    emptyText = "এখনো কোনো টাস্ক শেষ হয়নি।",
                    onRetryTask = onRetryTask,
                    onDeleteTask = onDeleteTask,
                    onCancelTask = onCancelTask,
                    modifier = Modifier.fillMaxSize()
                )
                else -> TaskStatusList(
                    tasks = failedTasks,
                    emptyText = "কোনো ব্যর্থ টাস্ক নেই — ভালো খবর, Sir।",
                    onRetryTask = onRetryTask,
                    onDeleteTask = onDeleteTask,
                    onCancelTask = onCancelTask,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // P1-15 — home cards below the board (live tab only).
        if (selectedTab == 0) {
            Spacer(modifier = Modifier.height(10.dp))
            HomeCard(
                title = "আজকের খবর",
                body = uiState.todayNewsSummary?.takeIf { it.isNotBlank() }
                    ?: "খবরের সারাংশ লোড করতে ট্যাপ করুন।",
                onClick = onRefreshNews
            )
            Spacer(modifier = Modifier.height(8.dp))
            HomeCard(
                title = "আজকের কাজ",
                body = todaysTasksText(uiState),
                onClick = null
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Surface(
            onClick = onToggleLiveVoice,
            shape = CircleShape,
            color = JarvisGold,
            modifier = Modifier
                .size(64.dp)
                .testTag("agent_board_mic_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Talk to Jarvis",
                    tint = JarvisNavy,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** P1-15 — today's tasks from reminders + the pending queue. */
private fun todaysTasksText(uiState: JarvisAgentUiState): String {
    val lines = mutableListOf<String>()
    uiState.reminders.filter { !it.isCompleted }.take(3).forEach { lines.add("• ${it.text}") }
    uiState.tasks.filter {
        it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING
    }.take(3).forEach { lines.add("• ${it.prompt}") }
    return if (lines.isEmpty()) "আজকের জন্য কোনো কাজ নেই, Sir।" else lines.joinToString("\n")
}

@Composable
private fun QuickCommandChip(label: String, onClick: () -> Unit) {
    Surface(
        color = JarvisSurfaceElevated,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("quick_command_chip")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = JarvisGold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun HomeCard(title: String, body: String, onClick: (() -> Unit)?) {
    Surface(
        color = JarvisSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = JarvisCyan,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextPrimary,
                maxLines = 4
            )
        }
    }
}

/** P1-23 — the board captions as a scrolling live transcript list. */
@Composable
private fun LiveTranscriptList(
    uiState: JarvisAgentUiState,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val transcript = uiState.messages.takeLast(30)
    val liveTranscript = uiState.liveTranscript
    // Auto-scroll while the user is at the bottom; leave them alone if scrolled up.
    LaunchedEffect(transcript.size, liveTranscript) {
        if (transcript.isNotEmpty() || liveTranscript.isNotBlank()) {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()
            val total = listState.layoutInfo.totalItemsCount
            if (lastVisible == null || lastVisible.index >= total - 2) {
                listState.animateScrollToItem(total - 1)
            }
        }
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(transcript, key = { it.id }) { message ->
            LiveCaptionRow(
                text = message.text,
                isUser = message.sender == MessageSender.USER
            )
        }
        if (liveTranscript.isNotBlank()) {
            item(key = "live_transcript") {
                LiveCaptionRow(text = "$liveTranscript…", isUser = true)
            }
        }
        if (transcript.isEmpty() && liveTranscript.isBlank()) {
            item {
                Text(
                    text = "Your conversation captions will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextMuted
                )
            }
        }
    }
}

/** P1-10 / P2-12 — one status column of the command centre. */
@Composable
private fun TaskStatusList(
    tasks: List<OfflineTaskEntity>,
    emptyText: String,
    onRetryTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onCancelTask: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tasks.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(text = emptyText, style = MaterialTheme.typography.bodyMedium, color = JarvisTextMuted)
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(tasks, key = { it.id }) { task ->
            TaskStatusRow(
                task = task,
                onRetryTask = onRetryTask,
                onDeleteTask = onDeleteTask,
                onCancelTask = onCancelTask
            )
        }
    }
}

@Composable
private fun TaskStatusRow(
    task: OfflineTaskEntity,
    onRetryTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onCancelTask: (Long) -> Unit
) {
    Surface(
        color = JarvisSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = task.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 2
                )
                Text(
                    text = when (task.status) {
                        TaskStatus.RUNNING -> "চলছে"
                        TaskStatus.PENDING_NETWORK -> "অপেক্ষায়"
                        TaskStatus.COMPLETED -> "শেষ"
                        TaskStatus.FAILED -> "ব্যর্থ"
                        else -> task.status
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisGold
                )
            }
            // P1-4 — show where a resumed task picked up from.
            if (task.checkpointStep.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Checkpoint: step ${task.completedSteps}/${task.totalSteps} — ${task.checkpointStep}",
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisCyan
                )
            }
            if (!task.resultSummary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.resultSummary ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted,
                    maxLines = 3
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (task.status == TaskStatus.FAILED) {
                    IconButton(onClick = { onRetryTask(task.id) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Retry task", tint = JarvisGold)
                    }
                }
                if (task.status == TaskStatus.PENDING_NETWORK || task.status == TaskStatus.RUNNING) {
                    IconButton(onClick = { onCancelTask(task.id) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel task", tint = JarvisTextMuted)
                    }
                }
                IconButton(onClick = { onDeleteTask(task.id) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = JarvisTextMuted)
                }
            }
        }
    }
}

@Composable
private fun LiveCaptionRow(text: String, isUser: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isUser) JarvisCyan.copy(alpha = 0.18f) else JarvisSurface
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

private fun formatElapsed(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}

/** A sphere of tiny glowing dots — Jarvis gold + cyan — slowly rotating. */
@Composable
fun JarvisParticleOrb(
    size: Dp,
    active: Boolean,
    modifier: Modifier = Modifier,
    voiceRmsProvider: (() -> Float)? = null
) {
    val transition = rememberInfiniteTransition(label = "particle_orb")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val points = remember {
        val pts = ArrayList<Triple<Float, Float, Float>>(420)
        val n = 420
        val golden = PI * (3.0 - sqrt(5.0))
        for (i in 0 until n) {
            val y = 1.0 - (i.toDouble() / (n - 1)) * 2.0
            val r = sqrt(1.0 - y * y)
            val theta = golden * i
            pts.add(
                Triple(
                    (cos(theta) * r).toFloat(),
                    y.toFloat(),
                    (sin(theta) * r).toFloat()
                )
            )
        }
        pts
    }
    val goldColor = JarvisGold
    val cyanColor = JarvisCyan
    Canvas(modifier = modifier.size(size)) {
        val radius = size.toPx() / 2f * 0.92f * pulse
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val glowAlpha = if (active) 0.30f else 0.18f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(goldColor.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius * 1.3f
            ),
            radius = radius * 1.3f,
            center = Offset(cx, cy)
        )
        val rot = angle * PI.toFloat() / 180f
        val cosR = cos(rot)
        val sinR = sin(rot)
        val rms = (voiceRmsProvider?.invoke() ?: 0f).coerceIn(0f, 1f)
        val spread = 1f + rms * 0.12f
        points.forEachIndexed { idx, p ->
            val x = p.first * cosR + p.third * sinR
            val z = -p.first * sinR + p.third * cosR
            val depth = (z + 1f) / 2f
            val px = cx + x * radius * spread
            val py = cy + p.second * radius * spread
            val dot = (1.5f + depth * 2.0f).dp.toPx()
            val col = if (idx % 3 == 0) cyanColor else goldColor
            drawCircle(
                color = col.copy(alpha = 0.25f + depth * 0.75f),
                radius = dot,
                center = Offset(px, py)
            )
        }
    }
}
