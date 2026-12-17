package com.example.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.agent.AgentRoute
import com.example.avatar.AvatarAnimationMode
import com.example.avatar.AvatarSizeOption
import com.example.avatar.AvatarStyle
import com.example.avatar.JarvisAvatarState
import com.example.avatar.RobotHeadShape
import com.example.crypto.AiProviderOption
import com.example.crypto.TtsProviderOption
import com.example.data.MemoryEntity
import com.example.license.JarvisLicenseTier
import com.example.license.LicenseStateSnapshot
import com.example.settings.AppThemeMode
import com.example.settings.JarvisSettings
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBrightCyan
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisMuseBlue
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisOnAccent
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.voice.VoiceDiagnosticReport
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JarvisSettingsScreen(
    settings: JarvisSettings,
    licenseState: LicenseStateSnapshot,
    isOwnerAccount: Boolean,
    micPermissionGranted: Boolean,
    cameraPermissionGranted: Boolean = true,
    notificationPermissionGranted: Boolean = true,
    voiceDiagnostic: VoiceDiagnosticReport?,
    memories: List<MemoryEntity>,
    activeAiProvider: AiProviderOption,
    activeTtsProvider: TtsProviderOption,
    appLockEnabled: Boolean,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    darkModeEnabled: Boolean = true,
    orbSizePreset: String = "Standard",
    avatarState: JarvisAvatarState = JarvisAvatarState.IDLE,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onToggleDarkMode: (Boolean) -> Unit = {},
    onSelectOrbSize: (String) -> Unit = {},
    onSelectAvatarStyle: (AvatarStyle) -> Unit = {},
    onSelectRobotShape: (RobotHeadShape) -> Unit = {},
    onSelectAvatarAnimation: (AvatarAnimationMode) -> Unit = {},
    onSelectAvatarSize: (AvatarSizeOption) -> Unit = {},
    onToggleSleepMode: (Boolean) -> Unit = {},
    onSaveAddressName: (String) -> Unit,
    onHumorChange: (Float) -> Unit,
    onToggleClapToWake: (Boolean) -> Unit,
    onSaveWakeWord: (String) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onRequestMicPermission: () -> Unit,
    onToggleLiveVoiceChat: (Boolean) -> Unit,
    onToggleVoiceReply: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onRunVoiceCheck: () -> Unit,
    onApplyCrystalClearPreset: () -> Unit,
    onSaveByokAi: (AiProviderOption, String) -> Unit,
    onSaveByokTts: (TtsProviderOption, String) -> Unit,
    onSaveMemory: (title: String, content: String, highPriority: Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onClearAllMemories: () -> Unit,
    onSetAppPin: (String) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleOfflineIsolation: (Boolean) -> Unit,
    onActivateLicenseKey: (String) -> Unit,
    onClaimOwnerAdmin: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenLicenseGate: () -> Unit,
    onClearChat: () -> Unit,
    onResetDefaults: () -> Unit,
    onNavigateRoute: (AgentRoute) -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var wakeWordDraft by remember { mutableStateOf(settings.wakeWord) }
    var addressDraft by remember { mutableStateOf(settings.addressName) }
    var licenseKeyDraft by rememberSaveable { mutableStateOf("") }
    var aiKeyInput by rememberSaveable { mutableStateOf("") }
    var ttsKeyInput by rememberSaveable { mutableStateOf("") }
    var memTitle by rememberSaveable { mutableStateOf("") }
    var memContent by rememberSaveable { mutableStateOf("") }
    var memPriority by rememberSaveable { mutableStateOf(false) }
    var pinInput by rememberSaveable { mutableStateOf("") }

    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    val context = LocalContext.current
    LaunchedEffect(settings.wakeWord) { wakeWordDraft = settings.wakeWord }
    LaunchedEffect(settings.addressName) { addressDraft = settings.addressName }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisRobotHeader("Settings")
                Box(Modifier.size(84.dp).clip(CircleShape).background(JarvisSurface),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Person, "Your photo", modifier = Modifier.size(44.dp),
                        tint = JarvisTextMuted)
                }
                Text(settings.addressName.ifBlank { "Your account" }, fontWeight = FontWeight.Bold)
                Text("Your photo — the one you gave when creating your account",
                    style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                Surface(shape = RoundedCornerShape(20.dp), color = JarvisSurface,
                    modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (licenseState.tier == JarvisLicenseTier.NORMAL) "Normal plan" else "Premium plan",
                                fontWeight = FontWeight.Bold)
                            Text("Manage in License & API Keys", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { toggleSection("license") }) { Text("Upgrade") }
                    }
                }
            }
        }
        item {
            MuseSettingsGroup(header = "CONNECTIONS") {
                MuseNavRow(icon = Icons.Filled.Extension, iconTint = JarvisCyan,
                    title = "Connections & Plugins",
                    subtitle = "Apps, Wearable, Skills & Plugins",
                    onClick = { onNavigateRoute(AgentRoute.CONNECTIONS_PLUGINS) },
                    testTag = "settings_row_connections_plugins")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Security, iconTint = JarvisEmerald,
                    title = "Call & Notification Guard",
                    subtitle = "Call, SMS & notification protection",
                    onClick = { onNavigateRoute(AgentRoute.GUARD_PANEL) },
                    testTag = "settings_row_guard_panel")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Face, iconTint = JarvisMuseBlue,
                    title = "Floating Robot-Head",
                    subtitle = "Tap to start/stop floating head (overlay permission)",
                    onClick = {
                        if (!com.example.voice.JarvisFloatingHeadService.start(context)) {
                            context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:" + context.packageName)))
                        }
                    },
                    testTag = "settings_row_floating")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.GraphicEq, iconTint = JarvisGold,
                    title = "Live Voice",
                    subtitle = "Talk live with Jarvis (Gemini key)",
                    onClick = { onNavigateRoute(AgentRoute.LIVE_VOICE) },
                    testTag = "settings_row_live_voice")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Extension, iconTint = JarvisCyan,
                    title = "Connectors", subtitle = "Gmail, Spotify, Figma, Canva & more",
                    onClick = { onNavigateRoute(AgentRoute.CONNECTORS) },
                    testTag = "settings_row_connectors")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Lock, iconTint = JarvisEmerald,
                    title = "Secure Storage", subtitle = "Passwords on this phone only",
                    onClick = { onNavigateRoute(AgentRoute.SECURE_STORAGE) },
                    testTag = "settings_row_secure_storage")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Watch, iconTint = JarvisMuseBlue,
                    title = "Devices & Wearable", subtitle = "This phone, watch & Bluetooth",
                    onClick = { onNavigateRoute(AgentRoute.DEVICES) },
                    testTag = "settings_row_devices")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Person, iconTint = JarvisGold,
                    title = "Wallet", subtitle = "Payments & license plan",
                    onClick = { onNavigateRoute(AgentRoute.WALLET) },
                    testTag = "settings_row_wallet")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.GraphicEq, iconTint = JarvisCyan,
                    title = "Messaging Channels", subtitle = "WhatsApp, Telegram, Messenger",
                    onClick = { onNavigateRoute(AgentRoute.MESSAGING) },
                    testTag = "settings_row_messaging")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Extension, iconTint = JarvisEmerald,
                    title = "Browser", subtitle = "Web search & link permissions",
                    onClick = { onNavigateRoute(AgentRoute.BROWSER_SETTINGS) },
                    testTag = "settings_row_browser")
                MuseGroupDivider()
                MuseNavRow(icon = Icons.Filled.Storage, iconTint = JarvisMuseBlue,
                    title = "Today Headlines", subtitle = "Morning briefing & live news",
                    onClick = { onNavigateRoute(AgentRoute.HEADLINES) },
                    testTag = "settings_row_headlines")
            }
        }

        // Group 1: Account & License
        item {
            MuseSettingsGroup(header = "ACCOUNT & LICENSE") {
                MuseExpandableRow(
                    icon = Icons.Filled.Shield,
                    iconTint = if (licenseState.tier == JarvisLicenseTier.ADMIN) JarvisGold else JarvisMuseBlue,
                    title = "License & API Keys",
                    subtitle = "${licenseState.tier.displayName} • ${licenseState.keyHint.ifBlank { "Active" }}",
                    expanded = expandedSection == "license",
                    onClick = { toggleSection("license") },
                    testTag = "settings_row_license"
                ) {
                    if (licenseState.tier == JarvisLicenseTier.ADMIN) {
                        Button(
                            onClick = onOpenAdminDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_admin_dashboard_button")
                        ) {
                            Text("Open Owner Dashboard", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = licenseKeyDraft,
                            onValueChange = { raw ->
                                licenseKeyDraft = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(6)
                            },
                            label = { Text("6-Char Key (ADM / PRM / NRM)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_license_key_input")
                        )
                        Button(
                            onClick = {
                                onActivateLicenseKey(licenseKeyDraft)
                                licenseKeyDraft = ""
                            },
                            enabled = licenseKeyDraft.length == 6,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp).testTag("settings_activate_license_button")
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenLicenseGate,
                        border = BorderStroke(1.dp, JarvisBorder),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Add license key", color = JarvisCyan)
                    }
                }

                if (licenseState.tier == JarvisLicenseTier.ADMIN) {
                    MuseGroupDivider()
                    MuseNavRow(
                        icon = Icons.Filled.AdminPanelSettings,
                        iconTint = JarvisGold,
                        title = "Owner Dashboard",
                        subtitle = "Manage users, 6-char keys, skills & logs",
                        onClick = onOpenAdminDashboard,
                        testTag = "settings_row_admin_dashboard"
                    )
                }
            }
        }

        // Group 2: Intelligence, Voice & Memory
        item {
            MuseSettingsGroup(header = "JARVIS BRAIN") {
                MuseExpandableRow(
                    icon = Icons.Filled.Key,
                    iconTint = JarvisCyan,
                    title = "API Keys",
                    subtitle = "${activeAiProvider.displayName} • Encrypted Android Keystore",
                    expanded = expandedSection == "ai_keys",
                    onClick = { toggleSection("ai_keys") },
                    testTag = "settings_row_byok_ai"
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiProviderOption.entries.forEach { opt ->
                            FilterChip(
                                selected = activeAiProvider == opt,
                                onClick = { onSaveByokAi(opt, aiKeyInput) },
                                label = { Text(opt.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JarvisMuseBlue.copy(0.22f),
                                    selectedLabelColor = JarvisCyan
                                )
                            )
                        }
                    }
                    if (activeAiProvider != AiProviderOption.AUTO_FIREBASE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = aiKeyInput,
                                onValueChange = { aiKeyInput = it },
                                label = { Text("${activeAiProvider.displayName} API Key") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("settings_byok_ai_input")
                            )
                            Button(
                                onClick = { onSaveByokAi(activeAiProvider, aiKeyInput); aiKeyInput = "" },
                                colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                                modifier = Modifier.height(50.dp)
                            ) { Text("Save") }
                        }
                    }
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    iconTint = JarvisGold,
                    title = "Voice & Neural TTS",
                    subtitle = "${activeTtsProvider.displayName} • Rate ${String.format(Locale.US, "%.1fx", settings.speechRate)}",
                    expanded = expandedSection == "voice",
                    onClick = { toggleSection("voice") },
                    testTag = "settings_row_voice"
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TtsProviderOption.entries.forEach { ttsOpt ->
                            FilterChip(
                                selected = activeTtsProvider == ttsOpt,
                                onClick = { onSaveByokTts(ttsOpt, ttsKeyInput) },
                                label = { Text(ttsOpt.displayName) }
                            )
                        }
                    }
                    if (activeTtsProvider != TtsProviderOption.ANDROID_NATIVE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = ttsKeyInput,
                                onValueChange = { ttsKeyInput = it },
                                label = { Text("${activeTtsProvider.displayName} Key") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("settings_byok_tts_input")
                            )
                            Button(
                                onClick = { onSaveByokTts(activeTtsProvider, ttsKeyInput); ttsKeyInput = "" },
                                colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                                modifier = Modifier.height(50.dp)
                            ) { Text("Save") }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow("Continuous Live Voice", "Auto re-listen after speaking", settings.liveVoiceChatEnabled, "settings_live_voice_switch", onToggleLiveVoiceChat)
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSwitchRow("Voice Reply (TTS)", "Read assistant replies aloud", settings.voiceReplyEnabled, "settings_voice_reply_switch", onToggleVoiceReply)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(String.format(Locale.US, "Speech Rate: %.2fx", settings.speechRate), style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    Slider(value = settings.speechRate, onValueChange = onSpeechRateChange, valueRange = 0.6f..1.6f)
                    Text(String.format(Locale.US, "Speech Pitch: %.2fx", settings.speechPitch), style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    Slider(value = settings.speechPitch, onValueChange = onSpeechPitchChange, valueRange = 0.7f..1.4f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onRunVoiceCheck, colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent), shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Voice")
                        }
                        OutlinedButton(onClick = onApplyCrystalClearPreset, border = BorderStroke(1.dp, JarvisBorder), shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Crystal Clear", color = JarvisGold)
                        }
                    }
                    voiceDiagnostic?.let { diag ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(diag.summaryText, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                    }
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.Filled.Mic,
                    iconTint = if (settings.wakeWordEnabled) JarvisEmerald else JarvisTextMuted,
                    title = "Wake Word, Gestures & Edge Light",
                    subtitle = if (settings.wakeWordEnabled) "\"${settings.wakeWord}\" • Auto বাংলা/हिंदी/EN" else "Paused • Tap to configure",
                    expanded = expandedSection == "wake",
                    onClick = { toggleSection("wake") },
                    testTag = "settings_row_wake"
                ) {
                    if (!micPermissionGranted) {
                        OutlinedButton(
                            onClick = onRequestMicPermission,
                            border = BorderStroke(1.dp, JarvisGold),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Grant Microphone Permission", color = JarvisGold, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    SettingsSwitchRow(
                        label = "Always-on Wake Word",
                        description = "Listening for: ${settings.wakeWord}",
                        checked = settings.wakeWordEnabled,
                        testTag = "settings_wake_switch",
                        onCheckedChange = { if (it && !micPermissionGranted) onRequestMicPermission() else onToggleWakeWord(it) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSwitchRow(
                        label = "Clap-to-Wake Detection",
                        description = "Wake hands-free on double-clap spike",
                        checked = settings.clapToWakeEnabled,
                        testTag = "settings_clap_wake_switch",
                        onCheckedChange = onToggleClapToWake
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = wakeWordDraft,
                            onValueChange = { wakeWordDraft = it },
                            singleLine = true,
                            label = { Text("Wake Aliases (Jarvis, Friday)") },
                            modifier = Modifier.weight(1f).testTag("settings_wake_word_input")
                        )
                        Button(
                            onClick = { onSaveWakeWord(wakeWordDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                            modifier = Modifier.height(50.dp).testTag("settings_save_wake_word_button")
                        ) { Text("Save") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val pm = context.packageManager
                            val target = listOf(
                                Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
                                Intent(Settings.ACTION_INPUT_METHOD_SETTINGS),
                                Intent(Settings.ACTION_SETTINGS)
                            ).firstOrNull { it.resolveActivity(pm) != null } ?: Intent(Settings.ACTION_SETTINGS)
                            runCatching { context.startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        },
                        border = BorderStroke(1.dp, JarvisBorder),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Set Jarvis as Default Phone Assistant", color = JarvisCyan)
                    }
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.Filled.Person,
                    iconTint = JarvisBrightCyan,
                    title = "Soul",
                    subtitle = "Calls you \"${settings.addressName}\" • Humor ${(settings.butlerHumorLevel * 100).toInt()}%",
                    expanded = expandedSection == "persona",
                    onClick = { toggleSection("persona") },
                    testTag = "settings_row_persona"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sir", "Boss", "By my name").forEach { name ->
                            FilterChip(
                                selected = addressDraft.equals(name, true),
                                onClick = {
                                    addressDraft = name
                                    onSaveAddressName(name)
                                },
                                label = { Text(name) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = addressDraft,
                            onValueChange = { addressDraft = it },
                            label = { Text("Custom Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_address_input")
                        )
                        Button(
                            onClick = { onSaveAddressName(addressDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                            modifier = Modifier.height(50.dp)
                        ) { Text("Save") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Butler Tone (Calm ↔ Witty): ${(settings.butlerHumorLevel * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    Slider(
                        value = settings.butlerHumorLevel,
                        onValueChange = onHumorChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = JarvisGold, activeTrackColor = JarvisGold)
                    )
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.Filled.Memory,
                    iconTint = JarvisEmerald,
                    title = "Memory Manager",
                    subtitle = "${memories.size} pinned facts & preferences",
                    expanded = expandedSection == "memory",
                    onClick = { toggleSection("memory") },
                    testTag = "settings_row_memory"
                ) {
                    OutlinedTextField(
                        value = memTitle,
                        onValueChange = { memTitle = it },
                        label = { Text("Memory Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = memContent,
                        onValueChange = { memContent = it },
                        label = { Text("Detail") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("High-Priority Fact", style = MaterialTheme.typography.bodySmall, color = JarvisTextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = memPriority, onCheckedChange = { memPriority = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (memTitle.isNotBlank() && memContent.isNotBlank()) {
                                    onSaveMemory(memTitle, memContent, memPriority)
                                    memTitle = ""; memContent = ""; memPriority = false
                                }
                            },
                            enabled = memTitle.isNotBlank() && memContent.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisEmerald, contentColor = JarvisNavy),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_save_memory_button")
                        ) { Text("Pin Memory", fontWeight = FontWeight.Bold) }
                        if (memories.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearAllMemories,
                                border = BorderStroke(1.dp, JarvisAlertRed),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Clear", color = JarvisAlertRed) }
                        }
                    }
                    memories.take(6).forEach { m ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(color = JarvisSurfaceElevated, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (m.isHighPriority) "★ ${m.title}" else m.title, style = MaterialTheme.typography.labelMedium, color = JarvisGold)
                                    Text(m.content, style = MaterialTheme.typography.bodySmall, color = JarvisTextPrimary)
                                }
                                IconButton(onClick = { onDeleteMemory(m.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = JarvisAlertRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Group 3: Guard, Wearable & Offline
        item {
            MuseSettingsGroup(header = "PHONE & PERMISSIONS") {
                MuseNavRow(
                    icon = Icons.Filled.Face,
                    iconTint = JarvisEmerald,
                    title = "Face Activation & Family Guard",
                    subtitle = if (settings.alarmGuardArmed) "Alarm Guard Armed • Manage members" else "Enroll family faces & alarm rules",
                    onClick = { onNavigateRoute(AgentRoute.FAMILY_GUARD) },
                    testTag = "settings_row_family_guard"
                )
                MuseGroupDivider()
                MuseNavRow(
                    icon = Icons.Filled.Security,
                    iconTint = JarvisCyan,
                    title = "Security & Call Guard",
                    subtitle = "Notification guard, call screening & scam shield",
                    onClick = { onNavigateRoute(AgentRoute.SECURITY) },
                    testTag = "settings_row_security_guard"
                )
                MuseGroupDivider()
                MuseSwitchRow(
                    icon = Icons.Filled.CloudOff,
                    iconTint = if (settings.offlineIsolationMode) JarvisGold else JarvisTextMuted,
                    title = "Offline Isolation Mode",
                    subtitle = "Hold network/AI requests in Room queue until online",
                    checked = settings.offlineIsolationMode,
                    testTag = "settings_offline_isolation_switch",
                    onCheckedChange = onToggleOfflineIsolation
                )
            }
        }

        // Group 4: Privacy, App Lock, Appearance & Permissions
        item {
            MuseSettingsGroup(header = "APPEARANCE") {
                MuseExpandableRow(
                    icon = Icons.Filled.PrivacyTip,
                    iconTint = JarvisEmerald,
                    title = "Privacy & Network Monitor",
                    subtitle = "Auto-Language (বাংলা/हिंदी/EN) • Zero ads",
                    expanded = expandedSection == "privacy",
                    onClick = { toggleSection("privacy") },
                    testTag = "settings_row_privacy"
                ) {
                    Text(
                        text = "• API keys & license secrets stay encrypted in Android Keystore.\n• On-device NLP handles offline phone controls without sending data to the network.\n• Speech recognition auto-detects Bangla, Hindi & English seamlessly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextMuted
                    )
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.Filled.Lock,
                    iconTint = if (appLockEnabled) JarvisGold else JarvisTextMuted,
                    title = "App Lock",
                    subtitle = if (appLockEnabled) "PIN lock enabled on launch" else "Off • Tap to set 4–6 digit PIN",
                    expanded = expandedSection == "applock",
                    onClick = { toggleSection("applock") },
                    testTag = "settings_row_applock"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("New PIN (4–6 digits)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_pin_input")
                        )
                        Button(
                            onClick = { onSetAppPin(pinInput); pinInput = "" },
                            enabled = pinInput.length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                            modifier = Modifier.height(50.dp).testTag("settings_save_pin_button")
                        ) { Text("Set PIN") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow("Require App Lock PIN on Launch", "Protect chat & Family Guard directory", appLockEnabled, "settings_app_lock_switch", onToggleAppLock)
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.Filled.Palette,
                    iconTint = JarvisMuseBlue,
                    title = "App Appearance",
                    subtitle = "${themeMode.displayName} • ${settings.avatarStyle.label} • ${settings.robotHeadShape.label} • ${settings.avatarSize.label}",
                    expanded = expandedSection == "appearance",
                    onClick = { toggleSection("appearance") },
                    testTag = "settings_row_appearance"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(64.dp)
                        ) {
                            JarvisUnifiedAvatar(
                                state = avatarState,
                                baseSize = 48.dp,
                                avatarStyle = settings.avatarStyle,
                                robotShape = settings.robotHeadShape,
                                animationMode = settings.avatarAnimationMode,
                                sizeOption = settings.avatarSize
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Avatar Preview (${avatarState.displayLabel})",
                                style = MaterialTheme.typography.labelLarge,
                                color = JarvisTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${settings.avatarStyle.label} • ${settings.robotHeadShape.label} • Motion: ${settings.avatarAnimationMode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisTextMuted
                            )
                        }
                    }

                    Text("Theme", style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(AppThemeMode.LIGHT, AppThemeMode.DARK, AppThemeMode.SYSTEM).forEach { modeOpt ->
                            FilterChip(
                                selected = themeMode == modeOpt,
                                onClick = {
                                    onSelectThemeMode(modeOpt)
                                    if (modeOpt != AppThemeMode.SYSTEM) {
                                        onToggleDarkMode(modeOpt == AppThemeMode.DARK)
                                    }
                                },
                                label = { Text(modeOpt.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JarvisMuseBlue,
                                    selectedLabelColor = JarvisOnAccent
                                ),
                                modifier = Modifier.testTag("settings_theme_${modeOpt.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow(
                        label = "Avatar Sleep Mode",
                        description = "Show peaceful Sleeping state when idle",
                        checked = settings.sleepModeEnabled,
                        testTag = "settings_sleep_mode_switch",
                        onCheckedChange = onToggleSleepMode
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Avatar Style", style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvatarStyle.entries.forEach { styleOpt ->
                            FilterChip(
                                selected = settings.avatarStyle == styleOpt,
                                onClick = { onSelectAvatarStyle(styleOpt) },
                                label = { Text(styleOpt.label) },
                                modifier = Modifier.testTag("settings_avatar_style_${styleOpt.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Robot Shape", style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RobotHeadShape.entries.forEach { shapeOpt ->
                            FilterChip(
                                selected = settings.robotHeadShape == shapeOpt,
                                onClick = { onSelectRobotShape(shapeOpt) },
                                label = { Text(shapeOpt.label) },
                                modifier = Modifier.testTag("settings_robot_shape_${shapeOpt.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Animation", style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarAnimationMode.entries.forEach { animOpt ->
                            FilterChip(
                                selected = settings.avatarAnimationMode == animOpt,
                                onClick = { onSelectAvatarAnimation(animOpt) },
                                label = { Text(animOpt.label) },
                                modifier = Modifier.testTag("settings_avatar_anim_${animOpt.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Avatar Size", style = MaterialTheme.typography.labelMedium, color = JarvisTextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarSizeOption.entries.forEach { sizeOpt ->
                            FilterChip(
                                selected = settings.avatarSize == sizeOpt,
                                onClick = {
                                    onSelectAvatarSize(sizeOpt)
                                    val mappedPreset = when (sizeOpt) {
                                        AvatarSizeOption.SMALL -> "Compact"
                                        AvatarSizeOption.MEDIUM -> "Standard"
                                        AvatarSizeOption.LARGE -> "Large"
                                    }
                                    onSelectOrbSize(mappedPreset)
                                },
                                label = { Text(sizeOpt.label) },
                                modifier = Modifier.testTag("settings_avatar_size_${sizeOpt.name.lowercase()}")
                            )
                        }
                    }
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.Filled.VerifiedUser,
                    iconTint = JarvisCyan,
                    title = "Permission settings",
                    subtitle = "Mic ${if (micPermissionGranted) "ON" else "OFF"} • Cam ${if (cameraPermissionGranted) "ON" else "OFF"} • Alerts ${if (notificationPermissionGranted) "ON" else "OFF"}",
                    expanded = expandedSection == "permissions",
                    onClick = { toggleSection("permissions") },
                    testTag = "settings_row_permissions"
                ) {
                    if (!micPermissionGranted) {
                        Button(
                            onClick = onRequestMicPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisMuseBlue, contentColor = JarvisOnAccent),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Grant Microphone Permission")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        border = BorderStroke(1.dp, JarvisBorder),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open Android App Permissions", color = JarvisCyan)
                    }
                }
            }
        }

        // Group 5: Data Controls, Help & Sign Out
        item {
            MuseSettingsGroup(header = "DATA & HELP") {
                MuseExpandableRow(
                    icon = Icons.Filled.Storage,
                    iconTint = JarvisTextPrimary,
                    title = "Data Controls",
                    subtitle = "Backup key recovery, clear chat or reset defaults",
                    expanded = expandedSection == "data",
                    onClick = { toggleSection("data") },
                    testTag = "settings_row_data"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onClearChat, border = BorderStroke(1.dp, JarvisBorder), shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = JarvisTextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Chat", color = JarvisTextPrimary)
                        }
                        OutlinedButton(onClick = onResetDefaults, border = BorderStroke(1.dp, JarvisAlertRed.copy(alpha = 0.7f)), shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = JarvisAlertRed)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset", color = JarvisAlertRed)
                        }
                    }
                }

                MuseGroupDivider()

                MuseExpandableRow(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    iconTint = JarvisTextMuted,
                    title = "Help, Legal & White-Hat Policy",
                    subtitle = "Support & authorized diagnostics info",
                    expanded = expandedSection == "help",
                    onClick = { toggleSection("help") },
                    testTag = "settings_row_help"
                ) {
                    Text(
                        text = "Jarvis operates strictly within white-hat local security boundaries and authorized Google Play policies. Use your 6-character license key to recover preferences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextMuted
                    )
                }

                MuseGroupDivider()

                MuseNavRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    iconTint = JarvisAlertRed,
                    title = "Sign Out",
                    subtitle = "Log out of your Google account on this device",
                    titleColor = JarvisAlertRed,
                    onClick = onSignOut,
                    testTag = "settings_row_sign_out"
                )
            }
        }
    }
}

@Composable
private fun MuseSettingsGroup(
    header: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextMuted,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Surface(
            color = JarvisSurface,
            border = BorderStroke(1.dp, JarvisBorder),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun MuseGroupDivider() {
    HorizontalDivider(
        thickness = 0.8.dp,
        color = JarvisBorder.copy(alpha = 0.7f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun MuseNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    titleColor: Color = JarvisTextPrimary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag)
    ) {
        Surface(
            color = JarvisSurfaceElevated,
            shape = CircleShape,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = titleColor)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = null, tint = JarvisTextMuted)
    }
}

@Composable
private fun MuseSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Surface(
            color = JarvisSurfaceElevated,
            shape = CircleShape,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = JarvisTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = JarvisOnAccent,
                checkedTrackColor = JarvisMuseBlue,
                uncheckedThumbColor = JarvisTextMuted,
                uncheckedTrackColor = JarvisSurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun MuseExpandableRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String,
    expandedContent: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag(testTag)
        ) {
            Surface(
                color = JarvisSurfaceElevated,
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = JarvisTextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = JarvisTextMuted
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                content = expandedContent
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = JarvisTextPrimary)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = JarvisOnAccent,
                checkedTrackColor = JarvisMuseBlue,
                uncheckedThumbColor = JarvisTextMuted,
                uncheckedTrackColor = JarvisSurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
