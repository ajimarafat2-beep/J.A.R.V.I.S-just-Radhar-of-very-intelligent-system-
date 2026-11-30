package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.agent.JarvisAgentUiState
import com.example.agent.JarvisAntiTheft
import com.example.agent.JarvisPlugin
import com.example.agent.JarvisPluginManager
import com.example.agent.JarvisScamPatterns
import com.example.agent.JarvisSkillSpector
import com.example.settings.JarvisSettingsRepository
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * System Hub (M26/M27/M28/M29/M30/M52/M53/M55/M56): Safety, Plugins,
 * multi-agent team, CODEX loop and the release checklist in one screen.
 *
 * The write-actions toggle uses the central
 * `settings.writeActionsEnabled` / `settingsRepo.setWriteActionsEnabled`
 * — the same key the safety gate reads, so the toggle, the gate and the
 * ViewModel can never disagree.
 */
@Composable
fun JarvisSystemHubScreen(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    onSendMessage: (String) -> Unit,
    onRunVoiceCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pluginManager = remember(context) { JarvisPluginManager(context.applicationContext) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "System Hub",
            color = JarvisTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Safety, plugins, the agent team, CODEX and the release checklist.",
            color = JarvisTextMuted,
            fontSize = 13.sp
        )

        SafetySection(uiState = uiState, context = context, settingsRepo = settingsRepo)
        PluginsSection(pluginManager = pluginManager, context = context, scope = scope)
        TeamSection(uiState = uiState, onSendMessage = onSendMessage)
        CodexSection()
        ReleaseChecklistSection(context = context, onRunVoiceCheck = onRunVoiceCheck)
    }
}

// ---------------------------------------------------------------------------
// Shared bits
// ---------------------------------------------------------------------------

@Composable
private fun HubCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = JarvisCyan,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun StatusDot(ok: Boolean) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(if (ok) JarvisEmerald else JarvisAlertRed, CircleShape)
    )
}

@Composable
private fun HubTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = JarvisTextMuted) },
        singleLine = singleLine,
        minLines = minLines,
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = JarvisTextPrimary,
            unfocusedTextColor = JarvisTextPrimary,
            focusedBorderColor = JarvisCyan,
            unfocusedBorderColor = JarvisBorder,
            cursorColor = JarvisCyan
        )
    )
}

// ---------------------------------------------------------------------------
// Safety (M26 / M27 / M28 / M30)
// ---------------------------------------------------------------------------

