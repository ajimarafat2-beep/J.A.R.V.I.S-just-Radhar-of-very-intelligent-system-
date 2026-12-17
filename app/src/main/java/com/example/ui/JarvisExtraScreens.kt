package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

private val Cobalt = Color(0xFF2B49A3)
private fun prefs(ctx: Context) = ctx.getSharedPreferences("jarvis_extra", Context.MODE_PRIVATE)
private fun toast(ctx: Context, msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

@Composable
fun JarvisRobotHeader(title: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Cobalt), contentAlignment = Alignment.Center) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Color.Black), contentAlignment = Alignment.Center) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFE8F2FF)))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFE8F2FF)))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ExtraCard(title: String, subtitle: String, icon: ImageVector,
                      onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    Surface(shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Cobalt),
                contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            trailing?.invoke()
        }
    }
}

@Composable
private fun ToggleList(title: String, items: List<Pair<String, String>>, icon: ImageVector, prefix: String) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { JarvisRobotHeader(title) }
        items(items) { (name, sub) ->
            tick
            val on = prefs(ctx).getBoolean(prefix + name, false)
            ExtraCard(name, if (on) "Connected • $sub" else sub, icon) {
                Switch(checked = on, onCheckedChange = {
                    prefs(ctx).edit().putBoolean(prefix + name, it).apply(); tick++
                    toast(ctx, if (it) "$name connected" else "$name disconnected")
                })
            }
        }
    }
}

@Composable
fun JarvisConnectorsScreen(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    val all = listOf("Gmail" to "Read & send mail", "Google Calendar" to "Events & reminders",
        "Google Drive" to "Files & documents", "WhatsApp" to "Messages", "Telegram" to "Messages",
        "Facebook" to "Posts & pages", "Instagram" to "Posts & messages", "Spotify" to "Music",
        "GitHub" to "Repos & builds", "Figma" to "Designs", "Canva" to "Posters", "Lovable" to "App builder",
        "Replit" to "App builder", "Smart Home" to "Home devices")
    Column(modifier.fillMaxSize()) {
        OutlinedTextField(query, { query = it }, label = { Text("Search connectors") },
            modifier = Modifier.fillMaxWidth().padding(16.dp), singleLine = true)
        ToggleList("Connectors", all.filter { it.first.contains(query, true) }, Icons.Filled.Extension, "connector_")
    }
}

@Composable
fun JarvisSecureStorageScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var site by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var tick by remember { mutableIntStateOf(0) }
    var show by remember { mutableStateOf<String?>(null) }
    val entries = remember(tick) {
        prefs(ctx).getStringSet("vault_entries", emptySet())!!.sorted()
    }
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { JarvisRobotHeader("Secure Storage") }
        item { Text("Passwords stay on this phone only. Tap an entry to reveal, tap again to hide.",
            style = MaterialTheme.typography.bodySmall) }
        items(entries) { e ->
            val parts = e.split("|")
            ExtraCard(parts.getOrElse(0) { e }, parts.getOrElse(1) { "" } +
                if (show == e) " • " + parts.getOrElse(2) { "" } else " • ••••••••",
                Icons.Filled.Lock, onClick = { show = if (show == e) null else e }) {
                IconButton(onClick = {
                    prefs(ctx).edit().putStringSet("vault_entries", (entries - e).toSet()).apply(); tick++
                }) { Icon(Icons.Filled.Delete, "Delete") }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(site, { site = it }, label = { Text("Site (e.g. github.com)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(user, { user = it }, label = { Text("Username / email") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(pass, { pass = it }, label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    if (site.isNotBlank() && pass.isNotBlank()) {
                        val entry = "${site.trim()}|${user.trim()}|${pass}"
                        prefs(ctx).edit().putStringSet("vault_entries", (entries + entry).toSet()).apply()
                        site = ""; user = ""; pass = ""; tick++; toast(ctx, "Saved securely on this phone")
                    } else toast(ctx, "Site and password needed")
                }, modifier = Modifier.fillMaxWidth()) { Text("Add password") }
            }
        }
    }
}

@Composable
fun JarvisWalletScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { JarvisRobotHeader("Wallet") }
        item { ExtraCard("Payment methods", "Managed by your payment provider — Jarvis never stores card numbers",
            Icons.Filled.AccountBalanceWallet, onClick = {
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://pay.google.com"))) }
                    .onFailure { toast(ctx, "No browser found") }
            }) }
        item { ExtraCard("License plan", "Normal / Premium — manage in Settings → License & API Keys",
            Icons.Filled.VerifiedUser, onClick = { toast(ctx, "Open Settings → License & API Keys") }) }
    }
}

@Composable
fun JarvisDevicesScreen(onOpenWearable: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { JarvisRobotHeader("Devices") }
        item { ExtraCard("This device", android.os.Build.MODEL + " • Active • Android", Icons.Filled.PhoneAndroid,
            onClick = { toast(ctx, "This is your current device") }) }
        item { ExtraCard("Wearable", "Smart watch & fit band HUD", Icons.Filled.Watch, onClick = onOpenWearable) }
        item { ExtraCard("Bluetooth", "Pair watch, earbuds and other devices", Icons.Filled.Bluetooth,
            onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } }) }
        item { ExtraCard("Wi-Fi", "Network settings", Icons.Filled.Wifi,
            onClick = { runCatching { ctx.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }) }
    }
}

@Composable
fun JarvisMessagingScreen(modifier: Modifier = Modifier) =
    ToggleList("Messaging Channels", listOf("WhatsApp" to "Chat with Jarvis on WhatsApp",
        "Telegram" to "Chat with Jarvis on Telegram", "Messenger" to "Chat on Messenger"),
        Icons.Filled.ChatBubble, "messaging_")

@Composable
fun JarvisBrowserSettingsScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val opts = listOf("Web search" to "Allow", "Open links" to "Ask first", "Downloads" to "Ask first",
        "Location for search" to "Ask first")
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { JarvisRobotHeader("Browser") }
        items(opts) { (name, def) ->
            tick
            val value = prefs(ctx).getString("browser_$name", def)!!
            ExtraCard(name, value, Icons.Filled.Language, onClick = {
                val next = if (value == "Allow") "Ask first" else "Allow"
                prefs(ctx).edit().putString("browser_$name", next).apply(); tick++
            }) { Text("Change", color = Cobalt, fontWeight = FontWeight.Bold) }
        }
        item { Button(onClick = {
            opts.forEach { prefs(ctx).edit().remove("browser_${it.first}").apply() }; tick++
            toast(ctx, "Browser settings reset")
        }, modifier = Modifier.fillMaxWidth()) { Text("Reset to defaults") } }
    }
}

@Composable
fun JarvisDataControlsScreen(onClearChat: () -> Unit, onResetDefaults: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { JarvisRobotHeader("Data Controls") }
        item { ExtraCard("Clear chat history", "Deletes this chat from the phone", Icons.Filled.DeleteSweep,
            onClick = { onClearChat(); toast(ctx, "Chat cleared") }) }
        item { ExtraCard("App storage", "Android storage settings for Jarvis", Icons.Filled.Storage,
            onClick = { runCatching {
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + ctx.packageName))) } }) }
        item { ExtraCard(if (confirmReset) "Tap again to reset Jarvis" else "Reset Jarvis",
            "Settings back to defaults", Icons.Filled.Refresh,
            onClick = { if (confirmReset) { onResetDefaults(); confirmReset = false; toast(ctx, "Jarvis reset") }
                else confirmReset = true }) }
    }
}
