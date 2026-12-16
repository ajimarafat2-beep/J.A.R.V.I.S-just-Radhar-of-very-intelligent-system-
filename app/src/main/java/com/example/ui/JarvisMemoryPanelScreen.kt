package com.example.ui

import android.content.Intent
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agent.JarvisAgentUiState
import com.example.data.isCompleted
import com.example.data.remindAtMillis
import com.example.data.text
import com.example.agent.JarvisMemoryEngine
import com.example.agent.MemoryEntity
import com.example.agent.MemoryStore
import com.example.agent.MessageSender
import com.example.queue.TaskStatus
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Memory panel: how Jarvis remembers, the Note Galaxy-lite topic map,
 * facts grouped by topic, capture / export / import, unfinished-task
 * nudges, and RAG quality for the last Q&A.
 */
@Composable
fun JarvisMemoryPanelScreen(
    uiState: JarvisAgentUiState,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(context) { JarvisMemoryEngine(context) }
    val store = remember(context) { MemoryStore(context) }

    var facts by remember { mutableStateOf<List<MemoryEntity>>(emptyList()) }
    var newFact by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var ragMetrics by remember { mutableStateOf<JarvisMemoryEngine.RagMetrics?>(null) }

    fun refreshFacts() {
        scope.launch {
            facts = store.memories.first()
        }
    }

    LaunchedEffect(Unit) {
        facts = store.memories.first()
    }

    // RAG metrics for the last Q&A pair.
    LaunchedEffect(uiState.messages.size) {
        val lastUser = uiState.messages.lastOrNull { it.sender == MessageSender.USER }
        val lastAssistant = uiState.messages.lastOrNull { it.sender == MessageSender.ASSISTANT }
        if (lastUser != null && lastAssistant != null) {
            ragMetrics = engine.retrievalMetrics(lastUser.text, lastAssistant.text)
        } else {
            ragMetrics = null
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = try {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }
            } catch (e: Exception) {
                null
            }
            if (text == null) {
                statusMessage = "Could not read that file."
                return@launch
            }
            val count = engine.importFactsJson(text)
            statusMessage = if (count < 0) {
                "Import failed — that file is not a facts JSON array."
            } else {
                "Imported $count fact(s)."
            }
            refreshFacts()
        }
    }

    fun shareText(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    val grouped = remember(facts) {
        facts.groupBy { engine.topicOf(it.fact) }
    }
    val topicCount = grouped.keys.size

    val unfinishedTasks = uiState.tasks.filter {
        it.status == TaskStatus.PENDING_NETWORK || it.status == TaskStatus.RUNNING
    }
    val now = System.currentTimeMillis()
    val overdueReminders = uiState.reminders.filter {
        !it.isCompleted && it.remindAtMillis < now
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Memory",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = JarvisTextPrimary
        )

        // --- How his memory works ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "HOW HIS MEMORY WORKS",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = JarvisCyan
                )
                Text("1. CAPTURE — Jarvis saves only facts you ask it to remember.", color = JarvisTextPrimary)
                Text("2. COMPRESS — Duplicates are merged and short notes are cleaned up.", color = JarvisTextPrimary)
                Text("3. INJECT — The facts relevant to your question are added to the answer.", color = JarvisTextPrimary)
                Text(
                    text = "Facts stored: ${facts.size}  •  Topics: $topicCount",
                    color = JarvisTextMuted
                )
            }
        }

        // --- Note Galaxy-lite ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = "Note Galaxy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                Text(
                    text = "One cluster per topic — dot count is the fact count.",
                    color = JarvisTextMuted
                )
                Spacer(Modifier.height(8.dp))
                if (grouped.isEmpty()) {
                    Text(
                        text = "No facts yet — save your first memory below.",
                        color = JarvisTextMuted
                    )
                } else {
                    val textPrimaryColor = JarvisTextPrimary
                    val cyanColor = JarvisCyan
                    val goldColor = JarvisGold
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .background(JarvisSurfaceElevated, RoundedCornerShape(12.dp))
                    ) {
                        val topics = grouped.entries.toList()
                        val labelPaint = Paint().apply {
                            color = textPrimaryColor.toArgb()
                            textSize = 30f
                            textAlign = Paint.Align.CENTER
                            isAntiAlias = true
                        }
                        topics.forEachIndexed { topicIndex, (topic, topicFacts) ->
                            val centerX = size.width * (topicIndex + 1f) / (topics.size + 1f)
                            val centerY = size.height * (0.32f + 0.36f * (topicIndex % 2))
                            val dotCount = minOf(topicFacts.size, 12)
                            for (i in 0 until dotCount) {
                                val angle = i * 2.4f
                                val radius = 14f + (i % 4) * 11f
                                val dot = Offset(
                                    centerX + cos(angle) * radius,
                                    centerY + sin(angle) * radius
                                )
                                drawCircle(
                                    color = if (i % 2 == 0) cyanColor else goldColor,
                                    radius = 7f,
                                    center = dot
                                )
                            }
                            drawContext.canvas.nativeCanvas.drawText(
                                "$topic (${topicFacts.size})",
                                centerX,
                                centerY + 62f,
                                labelPaint
                            )
                        }
                    }
                }
            }
        }

        // --- Facts grouped by topic ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Facts by topic",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                if (grouped.isEmpty()) {
                    Text("Nothing remembered yet.", color = JarvisTextMuted)
                } else {
                    grouped.forEach { (topic, topicFacts) ->
                        Text(
                            text = topic.replaceFirstChar { it.uppercaseChar() },
                            fontWeight = FontWeight.Bold,
                            color = JarvisGold
                        )
                        topicFacts.forEach { memory ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = memory.fact,
                                    color = JarvisTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    scope.launch {
                                        store.forget(memory.id)
                                        refreshFacts()
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete fact",
                                        tint = JarvisAlertRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Capture a fact ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Remember that…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                OutlinedTextField(
                    value = newFact,
                    onValueChange = { newFact = it },
                    placeholder = { Text("e.g. My meeting is at 10am on Mondays", color = JarvisTextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3
                )
                Button(
                    onClick = {
                        val text = newFact.trim()
                        if (text.isBlank()) return@Button
                        scope.launch {
                            if (engine.captureFact(text)) {
                                newFact = ""
                                statusMessage = "Saved — Jarvis will remember that."
                                refreshFacts()
                            } else {
                                statusMessage = "Could not save that fact."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan,
                        contentColor = JarvisTextPrimary
                    )
                ) {
                    Text("Save")
                }
            }
        }

        // --- Unfinished-task nudges ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pick up where you left off",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                if (unfinishedTasks.isEmpty() && overdueReminders.isEmpty()) {
                    Text("Nothing waiting — you're all caught up.", color = JarvisTextMuted)
                } else {
                    unfinishedTasks.forEach { task ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(task.prompt, color = JarvisTextPrimary)
                                val progress = if (task.totalSteps > 0) {
                                    "Step ${task.completedSteps}/${task.totalSteps}"
                                } else if (task.checkpointStep.isNotBlank()) {
                                    task.checkpointStep
                                } else {
                                    "Waiting for network"
                                }
                                Text(progress, color = JarvisTextMuted)
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(onClick = { onSendMessage(task.prompt) }) {
                                Text("Resume")
                            }
                        }
                    }
                    overdueReminders.forEach { reminder ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(reminder.text, color = JarvisTextPrimary)
                                Text(
                                    text = "Was due ${dateFormat.format(Date(reminder.remindAtMillis))}",
                                    color = JarvisAlertRed
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(onClick = { onSendMessage(reminder.text) }) {
                                Text("Ask Jarvis")
                            }
                        }
                    }
                }
            }
        }

        // --- Export / import ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Backup & restore",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            val json = engine.exportFactsJson(engine.getAllFacts())
                            shareText(json, "Share memory as JSON")
                        }
                    }) {
                        Text("Share as JSON")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val markdown = engine.exportFactsMarkdown(engine.getAllFacts())
                            shareText(markdown, "Share facts.md")
                        }
                    }) {
                        Text("Share as facts.md")
                    }
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("text/*")) }) {
                    Text("Import facts")
                }
                statusMessage?.let {
                    Text(it, color = JarvisEmerald)
                }
            }
        }

        // --- RAG metrics for the last Q&A ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, JarvisBorder)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Last answer — memory check",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JarvisTextPrimary
                )
                val metrics = ragMetrics
                if (metrics == null) {
                    Text(
                        text = "Ask Jarvis a question to see retrieval quality here.",
                        color = JarvisTextMuted
                    )
                } else {
                    Text("Facts retrieved: ${metrics.retrievedCount}", color = JarvisTextPrimary)
                    Text("Faithfulness: ${metrics.faithfulnessPct}%", color = JarvisTextPrimary)
                    Text("Relevance: ${metrics.relevancePct}%", color = JarvisTextPrimary)
                }
            }
        }
    }
}