@Composable
private fun SafetySection(
    uiState: JarvisAgentUiState,
    context: Context,
    settingsRepo: JarvisSettingsRepository
) {
    val deviceSecure = remember { JarvisAntiTheft.deviceSecure(context) }
    val simState = remember { JarvisAntiTheft.simStateText(context) }
    val findHubInstalled = remember { JarvisAntiTheft.findHubInstalled(context) }
    val appLockOn = JarvisAntiTheft.appLockOn(uiState.settings)

    var scamInput by remember { mutableStateOf("") }
    var scamResult by remember { mutableStateOf<String?>(null) }

    HubCard(title = "Safety") {
        // Anti-theft checklist (M26)
        Text("Anti-theft", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        AntiTheftRow(
            label = "Device lock",
            status = if (deviceSecure) "On" else "Not set",
            ok = deviceSecure,
            actionLabel = if (deviceSecure) null else "Open Settings",
            onAction = {
                context.startActivity(
                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )
        AntiTheftRow(
            label = "SIM state",
            status = simState,
            ok = simState == "Ready",
            actionLabel = null,
            onAction = null
        )
        AntiTheftRow(
            label = "Find Hub",
            status = if (findHubInstalled) "Installed" else "Not installed",
            ok = findHubInstalled,
            actionLabel = if (findHubInstalled) "Open" else "Get it",
            onAction = {
                val pkg = "com.google.android.apps.adm"
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    context.startActivity(launch)
                } else {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        )
        AntiTheftRow(
            label = "App lock",
            status = if (appLockOn) "On" else "Off",
            ok = appLockOn,
            actionLabel = null,
            onAction = null
        )
        if (uiState.shieldState.report.highRiskApps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${uiState.shieldState.report.highRiskApps.size} high-risk app(s) flagged by Shield — see the Security screen, Sir.",
                color = JarvisAlertRed,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Scam check (M27)", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        JarvisScamPatterns.patterns.forEach { pattern ->
            Text(
                text = "• ${pattern.name}",
                color = JarvisTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(text = pattern.description, color = JarvisTextMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(6.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        HubTextField(value = scamInput, onValueChange = { scamInput = it }, label = "Paste a message to check")
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val matched = JarvisScamPatterns.checkScam(scamInput)
                scamResult = if (matched.isEmpty()) {
                    "No known scam pattern found."
                } else {
                    "Matched: " + matched.joinToString(", ") { it.name }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisTextPrimary)
        ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Check this message")
        }
        scamResult?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = JarvisGold, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Write actions (M28)", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Allow write actions",
                color = JarvisTextPrimary,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = uiState.settings.writeActionsEnabled,
                onCheckedChange = { enabled ->
                    settingsRepo.setWriteActionsEnabled(enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = JarvisCyan,
                    checkedTrackColor = JarvisSurfaceElevated
                )
            )
        }
        Text(
            text = "When off, Jarvis will not send, delete, pay, uninstall or transfer anything.",
            color = JarvisTextMuted,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Safety rules (M30)", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Jarvis never gives medical advice — general information only, see a doctor.",
            color = JarvisTextMuted,
            fontSize = 13.sp
        )
        Text(
            text = "Agent mode stays sandboxed: only your own phone and accounts, never other people's systems.",
            color = JarvisTextMuted,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun AntiTheftRow(
    label: String,
    status: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusDot(ok = ok)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, color = JarvisTextPrimary, modifier = Modifier.weight(1f))
        Text(text = status, color = JarvisTextMuted, fontSize = 13.sp)
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(onClick = onAction) { Text(actionLabel, fontSize = 12.sp) }
        }
    }
}

// ---------------------------------------------------------------------------
// Plugins (M52 / M29)
// ---------------------------------------------------------------------------

@Composable
private fun PluginsSection(
    pluginManager: JarvisPluginManager,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope
) {
    var plugins by remember { mutableStateOf(pluginManager.loadPlugins()) }
    var importResult by remember { mutableStateOf<String?>(null) }

    val pickPluginFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            }.getOrNull()
            val result = when {
                text.isNullOrBlank() -> "Could not read that file, Sir."
                else -> {
                    val added = pluginManager.addPluginFromJson(text)
                    if (added != null) "Plugin \"${added.name}\" added, Sir." else "That file is not a valid plugin, Sir."
                }
            }
            withContext(Dispatchers.Main) {
                plugins = pluginManager.loadPlugins()
                importResult = result
            }
        }
    }

    HubCard(title = "Plugins — declarative JSON skills") {
        Text(
            text = "Plugins are declarative JSON skills — no code execution.",
            color = JarvisTextMuted,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (plugins.isEmpty()) {
            Text(text = "No plugins installed yet, Sir.", color = JarvisTextMuted, fontSize = 13.sp)
        }
        plugins.forEach { plugin ->
            PluginRow(
                plugin = plugin,
                onToggle = { enabled ->
                    pluginManager.savePlugin(plugin.copy(enabled = enabled))
                    plugins = pluginManager.loadPlugins()
                },
                onDelete = {
                    pluginManager.deletePlugin(plugin.id)
                    plugins = pluginManager.loadPlugins()
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(onClick = { pickPluginFile.launch(arrayOf("application/json")) }) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add plugin from file (.json)")
        }
        importResult?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = JarvisGold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun PluginRow(
    plugin: JarvisPlugin,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val score = JarvisSkillSpector.scorePlugin(plugin)
    val verdict = JarvisSkillSpector.verdict(score)
    val badgeColor = when {
        score >= 80 -> JarvisEmerald
        score >= 50 -> JarvisGold
        else -> JarvisAlertRed
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = JarvisSurfaceElevated),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = plugin.name, color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
                    Text(text = plugin.description, color = JarvisTextMuted, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .background(badgeColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(text = "$verdict · $score", color = JarvisTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = "Triggers: ${plugin.triggers.joinToString(", ")}",
                color = JarvisTextMuted,
                fontSize = 12.sp
            )
            Text(
                text = "Action: ${plugin.actionType} → ${plugin.actionValue}",
                color = JarvisTextMuted,
                fontSize = 12.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide reasons" else "Why this score?", color = JarvisCyan, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.weight(1f))
                Switch(
                    checked = plugin.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = JarvisCyan,
                        checkedTrackColor = JarvisSurface
                    )
                )
                OutlinedButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete plugin")
                }
            }
            if (expanded) {
                JarvisSkillSpector.scoreReasons(plugin).forEach { reason ->
                    Text(text = "• $reason", color = JarvisTextMuted, fontSize = 12.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Multi-agent team (M53)
// ---------------------------------------------------------------------------

@Composable
private fun TeamSection(uiState: JarvisAgentUiState, onSendMessage: (String) -> Unit) {
    val specialists = listOf(
        "Coordinator" to "Plans the work and hands tasks to the right specialist.",
        "Researcher" to "Searches the web and verifies facts before answering.",
        "Device" to "Controls this phone — apps, settings, calls and files.",
        "Writer" to "Drafts messages, summaries and documents for you."
    )
    val status = if (uiState.isProcessing) "Working" else "Idle"
    HubCard(title = "Multi-agent team") {
        specialists.forEach { (name, role) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusDot(ok = uiState.isProcessing)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = name, color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
                    Text(text = role, color = JarvisTextMuted, fontSize = 12.sp)
                }
                Text(text = status, color = if (uiState.isProcessing) JarvisGold else JarvisTextMuted, fontSize = 12.sp)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                onSendMessage("Compile this morning's brief from the team: research, device, and writing status.")
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisTextPrimary)
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Compile brief from the team")
        }
    }
}

// ---------------------------------------------------------------------------
// CODEX loop (M55) — brace / parenthesis / bracket balance only
// ---------------------------------------------------------------------------

@Composable
private fun CodexSection() {
    var codeInput by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var fixedCode by remember { mutableStateOf<String?>(null) }

    HubCard(title = "CODEX — Verify & Fix") {
        Text(
            text = "Paste code to check bracket balance. CODEX appends missing closers — it does not review logic.",
            color = JarvisTextMuted,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        HubTextField(
            value = codeInput,
            onValueChange = { codeInput = it },
            label = "Paste code here",
            singleLine = false,
            minLines = 5
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val (fixed, summary) = verifyAndFixCode(codeInput)
                if (fixed == null) {
                    result = "No balance issues found — needs a human review for logic."
                    fixedCode = null
                } else {
                    result = summary
                    fixedCode = fixed
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisTextPrimary)
        ) {
            Icon(Icons.Filled.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Verify & Fix")
        }
        result?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = JarvisGold, fontSize = 13.sp)
        }
        fixedCode?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = JarvisTextPrimary, fontSize = 12.sp)
        }
    }
}

/** Returns (fixed code, diff summary) or (null, …) when already balanced. */
private fun verifyAndFixCode(input: String): Pair<String?, String> {
    val pairs = listOf('{' to '}', '(' to ')', '[' to ']')
    var current = input
    val addedLines = mutableListOf<String>()
    repeat(3) { // up to 3 attempts
        val missing = pairs.mapNotNull { (open, close) ->
            val deficit = current.count { it == open } - current.count { it == close }
            if (deficit > 0) close to deficit else null
        }
        if (missing.isEmpty()) return@repeat
        val closers = missing.flatMap { (close, count) -> List(count) { close.toString() } }
        val added = closers.joinToString("")
        current = current + "\n" + added
        addedLines += added
    }
    val stillMissing = pairs.any { (open, close) ->
        current.count { it == open } != current.count { it == close }
    }
    if (addedLines.isEmpty()) return null to ""
    val originalLines = input.lines().size
    val fixedLines = current.lines().size
    val summary = buildString {
        append("Fixed bracket balance. ")
        append("Lines: $originalLines → $fixedLines ")
        append("(added ${fixedLines - originalLines}, removed 0). ")
        if (stillMissing) append("Still unbalanced after 3 attempts — needs a human review. ")
        append("Changed lines: ${addedLines.joinToString(", ") { "+ $it" }}")
    }
    return current to summary
}

// ---------------------------------------------------------------------------
// Release checklist (M56)
// ---------------------------------------------------------------------------

@Composable
private fun ReleaseChecklistSection(context: Context, onRunVoiceCheck: () -> Unit) {
    val prefs = remember {
        context.getSharedPreferences("jarvis_release_checklist", Context.MODE_PRIVATE)
    }
    var voiceOk by remember { mutableStateOf(prefs.getBoolean("voice_ok", false)) }
    var personalityOk by remember { mutableStateOf(prefs.getBoolean("personality_ok", false)) }
    var memoryOk by remember { mutableStateOf(prefs.getBoolean("memory_ok", false)) }

    fun setChecked(key: String, value: Boolean, update: (Boolean) -> Unit) {
        update(value)
        prefs.edit().putBoolean(key, value).apply()
    }

    HubCard(title = "Release checklist") {
        Text(
            text = "Three pillars — all three must pass before release, Sir.",
            color = JarvisTextMuted,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        ChecklistRow("Voice", voiceOk) { setChecked("voice_ok", it) { v -> voiceOk = v } }
        ChecklistRow("Personality", personalityOk) { setChecked("personality_ok", it) { v -> personalityOk = v } }
        ChecklistRow("Memory", memoryOk) { setChecked("memory_ok", it) { v -> memoryOk = v } }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRunVoiceCheck,
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisTextPrimary)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run voice check")
            }
            OutlinedButton(onClick = {
                // Re-read the persisted checklist (e.g. after an external change).
                voiceOk = prefs.getBoolean("voice_ok", false)
                personalityOk = prefs.getBoolean("personality_ok", false)
                memoryOk = prefs.getBoolean("memory_ok", false)
            }) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refresh")
            }
        }
        val done = listOf(voiceOk, personalityOk, memoryOk).count { it }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "$done of 3 pillars checked.", color = JarvisTextMuted, fontSize = 13.sp)
    }
}

@Composable
private fun ChecklistRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(text = label, color = JarvisTextPrimary)
    }
}
