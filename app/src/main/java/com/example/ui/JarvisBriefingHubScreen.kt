package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agent.JarvisAgentUiState
import com.example.data.isCompleted
import com.example.data.remindAtMillis
import com.example.data.text
import com.example.agent.JarvisBackgroundWork
import com.example.agent.JarvisBriefingEngine
import com.example.agent.MessageSender
import com.example.settings.JarvisSettingsRepository
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Briefing hub (M32, M33, M34, M35, M36, M39, M40, M68).
 *
 * The 6am briefing switch uses the dedicated
 * `settings.sixAmBriefingEnabled` / `setSixAmBriefingEnabled` — separate
 * from the 8am morning briefing in Settings, so the two schedules never
 * fight over the same daily work.
 */
@Composable
fun JarvisBriefingHubScreen(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val engine = remember(context) { JarvisBriefingEngine(context) }
    val scrollState = rememberScrollState()

    // --- M33 wake-up briefing state ---
    var wakeUpText by remember { mutableStateOf<String?>(null) }
    var wakeUpNotesLine by remember { mutableStateOf<String?>(null) }

    // --- M34 proactive nudges (prefs "jarvis_proactive_nudges", key "enabled", default true) ---
    val nudgesPrefs = remember(context) {
        context.getSharedPreferences("jarvis_proactive_nudges", Context.MODE_PRIVATE)
    }
    var nudgesEnabled by remember {
        mutableStateOf(nudgesPrefs.getBoolean("enabled", true))
    }

    // --- M35 social briefing ---
    val handlePrefs = remember(context) {
        context.getSharedPreferences("jarvis_channel_handle", Context.MODE_PRIVATE)
    }
    val statsPrefs = remember(context) {
        context.getSharedPreferences("jarvis_channel_stats", Context.MODE_PRIVATE)
    }
    var channelHandle by remember { mutableStateOf(handlePrefs.getString("handle", "") ?: "") }
    var channelStats by remember { mutableStateOf(statsPrefs.getString("stats", "") ?: "") }

    // --- M36 cost watchdog ---
    val subsPrefs = remember(context) {
        context.getSharedPreferences("jarvis_subscriptions", Context.MODE_PRIVATE)
    }
    var subscriptions by remember { mutableStateOf(loadSubscriptions(subsPrefs)) }
    var subName by remember { mutableStateOf("") }
    var subAmount by remember { mutableStateOf("") }
    var subRenewal by remember { mutableStateOf("") }

    // --- M40 business dashboard ---
    val businessPrefs = remember(context) {
        context.getSharedPreferences("jarvis_business_log", Context.MODE_PRIVATE)
    }
    var businessEntries by remember { mutableStateOf(loadBusinessEntries(businessPrefs)) }
    var businessKind by remember { mutableStateOf("Sales") }
    var businessAmount by remember { mutableStateOf("") }
    var businessNote by remember { mutableStateOf("") }

    // --- M68 email triage ---
    val triagePrefs = remember(context) {
        context.getSharedPreferences("jarvis_triage_rules", Context.MODE_PRIVATE)
    }
    var triageRules by remember { mutableStateOf(loadTriageRules(triagePrefs)) }
    var triageMatch by remember { mutableStateOf("") }
    var triageLabel by remember { mutableStateOf("") }

    val overnightReport = remember(uiState.tasks, uiState.reminders, uiState.messages) {
        engine.compileOvernightReport(uiState.tasks, uiState.reminders, uiState.messages)
    }
    val waitingQuestions = remember(uiState.messages) {
        uiState.messages.filter { it.sender == MessageSender.USER }.takeLast(3)
    }
    val now = Calendar.getInstance()
    val hour = now.get(Calendar.HOUR_OF_DAY)
    val welcomeGreeting = when (hour) {
        in 0..4 -> "Good night, Sir — welcome home."
        in 5..11 -> "Good morning, Sir — welcome home."
        in 12..16 -> "Good afternoon, Sir — welcome home."
        else -> "Good evening, Sir — welcome home."
    }
    val recapText = remember(uiState.messages, uiState.tasks) {
        engine.compileRecap(uiState.messages, uiState.tasks)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Briefing Hub",
            style = MaterialTheme.typography.titleLarge,
            color = JarvisTextPrimary,
            fontWeight = FontWeight.Bold
        )

        // ---------- M32: 6am voice briefing + overnight report + needs you ----------
        BriefingCard(title = "6am voice briefing") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Daily 6am voice briefing",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = uiState.settings.sixAmBriefingEnabled,
                    onCheckedChange = { enabled ->
                        settingsRepo.setSixAmBriefingEnabled(enabled)
                        if (enabled) {
                            JarvisBackgroundWork.scheduleDaily(
                                context, 6, 0, "morning_briefing"
                            )
                        } else {
                            JarvisBackgroundWork.cancelDaily(context)
                        }
                    }
                )
            }
            Text(
                text = if (uiState.settings.sixAmBriefingEnabled) {
                    "On — Jarvis will brief you at 6:00am."
                } else {
                    "Off — turn on for a 6:00am briefing."
                },
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Overnight report",
                style = MaterialTheme.typography.titleSmall,
                color = JarvisGold,
                fontWeight = FontWeight.Bold
            )
            overnightReport.forEach { item ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Needs you",
                style = MaterialTheme.typography.titleSmall,
                color = JarvisGold,
                fontWeight = FontWeight.Bold
            )
            if (waitingQuestions.isEmpty()) {
                Text(
                    text = "No questions waiting for you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted
                )
            } else {
                waitingQuestions.forEach { message ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• ${message.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextPrimary
                    )
                }
            }
            Text(
                text = "Everything else was handled silently.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onSendMessage("Read me this morning's briefing out loud, Sir.") },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Play briefing now", color = JarvisTextPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Real phone calls need a paid telephony service — in-app voice briefing works now.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted
            )
        }

        // ---------- M33: wake-up briefing ----------
        BriefingCard(title = "Wake-up briefing") {
            Button(
                onClick = {
                    val due = uiState.reminders
                        .filter { !it.isCompleted && it.remindAtMillis <= System.currentTimeMillis() }
                        .sortedBy { it.remindAtMillis }
                    val briefing = engine.compileWakeUpBriefing(
                        Calendar.getInstance(), due, uiState.todayNewsSummary
                    )
                    val written = engine.writeWakeUpNotes(due.take(3).map { it.text })
                    wakeUpText = briefing
                    wakeUpNotesLine = if (written) {
                        "Notes written to notes/wake_up.txt"
                    } else {
                        "Could not write notes/wake_up.txt — not available yet."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Build wake-up briefing", color = JarvisTextPrimary)
            }
            wakeUpText?.let { text ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = text, style = MaterialTheme.typography.bodyMedium, color = JarvisTextPrimary)
            }
            wakeUpNotesLine?.let { line ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = line, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
            }
        }

        // ---------- M34: proactive ----------
        BriefingCard(title = "Proactive") {
            Text(
                text = welcomeGreeting,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.Bold
            )
            if (!uiState.todayNewsSummary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = uiState.todayNewsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Proactive nudges",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = nudgesEnabled,
                    onCheckedChange = { enabled ->
                        nudgesEnabled = enabled
                        nudgesPrefs.edit().putBoolean("enabled", enabled).apply()
                    }
                )
            }
            Text(
                text = if (nudgesEnabled) "Jarvis may nudge you proactively." else "Proactive nudges are off.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted
            )
        }

        // ---------- M35: social briefing ----------
        BriefingCard(title = "Social briefing") {
            OutlinedTextField(
                value = channelHandle,
                onValueChange = {
                    channelHandle = it
                    handlePrefs.edit().putString("handle", it).apply()
                },
                label = { Text(text = "Channel handle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = channelStats,
                onValueChange = {
                    channelStats = it
                    statsPrefs.edit().putString("stats", it).apply()
                },
                label = { Text(text = "Last-known stats") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            val socialItem = remember(channelHandle, channelStats) {
                engine.compileSocialBriefing(
                    channelHandle.ifBlank { "—" },
                    channelStats.ifBlank { "none recorded yet" }
                )
            }
            Text(
                text = socialItem.title,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = socialItem.body,
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onSendMessage(
                        "Check my TikTok/YouTube channel stats for $channelHandle " +
                            "and summarize views and likes."
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Check live stats", color = JarvisTextPrimary)
            }
        }

        // ---------- M36: cost watchdog ----------
        BriefingCard(title = "Cost watchdog") {
            OutlinedTextField(
                value = subName,
                onValueChange = { subName = it },
                label = { Text(text = "Subscription name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = subAmount,
                onValueChange = { subAmount = it },
                label = { Text(text = "Amount") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = subRenewal,
                onValueChange = { subRenewal = it },
                label = { Text(text = "Renewal date (yyyy-MM-dd)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (subName.isBlank()) return@Button
                    val updated = subscriptions + SubscriptionEntry(subName.trim(), subAmount.trim(), subRenewal.trim())
                    subscriptions = updated
                    saveSubscriptions(subsPrefs, updated)
                    subName = ""
                    subAmount = ""
                    subRenewal = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Add subscription", color = JarvisTextPrimary)
            }
            if (subscriptions.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No subscriptions tracked yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted
                )
            } else {
                subscriptions.forEach { entry ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.name} — ${entry.amount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (renewsSoon(entry.renewal)) JarvisGold else JarvisTextPrimary,
                                fontWeight = if (renewsSoon(entry.renewal)) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = if (renewsSoon(entry.renewal)) {
                                    "Renews ${entry.renewal} — Renews soon"
                                } else {
                                    "Renews ${entry.renewal}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (renewsSoon(entry.renewal)) JarvisGold else JarvisTextMuted
                            )
                        }
                        TextButton(onClick = {
                            val updated = subscriptions - entry
                            subscriptions = updated
                            saveSubscriptions(subsPrefs, updated)
                        }) {
                            Text(text = "Delete", color = JarvisTextPrimary)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onSendMessage("Scan my Gmail for subscription renewals and unpaid invoices and list them.")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Scan Gmail")
            }
        }

        // ---------- M39: event recap ----------
        BriefingCard(title = "Event recap") {
            Text(
                text = recapText,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Jarvis recap", recapText))
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Copy recap", color = JarvisTextPrimary)
            }
        }

        // ---------- M40: business dashboard ----------
        BriefingCard(title = "Business dashboard") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BusinessKinds.forEach { kind ->
                    val selected = businessKind == kind
                    Button(
                        onClick = { businessKind = kind },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) JarvisGold else JarvisSurface
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = kind, color = JarvisTextPrimary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = businessAmount,
                onValueChange = { businessAmount = it },
                label = { Text(text = "Amount") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = businessNote,
                onValueChange = { businessNote = it },
                label = { Text(text = "Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val amount = businessAmount.trim().toDoubleOrNull() ?: return@Button
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    val updated = businessEntries + BusinessEntry(
                        kind = businessKind,
                        amount = amount,
                        note = businessNote.trim(),
                        date = today
                    )
                    businessEntries = updated
                    saveBusinessEntries(businessPrefs, updated)
                    businessAmount = ""
                    businessNote = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Add entry", color = JarvisTextPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            val totals = remember(businessEntries) {
                BusinessKinds.associateWith { kind ->
                    businessEntries.filter { it.kind == kind }.sumOf { it.amount }
                }
            }
            totals.forEach { (kind, total) ->
                Text(
                    text = "$kind: $total",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            val maxTotal = totals.values.maxOrNull() ?: 0.0
            if (maxTotal > 0.0) {
                val goldColor = JarvisGold
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    val barWidth = size.width / (BusinessKinds.size * 2f)
                    BusinessKinds.forEachIndexed { index, kind ->
                        val total = totals[kind] ?: 0.0
                        val barHeight = if (maxTotal > 0.0) {
                            (total / maxTotal).toFloat() * size.height
                        } else {
                            0f
                        }
                        val left = index * 2f * barWidth + barWidth / 2f
                        drawRect(
                            color = goldColor,
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BusinessKinds.forEach { kind ->
                        Text(
                            text = kind,
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisTextMuted
                        )
                    }
                }
            } else {
                Text(
                    text = "No business entries yet — add one above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted
                )
            }
        }

        // ---------- M68: email triage ----------
        BriefingCard(title = "Email triage") {
            OutlinedTextField(
                value = triageMatch,
                onValueChange = { triageMatch = it },
                label = { Text(text = "Match (sender or subject)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = triageLabel,
                onValueChange = { triageLabel = it },
                label = { Text(text = "Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (triageMatch.isBlank() || triageLabel.isBlank()) return@Button
                    val updated = triageRules + TriageRule(triageMatch.trim(), triageLabel.trim())
                    triageRules = updated
                    saveTriageRules(triagePrefs, updated)
                    triageMatch = ""
                    triageLabel = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Add rule", color = JarvisTextPrimary)
            }
            if (triageRules.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No triage rules yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted
                )
            } else {
                triageRules.forEach { rule ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${rule.match} → ${rule.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            val updated = triageRules - rule
                            triageRules = updated
                            saveTriageRules(triagePrefs, updated)
                        }) {
                            Text(text = "Delete", color = JarvisTextPrimary)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val rulesText = if (triageRules.isEmpty()) {
                        "no rules saved"
                    } else {
                        triageRules.joinToString("; ") { "${it.match} -> ${it.label}" }
                    }
                    onSendMessage("Triage my Gmail inbox using these rules: $rulesText")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Triage now")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun BriefingCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = JarvisSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = JarvisGold,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

// ---------- M36 cost watchdog: prefs JSON "jarvis_subscriptions" ----------

private data class SubscriptionEntry(val name: String, val amount: String, val renewal: String)

private fun loadSubscriptions(prefs: SharedPreferences): List<SubscriptionEntry> {
    val raw = prefs.getString("subscriptions", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            SubscriptionEntry(
                name = obj.optString("name"),
                amount = obj.optString("amount"),
                renewal = obj.optString("renewal")
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveSubscriptions(prefs: SharedPreferences, entries: List<SubscriptionEntry>) {
    val array = JSONArray()
    entries.forEach { entry ->
        array.put(
            JSONObject()
                .put("name", entry.name)
                .put("amount", entry.amount)
                .put("renewal", entry.renewal)
        )
    }
    prefs.edit().putString("subscriptions", array.toString()).apply()
}

private fun renewsSoon(renewal: String): Boolean {
    if (renewal.isBlank()) return false
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(renewal) ?: return false
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val todayStart = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(today) ?: return false
        val days = (parsed.time - todayStart.time) / 86_400_000L
        days in 0..7
    }.getOrDefault(false)
}

// ---------- M40 business dashboard: prefs JSON "jarvis_business_log" ----------

private val BusinessKinds = listOf("Sales", "Money", "Meals", "Habits")

private data class BusinessEntry(
    val kind: String,
    val amount: Double,
    val note: String,
    val date: String
)

private fun loadBusinessEntries(prefs: SharedPreferences): List<BusinessEntry> {
    val raw = prefs.getString("entries", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            BusinessEntry(
                kind = obj.optString("kind"),
                amount = obj.optDouble("amount", 0.0),
                note = obj.optString("note"),
                date = obj.optString("date")
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveBusinessEntries(prefs: SharedPreferences, entries: List<BusinessEntry>) {
    val array = JSONArray()
    entries.forEach { entry ->
        array.put(
            JSONObject()
                .put("kind", entry.kind)
                .put("amount", entry.amount)
                .put("note", entry.note)
                .put("date", entry.date)
        )
    }
    prefs.edit().putString("entries", array.toString()).apply()
}

// ---------- M68 email triage: prefs JSON "jarvis_triage_rules" ----------

private data class TriageRule(val match: String, val label: String)

private fun loadTriageRules(prefs: SharedPreferences): List<TriageRule> {
    val raw = prefs.getString("rules", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            TriageRule(match = obj.optString("match"), label = obj.optString("label"))
        }
    }.getOrDefault(emptyList())
}

private fun saveTriageRules(prefs: SharedPreferences, rules: List<TriageRule>) {
    val array = JSONArray()
    rules.forEach { rule ->
        array.put(JSONObject().put("match", rule.match).put("label", rule.label))
    }
    prefs.edit().putString("rules", array.toString()).apply()
}
