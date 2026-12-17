package com.example.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agent.AgentRoute

private val GlassBlack = Color(0xE6111114)
private val GlassTeal = Color(0xFF0FA3A3)
private val Cobalt = Color(0xFF2B49A3)

private data class GlassTab(val route: AgentRoute?, val icon: ImageVector, val label: String)

/** Transparent glass expanding-pill nav: inactive icon only, active cobalt pill icon+label. Never hides. */
@Composable
fun JarvisGlassNav(
    currentRoute: AgentRoute,
    onSelectRoute: (AgentRoute) -> Unit,
    onNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        GlassTab(AgentRoute.AGENT_BOARD, Icons.Filled.AutoAwesome, "Agent"),
        GlassTab(AgentRoute.CHAT, Icons.Filled.ChatBubble, "Chat"),
        GlassTab(null, Icons.Filled.Add, "New"),
        GlassTab(AgentRoute.QUEUE, Icons.Filled.CheckCircle, "Tasks"),
        GlassTab(AgentRoute.SETTINGS, Icons.Filled.Settings, "Settings")
    )
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center) {
        Surface(color = if (dark) Color(0x751A1A20) else Color(0xBFFFFFFF),
            shape = RoundedCornerShape(16.dp), shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp,
                if (dark) Color(0x4DFFFFFF) else Color(0x33000000)),
            modifier = Modifier.fillMaxWidth().height(68.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 11.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { tab ->
                    val selected = tab.route != null && tab.route == currentRoute
                    val bg by animateColorAsState(if (selected) Cobalt else Color.Transparent, label = "navBg")
                    Row(Modifier.height(46.dp).clip(RoundedCornerShape(12.dp)).background(bg)
                        .clickable { if (tab.route == null) onNewChat() else onSelectRoute(tab.route) }
                        .padding(horizontal = if (selected) 14.dp else 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(tab.icon, tab.label,
                            tint = if (selected) Color.White else if (dark) Color.White else Color.Black,
                            modifier = Modifier.size(26.dp))
                        if (selected) Text(tab.label, color = Color.White,
                            fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun FinalCard(title: String, subtitle: String, icon: ImageVector, onClick: (() -> Unit)? = null,
                      trailing: @Composable (() -> Unit)? = null) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Cobalt),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            trailing?.invoke()
        }
    }
}

private fun prefs(ctx: Context) = ctx.getSharedPreferences("jarvis_final_ui", Context.MODE_PRIVATE)

@Composable
fun JarvisConnectionsPluginsScreen(onOpenWearable: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val apps = listOf("Gmail","Google Calendar","Google Drive","WhatsApp","Telegram","Facebook",
        "Instagram","TikTok","Spotify","GitHub","Smart Home")
    val skills = listOf("Voice-first control","Auto multilingual","Live web search brain","Multi-AI fallback",
        "Watch sync","Family Identity Guard","Threat firewall","Smart Vision","Offline fallback","App builder")
    var tick by remember { mutableIntStateOf(0) }
    fun state(key: String, def: Boolean): Boolean { tick; return prefs(ctx).getBoolean(key, def) }
    fun flip(key: String, def: Boolean) { prefs(ctx).edit().putBoolean(key, !state(key, def)).apply(); tick++ }
    var newPlugin by remember { mutableStateOf("") }
    var plugins by remember { mutableStateOf(prefs(ctx).getStringSet("plugins", emptySet())!!.toList()) }
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Connections & Plugins", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { Text("Connected Apps", fontWeight = FontWeight.Bold) }
        items(apps) { app ->
            val on = state("app_$app", false)
            FinalCard(app, if (on) "Connected" else "Not connected", Icons.Filled.Extension) {
                Switch(checked = on, onCheckedChange = { flip("app_$app", false) })
            }
        }
        item { Text("Connected Devices", fontWeight = FontWeight.Bold) }
        item { FinalCard("Wearable", "Smart watch & fit band HUD", Icons.Filled.Watch, onOpenWearable) }
        item { Text("Skills", fontWeight = FontWeight.Bold) }
        items(skills) { s ->
            val on = state("skill_$s", s != "Offline fallback")
            FinalCard(s, if (on) "On" else "Off", Icons.Filled.AutoAwesome) {
                Switch(checked = on, onCheckedChange = { flip("skill_$s", s != "Offline fallback") })
            }
        }
        item { Text("Skills & Plugins", fontWeight = FontWeight.Bold) }
        items(plugins) { p ->
            val on = state("plugin_$p", true)
            FinalCard(p, "Installed plugin", Icons.Filled.Extension) {
                Switch(checked = on, onCheckedChange = { flip("plugin_$p", true) })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newPlugin, { newPlugin = it }, label = { Text("Add Plugin / Skill name") },
                    modifier = Modifier.weight(1f), singleLine = true)
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (newPlugin.isNotBlank()) {
                        plugins = plugins + newPlugin.trim()
                        prefs(ctx).edit().putStringSet("plugins", plugins.toSet()).apply()
                        newPlugin = ""
                    }
                }) { Text("Add") }
            }
        }
        item { Text("Plugin Store", fontWeight = FontWeight.Bold) }
        items(listOf("Flight Tracker","Recipe Chef","Cricket Live","Expense Tracker")) { p ->
            FinalCard(p, "Tap Install to add", Icons.Filled.Extension, onClick = {
                if (p !in plugins) { plugins = plugins + p
                    prefs(ctx).edit().putStringSet("plugins", plugins.toSet()).apply() }
            }) { Text(if (p in plugins) "Installed" else "Install", color = Cobalt, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun JarvisHeadlinesScreen(onAsk: (String) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Today Headlines", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { FinalCard("Morning Briefing", "Tap Listen — Jarvis reads today's briefing live",
            Icons.Filled.Newspaper, onClick = { onAsk("Give me today's morning briefing with top headlines, Sir style.") }) }
        items(listOf("Bangladesh headlines","World headlines","Technology headlines","Sports headlines")) { h ->
            FinalCard(h, "Live from web search — tap to read", Icons.Filled.Newspaper,
                onClick = { onAsk("Search live and tell me today's $h with sources.") })
        }
    }
}

@Composable
fun JarvisGuardPanelScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Call & Notification Guard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        items(listOf("Call Guard","SMS Shield","Call-Waiting Guard","Notification Filter")) { g ->
            tick
            val on = prefs(ctx).getBoolean("guard_$g", true)
            FinalCard(g, if (on) "Protecting you" else "Off", Icons.Filled.Shield) {
                Switch(checked = on, onCheckedChange = {
                    prefs(ctx).edit().putBoolean("guard_$g", it).apply(); tick++
                })
            }
        }
        item { Text("Recent alerts appear here when Jarvis blocks a phishing SMS, flags a vishing call, or warns on call waiting.",
            style = MaterialTheme.typography.bodySmall) }
    }
}

/** Agent Mode: robot-head area + left tasks/schedule + right name/status. No live captions. */
@Composable
fun JarvisAgentBoardPanel(taskTitles: List<String>, status: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(120.dp).clip(CircleShape).background(Cobalt), contentAlignment = Alignment.Center) {
            Box(Modifier.size(84.dp).clip(CircleShape).background(Color.Black), contentAlignment = Alignment.Center) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFE8F2FF)))
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFE8F2FF)))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tasks & Schedule", fontWeight = FontWeight.Bold)
                    if (taskTitles.isEmpty()) Text("No tasks yet, Sir.", style = MaterialTheme.typography.bodySmall)
                    taskTitles.take(8).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
            }
            Surface(shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Jarvis", fontWeight = FontWeight.Bold)
                    Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
