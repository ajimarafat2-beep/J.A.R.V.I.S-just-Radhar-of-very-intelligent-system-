package com.example.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Slice C — Desktop mode (P3-4): a launcher-style desktop skin, not a real
 * desktop OS (a phone cannot become Windows — see the master plan, X9).
 * Taskbar + window cards + app grid + file explorer entry, with Jarvis's
 * real work behind every card: voice, chat, agent board, settings, and
 * opening the phone's own apps and files.
 */
@Composable
fun JarvisDesktopModeScreen(
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenAgentBoard: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val apps = remember { mutableStateListOf<DesktopAppEntry>() }
    var clockText by remember { mutableStateOf(currentTimeText()) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = currentTimeText()
            delay(30_000L)
        }
    }
    LaunchedEffect(Unit) {
        val found = withContext(Dispatchers.IO) { loadLaunchableApps(context) }
        apps.clear()
        apps += found
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top bar: orb + title + clock + close.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            JarvisHologramOrb(size = 32.dp, activeGold = false, animate = false)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Jarvis Desktop",
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your phone, as a desktop — Sir",
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisTextMuted
                )
            }
            Text(text = clockText, style = MaterialTheme.typography.labelMedium, color = JarvisCyan)
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onBack, modifier = Modifier.testTag("desktop_close_button")) {
                Icon(imageVector = Icons.Filled.Home, contentDescription = "Back to phone mode", tint = JarvisTextPrimary)
            }
        }

        // Window cards: Jarvis's real screens, as desktop windows.
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DesktopWindowCard(
                title = "Chat",
                subtitle = "Talk to Jarvis",
                icon = Icons.Filled.Chat,
                onClick = onOpenChat,
                modifier = Modifier.weight(1f)
            )
            DesktopWindowCard(
                title = "Agent",
                subtitle = "Live board + tasks",
                icon = Icons.Filled.Mic,
                onClick = onOpenAgentBoard,
                modifier = Modifier.weight(1f)
            )
            DesktopWindowCard(
                title = "Files",
                subtitle = "Your files",
                icon = Icons.Filled.Folder,
                onClick = { openFileManager(context) },
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Apps",
            style = MaterialTheme.typography.titleMedium,
            color = JarvisGold,
            fontWeight = FontWeight.Bold
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(apps, key = { it.packageName }) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .testTag("desktop_app_${app.packageName}")
                        .clickable { launchApp(context, app.packageName) }
                        .padding(4.dp)
                ) {
                    val bitmap = app.icon
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = null,
                            tint = JarvisCyan,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Taskbar: voice orb, chat, apps, settings.
        Surface(
            color = JarvisSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onStartVoice,
                    modifier = Modifier.testTag("desktop_taskbar_voice_button")
                ) {
                    JarvisHologramOrb(size = 36.dp, activeGold = true, animate = true)
                }
                IconButton(onClick = onOpenChat, modifier = Modifier.testTag("desktop_taskbar_chat_button")) {
                    Icon(imageVector = Icons.Filled.Chat, contentDescription = "Chat", tint = JarvisTextPrimary)
                }
                IconButton(onClick = onOpenAgentBoard, modifier = Modifier.testTag("desktop_taskbar_agent_button")) {
                    Icon(imageVector = Icons.Filled.Mic, contentDescription = "Agent board", tint = JarvisTextPrimary)
                }
                IconButton(onClick = { openFileManager(context) }, modifier = Modifier.testTag("desktop_taskbar_files_button")) {
                    Icon(imageVector = Icons.Filled.Folder, contentDescription = "Files", tint = JarvisTextPrimary)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("desktop_taskbar_settings_button")) {
                    Icon(imageVector = Icons.Filled.Settings, contentDescription = "Settings", tint = JarvisTextPrimary)
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun DesktopWindowCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(92.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = JarvisGold)
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
        }
    }
}

private data class DesktopAppEntry(
    val label: String,
    val packageName: String,
    val icon: Bitmap?
)

private fun loadLaunchableApps(context: Context): List<DesktopAppEntry> {
    val pm = context.packageManager
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val infos = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(main, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(main, 0)
        }
    }.getOrDefault(emptyList())
    return infos
        .mapNotNull { info ->
            val activity = info.activityInfo ?: return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(activity.applicationInfo).toString() }
                .getOrNull() ?: activity.packageName
            val icon = runCatching {
                pm.getApplicationIcon(activity.applicationInfo).toBitmap(96, 96)
            }.getOrNull()
            DesktopAppEntry(label, activity.packageName, icon)
        }
        .sortedBy { it.label.lowercase(Locale.US) }
        .take(24)
}

private fun launchApp(context: Context, packageName: String) {
    runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return
        context.startActivity(intent)
    }
}

private fun openFileManager(context: Context) {
    val pm = context.packageManager
    val filesApp = pm.getLaunchIntentForPackage("com.google.android.apps.nbu.files")
        ?: pm.getLaunchIntentForPackage("com.android.documentsui")
    runCatching {
        if (filesApp != null) {
            context.startActivity(filesApp.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val downloads = Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(downloads)
    }
}

private fun currentTimeText(): String =
    SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date())
