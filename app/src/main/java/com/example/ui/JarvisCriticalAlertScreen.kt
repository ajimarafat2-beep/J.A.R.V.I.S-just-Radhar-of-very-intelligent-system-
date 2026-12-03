package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.voice.VoicePhase
import kotlinx.coroutines.delay
import java.util.Locale
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

/**
 * Critical Alert UI (M24) + Privacy Bar (M25) + bottom status strip (M17)
 * + voice timer big countdown (M37).
 *
 * Critical Alert: a red full-screen alert when Threat Shield finds a
 * high-risk app — "JARVIS ALERT" with what was found and a Dismiss button.
 * It never blocks the app permanently; dismissing hides it for the session.
 */

/** Full-screen red alert. Show when a high-risk threat is found. */
@Composable
fun JarvisCriticalAlertOverlay(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    onOpenSecurity: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisAlertRed.copy(alpha = 0.96f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "⚠ JARVIS ALERT",
                style = MaterialTheme.typography.headlineMedium,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = JarvisTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onOpenSecurity,
                colors = ButtonDefaults.buttonColors(containerColor = JarvisTextPrimary, contentColor = JarvisAlertRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("See the threat", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, JarvisTextPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Dismiss", color = JarvisTextPrimary)
            }
        }
    }
}

/**
 * Privacy Bar (M25). Honest by design: when offline isolation is on, no
 * cloud call happens at all — "0 bytes sent to cloud". Otherwise the bar
 * says which cloud brains are in use, so the user always knows.
 */
@Composable
fun JarvisPrivacyBar(
    offlineIsolationMode: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurfaceElevated,
        border = BorderStroke(1.dp, JarvisEmerald.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "Privacy",
                tint = JarvisEmerald,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (offlineIsolationMode) {
                    "Privacy Bar — 0 bytes sent to cloud (offline isolation on)"
                } else {
                    "Privacy Bar — cloud brain: your Gemini / Claude / ChatGPT keys only"
                },
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextPrimary
            )
        }
    }
}

/** Bottom status strip (M17): reasoning / mic / cam / new chat / sleep. */
@Composable
fun JarvisStatusStrip(
    voicePhase: VoicePhase,
    micGranted: Boolean,
    cameraGranted: Boolean,
    sleepMode: Boolean,
    onNewChat: () -> Unit,
    onToggleSleep: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusChip("reasoning: ${if (voicePhase == VoicePhase.IDLE) "off" else "on"}")
        StatusChip("mic: ${if (micGranted) "on" else "off"}")
        StatusChip("cam: ${if (cameraGranted) "on" else "off"}")
        Surface(
            color = JarvisSurfaceElevated,
            border = BorderStroke(1.dp, JarvisCyan.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.clickable { onNewChat() }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Chat,
                    contentDescription = null,
                    tint = JarvisCyan,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "new chat", style = MaterialTheme.typography.labelSmall, color = JarvisCyan)
            }
        }
        Surface(
            color = if (sleepMode) JarvisGold.copy(alpha = 0.2f) else JarvisSurfaceElevated,
            border = BorderStroke(1.dp, JarvisGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.clickable { onToggleSleep() }
        ) {
            Text(
                text = if (sleepMode) "sleep: on" else "sleep",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisGold,
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun StatusChip(text: String) {
    Surface(
        color = JarvisSurfaceElevated,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Voice timer — big visual countdown (M37). Counts down locally to
 * [endsAtMillis]; when it hits zero it shows "Time's up, Sir." until
 * dismissed. The timer itself is set by the phone control manager
 * (setPhoneQuickTimer); this overlay is only the display.
 */
@Composable
fun JarvisVoiceTimerOverlay(
    endsAtMillis: Long,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var remainingSeconds by remember { mutableStateOf(0L) }
    LaunchedEffect(endsAtMillis) {
        while (true) {
            remainingSeconds = ((endsAtMillis - System.currentTimeMillis()) / 1000).coerceAtLeast(0L)
            if (remainingSeconds <= 0L) break
            delay(1000)
        }
    }
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeText = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(28.dp)
        ) {
            Text(
                text = if (remainingSeconds > 0) "Timer" else "Time's up, Sir.",
                style = MaterialTheme.typography.headlineMedium,
                color = JarvisGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge,
                color = JarvisCyan,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy)
            ) {
                Text("Dismiss", fontWeight = FontWeight.Bold)
            }
        }
    }
}
