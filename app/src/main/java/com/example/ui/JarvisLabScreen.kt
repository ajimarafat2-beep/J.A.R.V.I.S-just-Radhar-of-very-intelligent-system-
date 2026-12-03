package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agent.AgentRoute
import com.example.agent.JarvisAgentUiState
import com.example.agent.MessageSender
import com.example.settings.JarvisSettingsRepository
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisPurple
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

/**
 * Jarvis Lab — one home for the complete release's new hubs (M1–M72).
 *
 * Sections: Memory (M6–M10), Vision (M11–M14, M47), System (M26–M30,
 * M52–M56), Device (M41–M46, M60, M61, M66–M71), Briefings (M32–M36,
 * M39, M40, M68), Voice (M1, M2, M49–M51, M57), Desktop+ (M59),
 * Persona & Orb (M22, M23, M72), Brain (M54 FreeLLM fallback).
 */
@Composable
fun JarvisLabScreen(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    onSendMessage: (String) -> Unit,
    onSendMessageWithImage: (String, Bitmap) -> Unit,
    onGenerateImage: (String) -> Unit,
    onRunVoiceCheck: () -> Unit,
    onNavigateRoute: (AgentRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(LabSection.MEMORY) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Jarvis Lab",
                style = MaterialTheme.typography.headlineSmall,
                color = JarvisGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Everything new in this update, in one place.",
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabSection.entries.forEach { s ->
                    val selected = s == section
                    Surface(
                        color = if (selected) JarvisCyan else JarvisSurface,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.clickable { section = s }
                    ) {
                        Text(
                            text = s.label,
                            color = if (selected) JarvisNavy else JarvisTextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
        when (section) {
            LabSection.MEMORY -> JarvisMemoryPanelScreen(
                uiState = uiState,
                onSendMessage = onSendMessage,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.VISION -> JarvisVisionHubScreen(
                uiState = uiState,
                onSendMessage = onSendMessage,
                onSendMessageWithImage = onSendMessageWithImage,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.SYSTEM -> JarvisSystemHubScreen(
                uiState = uiState,
                settingsRepo = settingsRepo,
                onSendMessage = onSendMessage,
                onRunVoiceCheck = onRunVoiceCheck,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.DEVICE -> JarvisDeviceHubScreen(
                uiState = uiState,
                settingsRepo = settingsRepo,
                onSendMessage = onSendMessage,
                onSendMessageWithImage = onSendMessageWithImage,
                onGenerateImage = onGenerateImage,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.BRIEFINGS -> JarvisBriefingHubScreen(
                uiState = uiState,
                settingsRepo = settingsRepo,
                onSendMessage = onSendMessage,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.VOICE -> JarvisVoiceLabScreen(
                uiState = uiState,
                settingsRepo = settingsRepo,
                onSendMessage = onSendMessage,
                onRunVoiceCheck = onRunVoiceCheck,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.TERMINAL -> JarvisTerminalChatSection(
                uiState = uiState,
                onSendMessage = onSendMessage,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.DESKTOP -> JarvisDesktopPlusScreen(
                uiState = uiState,
                settingsRepo = settingsRepo,
                onNavigateRoute = onNavigateRoute,
                onSendMessage = onSendMessage,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.PERSONA -> JarvisPersonaOrbSection(
                uiState = uiState,
                settingsRepo = settingsRepo,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LabSection.BRAIN -> JarvisBrainSection(
                uiState = uiState,
                settingsRepo = settingsRepo,
                onSendMessage = onSendMessage,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

private enum class LabSection(val label: String) {
    MEMORY("Memory"),
    VISION("Vision"),
    SYSTEM("System"),
    DEVICE("Device"),
    BRIEFINGS("Briefings"),
    VOICE("Voice"),
    TERMINAL("Terminal"),
    DESKTOP("Desktop+"),
    PERSONA("Persona & Orb"),
    BRAIN("Brain")
}

/** Persona switcher (M72) + orb customisation (M23) + sleep mode (M22). */
@Composable
private fun JarvisPersonaOrbSection(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sleepPrefs = remember(context) {
        context.getSharedPreferences("jarvis_sleep_mode", Context.MODE_PRIVATE)
    }
    var sleepMode by remember { mutableStateOf(sleepPrefs.getBoolean("enabled", false)) }
    var showBootPreview by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LabCard(title = "Persona (M72)") {
            Text("How Jarvis talks to you.", color = JarvisTextMuted)
            listOf(
                "butler" to "Butler — Tony Stark's Jarvis: calm, witty, \"Sir\"",
                "pro" to "Pro — short, direct, business answers",
                "techpro" to "Tech Pro — detailed, technical answers"
            ).forEach { (mode, label) ->
                val selected = uiState.settings.personaMode == mode
                Surface(
                    color = if (selected) JarvisGold else JarvisSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { settingsRepo.setPersonaMode(mode) }
                ) {
                    Text(
                        text = label,
                        color = if (selected) JarvisNavy else JarvisTextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        LabCard(title = "Orb (M23)") {
            Text("Accent colour", color = JarvisTextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("cyan" to JarvisCyan, "gold" to JarvisGold, "purple" to JarvisPurple, "green" to JarvisEmerald).forEach { (accent, color) ->
                    val selected = uiState.settings.orbAccent == accent
                    Surface(
                        color = color,
                        shape = RoundedCornerShape(20.dp),
                        border = if (selected) BorderStroke(2.dp, JarvisTextPrimary) else null,
                        modifier = Modifier.clickable { settingsRepo.setOrbAccent(accent) }
                    ) {
                        Text(
                            text = accent,
                            color = JarvisNavy,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Text("Particle density", color = JarvisTextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("low", "medium", "high").forEach { level ->
                    val selected = uiState.settings.orbParticles == level
                    Surface(
                        color = if (selected) JarvisCyan else JarvisSurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { settingsRepo.setOrbParticles(level) }
                    ) {
                        Text(
                            text = level,
                            color = if (selected) JarvisNavy else JarvisTextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Text(
                text = "The accent tints the status strip, chips and highlights. The orb itself stays cyan idle / gold working — a full orb recolour is the next update.",
                color = JarvisTextMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        LabCard(title = "Sleep mode (M22)") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("\"Go to sleep\" — Jarvis rests until you say the wake word.", color = JarvisTextPrimary)
                    Text("Say \"Go to sleep\" in chat, or use this switch.", color = JarvisTextMuted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = sleepMode,
                    onCheckedChange = {
                        sleepMode = it
                        sleepPrefs.edit().putBoolean("enabled", it).apply()
                    }
                )
            }
        }
        LabCard(title = "Boot sequence (M21)") {
            Text("Every launch: \"INITIATING SYSTEM\" → arc reactor → \"J.A.R.V.I.S. ONLINE\".", color = JarvisTextPrimary)
            Button(
                onClick = { showBootPreview = true },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisNavy)
            ) {
                Text("Preview boot sequence")
            }
        }
        if (showBootPreview) {
            JarvisBootSequenceOverlay(onDone = { showBootPreview = false })
        }
    }
}

/** FreeLLMAPI fallback brain (M54) + key storage. */
@Composable
private fun JarvisBrainSection(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LabCard(title = "Brains — fallback order") {
            Text("1. Gemini API (your key)", color = JarvisTextPrimary)
            Text("2. Claude (your key)", color = JarvisTextPrimary)
            Text("3. ChatGPT (your key)", color = JarvisTextPrimary)
            Text("4. FreeLLMAPI — 87 free providers, one key, auto-failover", color = JarvisCyan)
            Text(
                text = "FreeLLM runs only when Gemini, Claude and ChatGPT all fail or have no key. No key is ever sent anywhere except the provider you choose.",
                color = JarvisTextMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        LabCard(title = "FreeLLMAPI (M54)") {
            var key by remember { mutableStateOf(uiState.settings.freeLlmApiKey) }
            var baseUrl by remember { mutableStateOf(uiState.settings.freeLlmBaseUrl) }
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("FreeLLM API key", color = JarvisTextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder,
                    cursorColor = JarvisCyan
                ),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL", color = JarvisTextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder,
                    cursorColor = JarvisCyan
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        settingsRepo.setFreeLlmApiKey(key)
                        settingsRepo.setFreeLlmBaseUrl(baseUrl)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy)
                ) {
                    Text("Save")
                }
                Button(
                    onClick = { onSendMessage("Say hello through the fallback brain, Sir.") },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisNavy)
                ) {
                    Text("Test fallback")
                }
            }
            Text(
                text = if (uiState.settings.freeLlmApiKey.isBlank()) "No FreeLLM key saved yet." else "FreeLLM key saved — fallback ready.",
                color = JarvisTextMuted
            )
        }
    }
}

/** Terminal-style chat (M16): `$` user / `>` Jarvis, monospace. */
@Composable
private fun JarvisTerminalChatSection(
    uiState: JarvisAgentUiState,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    Column(modifier = modifier.fillMaxSize().padding(bottom = 24.dp)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(Color.Black, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$ jarvis --terminal",
                color = JarvisEmerald,
                fontFamily = FontFamily.Monospace
            )
            uiState.messages.takeLast(30).forEach { message ->
                val prefix = if (message.sender == MessageSender.USER) "$ " else "> "
                Text(
                    text = prefix + message.text,
                    color = if (message.sender == MessageSender.USER) JarvisCyan else JarvisTextPrimary,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (uiState.isProcessing) {
                Text(text = "> …", color = JarvisGold, fontFamily = FontFamily.Monospace)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("$ type a command…", color = JarvisTextMuted, fontFamily = FontFamily.Monospace) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder,
                    cursorColor = JarvisCyan
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        onSendMessage(input.trim())
                        input = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy)
            ) {
                Text("$", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LabCard(title: String, content: @Composable () -> Unit) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = JarvisCyan, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

/** Boot sequence overlay (M21): "INITIATING SYSTEM" → arc reactor → online. */
@Composable
fun JarvisBootSequenceOverlay(
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900)
        phase = 1
        kotlinx.coroutines.delay(1100)
        phase = 2
        kotlinx.coroutines.delay(700)
        onDone()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            JarvisHologramOrb(size = 160.dp, activeGold = phase >= 1, animate = true)
            Text(
                text = when (phase) {
                    0 -> "INITIATING SYSTEM"
                    1 -> "J.A.R.V.I.S."
                    else -> "J.A.R.V.I.S. ONLINE"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = if (phase >= 1) JarvisGold else JarvisCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when (phase) {
                    0 -> "Loading core systems…"
                    1 -> "Arc reactor at full power."
                    else -> "At your service, Sir."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextMuted
            )
        }
    }
}
