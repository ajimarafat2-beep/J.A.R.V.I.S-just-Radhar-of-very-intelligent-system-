package com.example.ui

import android.content.Context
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agent.JarvisAntiTheft
import com.example.agent.JarvisPluginManager
import com.example.agent.JarvisScamPatterns
import com.example.agent.JarvisToolRegistry
import com.example.license.LicenseManager
import com.example.license.LicenseTier
import com.example.license.LicenseUser
import com.example.queue.OfflineTaskEntity
import com.example.queue.TaskStatus
import com.example.settings.JarvisSettings
import org.json.JSONArray
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

/**
 * Admin Dashboard (2026-11-30 spec + 5 reference images, combined).
 * Unlocked ONLY by the admin key. Jarvis dark theme (#00E5FF on #04101F).
 *
 * Sections: Dashboard, User & Licenses, Task Management, Security,
 * Skills & Core, Activity Logs, Settings. On a phone the sidebar becomes
 * a horizontal section selector; the content is the same.
 *
 * Honest data only: stats and users come from LicenseManager; the admin
 * key itself is NEVER shown (only Arafat holds it); user keys are shown
 * when tapped (spec section 11).
 */
@Composable
fun JarvisAdminDashboardScreen(
    licenseManager: LicenseManager,
    settings: JarvisSettings,
    tasks: List<OfflineTaskEntity>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf(AdminSection.DASHBOARD) }
    var users by remember { mutableStateOf(licenseManager.listUsers()) }
    var selectedUserId by remember { mutableStateOf<String?>(null) }
    var lastIssuedKey by remember { mutableStateOf<Pair<String, String>?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun refreshUsers() {
        users = licenseManager.listUsers()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ADMIN CONTROL PANEL",
                    style = MaterialTheme.typography.titleLarge,
                    color = JarvisGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Welcome to Command, Admin",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextMuted
                )
            }
            OutlinedButton(onClick = onClose) {
                Text("Close", color = JarvisCyan)
            }
        }
        Surface(
            color = JarvisEmerald.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, JarvisEmerald),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "● ADMIN LICENSE ACTIVE",
                color = JarvisEmerald,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        notice?.let {
            Text(text = it, color = JarvisGold, style = MaterialTheme.typography.bodyMedium)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminSection.entries.forEach { s ->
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

        when (section) {
            AdminSection.DASHBOARD -> {
                val premium = users.count { it.tier == LicenseTier.PREMIUM }
                AdminStatRow(
                    stats = listOf(
                        "Active Users" to "${users.size + 1}",
                        "Premium" to "$premium",
                        "Keys Issued" to "${users.size}",
                        "Admins" to "1"
                    )
                )
                AdminCard(title = "Your profile") {
                    AdminUserRow(
                        user = licenseManager.adminRecord(),
                        keyText = "Admin key is never shown, Sir — only you hold it.",
                        onTier = {},
                        onReissue = null,
                        onDelete = null
                    )
                }
                AdminCard(title = "System health") {
                    Text("License gate: on", color = JarvisTextPrimary)
                    Text("Wake word: ${settings.wakeWord} (${if (settings.wakeWordEnabled) "on" else "off"})", color = JarvisTextPrimary)
                    Text("Address: ${settings.addressName}", color = JarvisTextPrimary)
                    Text("Morning briefing: ${if (settings.morningBriefingEnabled) "on" else "off"}", color = JarvisTextPrimary)
                    Text("Barge-in: ${if (settings.bargeInEnabled) "on" else "off"}", color = JarvisTextPrimary)
                    Text("Tasks running: ${tasks.count { it.status == TaskStatus.RUNNING }}", color = JarvisTextPrimary)
                }
            }
            AdminSection.USERS -> {
                AdminCard(title = "Users Directory") {
                    AdminUserRow(
                        user = licenseManager.adminRecord(),
                        keyText = "Admin key is never shown, Sir — only you hold it.",
                        selected = selectedUserId == LicenseManager.ADMIN_USER_ID,
                        onSelect = { selectedUserId = LicenseManager.ADMIN_USER_ID },
                        onTier = {},
                        onReissue = null,
                        onDelete = null
                    )
                    users.forEach { user ->
                        val selected = selectedUserId == user.id
                        AdminUserRow(
                            user = user,
                            keyText = licenseManager.getUserKey(user.id)
                                ?.let { "License key: $it" } ?: "Key not stored on this device.",
                            selected = selected,
                            onSelect = { selectedUserId = user.id },
                            onTier = { tier ->
                                licenseManager.setUserTier(user.id, tier)
                                JarvisActivityLog.log(context, "Set ${user.name} tier to $tier")
                                refreshUsers()
                            },
                            onReissue = {
                                val newKey = licenseManager.reissueKey(user.id)
                                notice = if (newKey != null) {
                                    JarvisActivityLog.log(context, "Reissued key for ${user.name}")
                                    "New key for ${user.name}: $newKey — share it once, Sir."
                                } else "Could not reissue the key."
                                refreshUsers()
                            },
                            onDelete = {
                                licenseManager.deleteUser(user.id)
                                JarvisActivityLog.log(context, "Deleted user ${user.name}")
                                selectedUserId = null
                                refreshUsers()
                            }
                        )
                    }
                    if (users.isEmpty()) {
                        Text("No users yet — issue the first key below.", color = JarvisTextMuted)
                    }
                }
                AdminCard(title = "License Key Issuance & Recovery") {
                    var name by remember { mutableStateOf("") }
                    var country by remember { mutableStateOf("") }
                    var email by remember { mutableStateOf("") }
                    var links by remember { mutableStateOf("") }
                    var tier by remember { mutableStateOf(LicenseTier.NORMAL) }
                    AdminField("Name", name) { name = it }
                    AdminField("Country", country) { country = it }
                    AdminField("Email", email) { email = it }
                    AdminField("Link(s)", links) { links = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LicenseTier.entries.filter { it != LicenseTier.ADMIN }.forEach { t ->
                            val selected = tier == t
                            Surface(
                                color = if (selected) JarvisGold else JarvisSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable { tier = t }
                            ) {
                                Text(
                                    text = if (t == LicenseTier.NORMAL) "Normal (Free)" else "Premium (Paid)",
                                    color = if (selected) JarvisNavy else JarvisTextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (name.isBlank() || country.isBlank()) {
                                notice = "Name and country are required, Sir."
                                return@Button
                            }
                            val (user, key) = licenseManager.issueKey(name, country, email, links, tier)
                            lastIssuedKey = user.name to key
                            JarvisActivityLog.log(context, "Issued ${tier.name} key for ${user.name}")
                            name = ""; country = ""; email = ""; links = ""
                            refreshUsers()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy)
                    ) {
                        Text("GENERATE KEY", fontWeight = FontWeight.Bold)
                    }
                    lastIssuedKey?.let { (userName, key) ->
                        Text(
                            text = "Key for $userName: $key — write it down; it is shown once here.",
                            color = JarvisGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Recovery: a user who forgets a key tells you by email or the Telegram bot — you reissue it here and the bot sends it to them.",
                        color = JarvisTextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            AdminSection.TASKS -> {
                AdminCard(title = "Task Management") {
                    if (tasks.isEmpty()) {
                        Text("No tasks yet.", color = JarvisTextMuted)
                    }
                    tasks.take(20).forEach { task ->
                        Text(
                            text = "• ${task.prompt.take(80)} — ${task.status} (${task.completedSteps}/${task.totalSteps})",
                            color = JarvisTextPrimary
                        )
                    }
                }
            }
            AdminSection.SECURITY -> {
                AdminCard(title = "Security") {
                    Text("Device lock: ${if (JarvisAntiTheft.deviceSecure(context)) "on" else "off"}", color = JarvisTextPrimary)
                    Text("SIM: ${JarvisAntiTheft.simStateText(context)}", color = JarvisTextPrimary)
                    Text("Find Hub installed: ${if (JarvisAntiTheft.findHubInstalled(context)) "yes" else "no"}", color = JarvisTextPrimary)
                    Text("Write actions: ${if (settings.writeActionsEnabled) "allowed" else "off (safe)"}", color = JarvisTextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Scam patterns watched: ${JarvisScamPatterns.patterns.size}", color = JarvisCyan)
                    JarvisScamPatterns.patterns.forEach { p ->
                        Text("• ${p.name}", color = JarvisTextMuted)
                    }
                }
            }
            AdminSection.SKILLS -> {
                AdminCard(title = "AI Skills Registry") {
                    val pluginManager = remember { JarvisPluginManager(context) }
                    var plugins by remember { mutableStateOf(pluginManager.loadPlugins()) }
                    Text("Built-in skills: ${JarvisToolRegistry.allTools().size} tools registered", color = JarvisTextPrimary)
                    JarvisToolRegistry.allTools().take(12).forEach { tool ->
                        Text("• ${tool.name} — ${tool.description.take(60)}", color = JarvisTextMuted)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Plugin skills:", color = JarvisCyan, fontWeight = FontWeight.Bold)
                    if (plugins.isEmpty()) {
                        Text("No plugins installed. Add JSON skills from Jarvis Lab → System.", color = JarvisTextMuted)
                    }
                    plugins.forEach { plugin ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plugin.name, color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
                                Text(plugin.description.take(80), color = JarvisTextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = {
                                pluginManager.savePlugin(plugin.copy(enabled = !plugin.enabled))
                                plugins = pluginManager.loadPlugins()
                            }) {
                                Text(if (plugin.enabled) "On" else "Off", color = JarvisCyan)
                            }
                        }
                    }
                }
            }
            AdminSection.LOGS -> {
                AdminCard(title = "Activity Logs") {
                    val entries = JarvisActivityLog.entries(context)
                    if (entries.isEmpty()) {
                        Text("No admin activity yet.", color = JarvisTextMuted)
                    }
                    entries.take(30).forEach { entry ->
                        Text("• $entry", color = JarvisTextPrimary)
                    }
                }
            }
            AdminSection.SETTINGS -> {
                AdminCard(title = "Settings") {
                    Button(
                        onClick = {
                            val ok = licenseManager.createBackup()
                            notice = if (ok) "Backup saved under your license key, Sir." else "No license active — nothing to back up."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisNavy)
                    ) {
                        Text("Save license backup now")
                    }
                    OutlinedButton(onClick = {
                        licenseManager.clearLicense()
                        onClose()
                    }) {
                        Text("Sign out of license", color = JarvisAlertRed)
                    }
                    Text(
                        text = "All license keys are 6 characters. The admin key is stored hashed only and is never shown. User keys are kept in this phone's private storage only.",
                        color = JarvisTextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

private enum class AdminSection(val label: String) {
    DASHBOARD("Dashboard"),
    USERS("User & Licenses"),
    TASKS("Task Management"),
    SECURITY("Security"),
    SKILLS("Skills & Core"),
    LOGS("Activity Logs"),
    SETTINGS("Settings")
}

@Composable
private fun AdminCard(title: String, content: @Composable () -> Unit) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = JarvisCyan, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun AdminStatRow(stats: List<Pair<String, String>>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.forEach { (label, value) ->
            Surface(
                color = JarvisSurface,
                border = BorderStroke(1.dp, JarvisBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(text = value, style = MaterialTheme.typography.titleLarge, color = JarvisGold, fontWeight = FontWeight.Bold)
                    Text(text = label, style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
                }
            }
        }
    }
}

@Composable
private fun AdminUserRow(
    user: LicenseUser,
    keyText: String,
    selected: Boolean = false,
    onSelect: (() -> Unit)? = null,
    onTier: (LicenseTier) -> Unit,
    onReissue: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Surface(
        color = if (selected) JarvisSurfaceElevated else JarvisSurface,
        border = BorderStroke(1.dp, if (selected) JarvisCyan else JarvisBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .let { m -> if (onSelect != null) m.clickable { onSelect() } else m }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(JarvisGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.name.firstOrNull()?.uppercase() ?: "?",
                        color = JarvisNavy,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = user.name, color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
                    Text(text = user.country, color = JarvisTextMuted, style = MaterialTheme.typography.bodySmall)
                }
                Surface(
                    color = when (user.tier) {
                        LicenseTier.ADMIN -> JarvisGold
                        LicenseTier.PREMIUM -> JarvisCyan
                        LicenseTier.NORMAL -> JarvisSurfaceElevated
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = when (user.tier) {
                            LicenseTier.ADMIN -> "Admin (Unlocked)"
                            LicenseTier.PREMIUM -> "Premium (Paid)"
                            LicenseTier.NORMAL -> "Normal (Free)"
                        },
                        color = if (user.tier == LicenseTier.NORMAL) JarvisTextPrimary else JarvisNavy,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (selected) {
                Text(text = keyText, color = JarvisGold, fontWeight = FontWeight.Bold)
                if (user.email.isNotBlank()) Text(text = user.email, color = JarvisTextMuted, style = MaterialTheme.typography.bodySmall)
                if (user.links.isNotBlank()) Text(text = user.links, color = JarvisTextMuted, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    onReissue?.let {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LicenseTier.entries.forEach { t ->
                                OutlinedButton(onClick = { onTier(t) }) {
                                    Text(t.name, color = JarvisCyan, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    onReissue?.let {
                        OutlinedButton(onClick = it) { Text("REISSUE KEY", color = JarvisCyan) }
                    }
                    onDelete?.let {
                        OutlinedButton(onClick = it) { Text("Delete", color = JarvisAlertRed) }
                    }
                }
            } else {
                Text(text = "Tap to see the license key", color = JarvisTextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AdminField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = JarvisTextMuted) },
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
}

/** Tiny admin activity log (last 50 entries, private prefs). */
object JarvisActivityLog {
    private const val PREFS = "jarvis_admin_log"
    private const val KEY = "entries"

    fun log(context: Context, action: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = entries(context).toMutableList()
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date())
        existing.add(0, "$stamp — $action")
        val arr = JSONArray()
        existing.take(50).forEach { arr.put(it) }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    fun entries(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }
}
