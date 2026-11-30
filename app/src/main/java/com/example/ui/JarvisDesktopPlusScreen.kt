package com.example.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agent.AgentRoute
import com.example.agent.JarvisAgentUiState
import com.example.agent.MessageSender
import com.example.queue.TaskStatus
import com.example.settings.JarvisSettingsRepository
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisLightBackground
import com.example.ui.theme.JarvisLightSurface
import com.example.ui.theme.JarvisLightSurfaceElevated
import com.example.ui.theme.JarvisLightTextMuted
import com.example.ui.theme.JarvisLightTextPrimary
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class DownloadEntry(val name: String, val sizeBytes: Long)

private enum class MicaTheme { DARK, LIGHT, DEEP_BLUE }

@Composable
fun JarvisDesktopPlusScreen(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    onNavigateRoute: (AgentRoute) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by settingsRepo.settings.collectAsStateWithLifecycle()
    var unlocked by remember { mutableStateOf(false) }

    // ---- PIN lock overlay ----
    // No PIN set yet: inline "set a 4-digit PIN" form. PIN set: require it
    // before the desktop is shown. Wrong PIN -> "Wrong PIN, Sir."
    if (settings.appLockPin.isBlank()) {
        PinSetupForm(
            onPinSet = { pin ->
                settingsRepo.setAppLockPin(pin)
                unlocked = true
            },
            modifier = modifier
        )
        return
    }
    if (!unlocked) {
        PinEntryForm(
            expectedPin = settings.appLockPin,
            onUnlocked = { unlocked = true },
            modifier = modifier
        )
        return
    }

    // ---- Mica theme (local state for this screen) ----
    var micaTheme by remember { mutableStateOf(MicaTheme.DARK) }
    val bgColor: Color
    val surfaceColor: Color
    val elevatedColor: Color
    val textColor: Color
    val mutedColor: Color
    when (micaTheme) {
        MicaTheme.DARK -> {
            bgColor = JarvisNavy
            surfaceColor = JarvisSurface
            elevatedColor = JarvisSurfaceElevated
            textColor = JarvisTextPrimary
            mutedColor = JarvisTextMuted
        }
        MicaTheme.LIGHT -> {
            bgColor = JarvisLightBackground
            surfaceColor = JarvisLightSurface
            elevatedColor = JarvisLightSurfaceElevated
            textColor = JarvisLightTextPrimary
            mutedColor = JarvisLightTextMuted
        }
        MicaTheme.DEEP_BLUE -> {
            bgColor = Color(0xFF0A2540)
            surfaceColor = Color(0xFF123A5C)
            elevatedColor = Color(0xFF1B4A73)
            textColor = JarvisTextPrimary
            mutedColor = JarvisTextMuted
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Desktop+",
            color = textColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        // Mica theme chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MicaTheme.entries.forEach { theme ->
                val selected = theme == micaTheme
                OutlinedButton(
                    onClick = { micaTheme = theme },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) JarvisCyan else Color.Transparent,
                        contentColor = if (selected) JarvisNavy else textColor
                    )
                ) {
                    Text(
                        text = when (theme) {
                            MicaTheme.DARK -> "Dark"
                            MicaTheme.LIGHT -> "Light"
                            MicaTheme.DEEP_BLUE -> "Deep Blue"
                        },
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        StartMenuSection(
            surfaceColor = surfaceColor,
            elevatedColor = elevatedColor,
            textColor = textColor,
            mutedColor = mutedColor
        )

        FloatingWindowsSection(
            uiState = uiState,
            surfaceColor = surfaceColor,
            elevatedColor = elevatedColor,
            textColor = textColor,
            mutedColor = mutedColor,
            onNavigateRoute = onNavigateRoute,
            onSendMessage = onSendMessage
        )

        FileExplorerSection(
            surfaceColor = surfaceColor,
            textColor = textColor,
            mutedColor = mutedColor
        )
    }
}

@Composable
private fun PinSetupForm(onPinSet: (String) -> Unit, modifier: Modifier = Modifier) {
    var pin by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Set a 4-digit PIN",
            color = JarvisTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Desktop+ locks behind this PIN, Sir.",
            color = JarvisTextMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(4) },
            label = { Text(text = "4-digit PIN", color = JarvisTextMuted) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { onPinSet(pin) },
            enabled = pin.length == 4,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold)
        ) {
            Text(text = "Set PIN", color = JarvisNavy, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PinEntryForm(
    expectedPin: String,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Desktop+ is locked",
            color = JarvisTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Enter your 4-digit PIN, Sir.",
            color = JarvisTextMuted,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = {
                pin = it.filter { ch -> ch.isDigit() }.take(4)
                wrongPin = false
            },
            label = { Text(text = "PIN", color = JarvisTextMuted) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        if (wrongPin) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Wrong PIN, Sir.", color = JarvisAlertRed, fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                if (pin == expectedPin) {
                    onUnlocked()
                } else {
                    wrongPin = true
                    pin = ""
                }
            },
            enabled = pin.length == 4,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan)
        ) {
            Text(text = "Unlock", color = JarvisNavy, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StartMenuSection(
    surfaceColor: Color,
    elevatedColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<ResolveInfo>>(emptyList()) }
    var loadFailed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching {
            withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(intent, 0)
                    .sortedBy { it.loadLabel(pm).toString().lowercase() }
            }
        }.onSuccess { apps = it }.onFailure { loadFailed = true }
    }

    val filtered = remember(query, apps) {
        if (query.isBlank()) apps
        else {
            val pm = context.packageManager
            apps.filter {
                it.loadLabel(pm).toString().contains(query, ignoreCase = true)
            }
        }
    }

    Surface(
        color = surfaceColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Start menu",
                color = JarvisGold,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(text = "Search apps…", color = mutedColor) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (loadFailed) {
                Text(
                    text = "Could not list apps on this phone.",
                    color = JarvisAlertRed,
                    fontSize = 13.sp
                )
            } else if (filtered.isEmpty()) {
                Text(
                    text = if (apps.isEmpty()) "Loading apps…" else "No app matches \"$query\".",
                    color = mutedColor,
                    fontSize = 13.sp
                )
            } else {
                filtered.chunked(3).forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowApps.forEach { app ->
                            StartMenuAppCell(
                                app = app,
                                textColor = textColor,
                                elevatedColor = elevatedColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowApps.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun StartMenuAppCell(
    app: ResolveInfo,
    textColor: Color,
    elevatedColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val label = remember(app) { app.loadLabel(pm).toString() }
    val iconBitmap = remember(app) {
        runCatching { app.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull()
    }
    Surface(
        color = elevatedColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable {
            runCatching {
                val launch = pm.getLaunchIntentForPackage(app.activityInfo.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = label,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = label,
                color = textColor,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FloatingWindowsSection(
    uiState: JarvisAgentUiState,
    surfaceColor: Color,
    elevatedColor: Color,
    textColor: Color,
    mutedColor: Color,
    onNavigateRoute: (AgentRoute) -> Unit,
    onSendMessage: (String) -> Unit
) {
    Surface(
        color = surfaceColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Floating windows",
                color = JarvisGold,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            val lastAssistant = uiState.messages
                .lastOrNull { it.sender == MessageSender.ASSISTANT }?.text
                ?: "No messages yet."
            FloatingWindowCard(
                title = "Chat",
                preview = lastAssistant,
                textColor = textColor,
                mutedColor = mutedColor,
                elevatedColor = elevatedColor,
                onOpenFull = { onNavigateRoute(AgentRoute.CHAT) }
            )
            Spacer(modifier = Modifier.height(8.dp))

            val runningCount = uiState.tasks.count { it.status == TaskStatus.RUNNING }
            val pendingCount = uiState.tasks.count { it.status == TaskStatus.PENDING_NETWORK }
            FloatingWindowCard(
                title = "Tasks",
                preview = "$runningCount running • $pendingCount waiting",
                textColor = textColor,
                mutedColor = mutedColor,
                elevatedColor = elevatedColor,
                onOpenFull = { onNavigateRoute(AgentRoute.AGENT_BOARD) }
            )
            Spacer(modifier = Modifier.height(8.dp))

            FloatingWindowCard(
                title = "Memory",
                preview = if (uiState.savedMemories.isEmpty()) {
                    "Nothing saved yet — ask Jarvis to remember something."
                } else {
                    "${uiState.savedMemories.size} saved memories — latest: " +
                        (uiState.savedMemories.firstOrNull()?.fact ?: "")
                },
                textColor = textColor,
                mutedColor = mutedColor,
                elevatedColor = elevatedColor,
                onOpenFull = { onSendMessage("Show me what you remember.") }
            )
        }
    }
}

@Composable
private fun FloatingWindowCard(
    title: String,
    preview: String,
    textColor: Color,
    mutedColor: Color,
    elevatedColor: Color,
    onOpenFull: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    Surface(
        color = elevatedColor,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (expanded) "▾" else "▸",
                    color = mutedColor,
                    fontSize = 15.sp
                )
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = preview,
                    color = mutedColor,
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onOpenFull) {
                    Text(text = "Open full", color = textColor)
                }
            }
        }
    }
}

@Composable
private fun FileExplorerSection(
    surfaceColor: Color,
    textColor: Color,
    mutedColor: Color
) {
    val context = LocalContext.current
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var downloads by remember { mutableStateOf<List<DownloadEntry>>(emptyList()) }
    var downloadsFailed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        files = runCatching {
            withContext(Dispatchers.IO) {
                context.filesDir.listFiles()
                    ?.filter { it.isFile }
                    ?.sortedBy { it.name }
                    ?: emptyList()
            }
        }.getOrDefault(emptyList())

        runCatching {
            withContext(Dispatchers.IO) {
                val entries = mutableListOf<DownloadEntry>()
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    arrayOf(
                        MediaStore.Downloads.DISPLAY_NAME,
                        MediaStore.Downloads.SIZE
                    ),
                    null,
                    null,
                    "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.Downloads.SIZE)
                    while (cursor.moveToNext()) {
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        if (!name.isNullOrBlank()) entries.add(DownloadEntry(name, size))
                    }
                }
                entries
            }
        }.onSuccess { downloads = it }.onFailure { downloadsFailed = true }
    }

    Surface(
        color = surfaceColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "File explorer",
                color = JarvisGold,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "App files", color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (files.isEmpty()) {
                Text(text = "No files in the app folder yet.", color = mutedColor, fontSize = 13.sp)
            } else {
                files.forEach { file ->
                    FileRow(name = file.name, sizeText = formatFileSize(file.length()), textColor = textColor, mutedColor = mutedColor)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Downloads", color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            when {
                downloadsFailed -> Text(
                    text = "Could not read Downloads on this phone.",
                    color = JarvisAlertRed,
                    fontSize = 13.sp
                )
                downloads.isEmpty() -> Text(
                    text = "No downloads found.",
                    color = mutedColor,
                    fontSize = 13.sp
                )
                else -> downloads.forEach { entry ->
                    FileRow(name = entry.name, sizeText = formatFileSize(entry.sizeBytes), textColor = textColor, mutedColor = mutedColor)
                }
            }
        }
    }
}

@Composable
private fun FileRow(name: String, sizeText: String, textColor: Color, mutedColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            color = textColor,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = sizeText, color = mutedColor, fontSize = 12.sp)
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}
