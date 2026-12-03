package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Locale
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

/**
 * New Setup Screen (2026-11-30 spec).
 *
 * Top: Jarvis logo + "Jarvis" + full name. Middle: a big card with the full
 * name. Below: "Setup" and the line "Setup your Jarvis, please setup your
 * Jarvis" — spoken by Jarvis in English voice. "Get Start" starts the
 * permission flow: the orb morphs into a MICROPHONE icon ("Please access
 * your microphone", English) → CAMERA icon (English instructions) →
 * real-time notification access → real-time call access → email login →
 * setup done.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun JarvisNewSetupScreen(
    onContinueToSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(SetupStep.INTRO) }

    // Jarvis speaks the setup lines in English, with its own voice.
    val tts = remember {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // English voice, as the spec asks.
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { tts.stop() }; runCatching { tts.shutdown() } }
    }
    fun speakEnglish(line: String) {
        runCatching {
            tts.language = Locale.US
            tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "jarvis-setup")
        }
    }
    LaunchedEffect(step) {
        when (step) {
            SetupStep.INTRO -> speakEnglish("Setup your Jarvis, please setup your Jarvis.")
            SetupStep.MICROPHONE -> speakEnglish("Please access your microphone.")
            SetupStep.CAMERA -> speakEnglish("Please allow camera access, so I can see the world for you.")
            SetupStep.NOTIFICATIONS -> speakEnglish("Please allow notifications, so I can alert you in real time.")
            SetupStep.CALLS -> speakEnglish("Please allow call access, so I can manage your calls for you.")
            SetupStep.EMAIL -> speakEnglish("Please sign in with your email to finish the setup, Sir.")
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { step = SetupStep.CAMERA }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { step = SetupStep.NOTIFICATIONS }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { step = SetupStep.CALLS }
    val callsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { step = SetupStep.EMAIL }

    fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        // Top: logo + "Jarvis" + full name.
        AnimatedContent(targetState = step, label = "setup-orb") { current ->
            when (current) {
                SetupStep.INTRO, SetupStep.EMAIL -> JarvisHologramOrb(
                    size = 140.dp, activeGold = true, animate = true
                )
                SetupStep.MICROPHONE -> SetupMorphIcon(Icons.Filled.Mic, "Microphone")
                SetupStep.CAMERA -> SetupMorphIcon(Icons.Filled.CameraAlt, "Camera")
                SetupStep.NOTIFICATIONS -> SetupMorphIcon(Icons.Filled.Notifications, "Notifications")
                SetupStep.CALLS -> SetupMorphIcon(Icons.Filled.Call, "Calls")
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Jarvis",
            style = MaterialTheme.typography.headlineLarge,
            color = JarvisGold,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "J.A.R.V.I.S.",
            style = MaterialTheme.typography.titleMedium,
            color = JarvisCyan
        )
        Text(
            text = "Just A Rather Very Intelligent System",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisTextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(28.dp))

        // Big card with the full name.
        Surface(
            color = JarvisSurface,
            border = BorderStroke(1.dp, JarvisBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "J.A.R.V.I.S.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = JarvisCyan,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Just A Rather Very Intelligent System",
                    style = MaterialTheme.typography.bodyLarge,
                    color = JarvisTextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when (step) {
                        SetupStep.INTRO -> "Setup"
                        SetupStep.MICROPHONE -> "Microphone"
                        SetupStep.CAMERA -> "Camera"
                        SetupStep.NOTIFICATIONS -> "Notifications"
                        SetupStep.CALLS -> "Calls"
                        SetupStep.EMAIL -> "Email login"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (step) {
                        SetupStep.INTRO -> "Setup your Jarvis, please setup your Jarvis"
                        SetupStep.MICROPHONE -> "Please access your microphone"
                        SetupStep.CAMERA -> "Please allow camera access, so I can see the world for you"
                        SetupStep.NOTIFICATIONS -> "Please allow notifications for real-time alerts"
                        SetupStep.CALLS -> "Please allow call access for real-time call handling"
                        SetupStep.EMAIL -> "Sign in with your email to finish setup"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        when (step) {
            SetupStep.INTRO -> SetupButton("Get Start") { step = SetupStep.MICROPHONE }
            SetupStep.MICROPHONE -> SetupButton("Allow microphone") {
                if (hasPermission(Manifest.permission.RECORD_AUDIO)) step = SetupStep.CAMERA
                else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            SetupStep.CAMERA -> SetupButton("Allow camera") {
                if (hasPermission(Manifest.permission.CAMERA)) step = SetupStep.NOTIFICATIONS
                else cameraLauncher.launch(Manifest.permission.CAMERA)
            }
            SetupStep.NOTIFICATIONS -> SetupButton("Allow notifications") {
                if (Build.VERSION.SDK_INT < 33 ||
                    hasPermission(Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    step = SetupStep.CALLS
                } else {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            SetupStep.CALLS -> SetupButton("Allow call access") {
                callsLauncher.launch(
                    arrayOf(
                        Manifest.permission.CALL_PHONE,
                        Manifest.permission.READ_CALL_LOG,
                        Manifest.permission.READ_PHONE_STATE
                    )
                )
            }
            SetupStep.EMAIL -> SetupButton("Continue to email login") {
                onContinueToSignIn()
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (step != SetupStep.INTRO) {
            Text(
                text = "You can change any permission later in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

private enum class SetupStep { INTRO, MICROPHONE, CAMERA, NOTIFICATIONS, CALLS, EMAIL }

@Composable
private fun SetupMorphIcon(icon: ImageVector, description: String) {
    Surface(
        color = JarvisGold.copy(alpha = 0.15f),
        border = BorderStroke(2.dp, JarvisGold),
        shape = RoundedCornerShape(70.dp),
        modifier = Modifier.size(140.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = JarvisGold,
            modifier = Modifier
                .fillMaxSize()
                .padding(36.dp)
        )
    }
}

@Composable
private fun SetupButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Text(text = label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }
}
