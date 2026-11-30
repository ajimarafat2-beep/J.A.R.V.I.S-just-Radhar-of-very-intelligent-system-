package com.example.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ai.JarvisOnDeviceLlm
import com.example.settings.JarvisSettingsRepository
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.voice.JarvisOwnerVoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// The three voice toggles (barge-in / clap-to-wake / owner-voice check)
// live in the central JarvisSettings (JarvisSettingsRepository) — the
// voice engine and the ViewModel read them from there, so the switches
// here and the engine can never disagree.

private const val SAMPLE_RATE = 16000
private const val RECORD_SECONDS = 2
private const val OWNER_MATCH_THRESHOLD = 0.75f

@Composable
fun JarvisVoiceLabScreen(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    onSendMessage: (String) -> Unit,
    onRunVoiceCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ---- TTS voices (M49) ----
    var ttsReady by remember { mutableStateOf(false) }
    var ttsError by remember { mutableStateOf<String?>(null) }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selectedVoiceName by remember { mutableStateOf<String?>(null) }
    val tts = remember {
        TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            } else {
                ttsError = "Text-to-speech engine failed to start."
            }
        }
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching { tts.stop() }
            runCatching { tts.shutdown() }
        }
    }
    LaunchedEffect(ttsReady) {
        if (!ttsReady) return@LaunchedEffect
        runCatching {
            tts.setLanguage(Locale.US)
            val all = tts.voices?.toList() ?: emptyList()
            val preferred = setOf("bn", "en", "hi")
            voices = all.sortedWith(
                compareByDescending<Voice> { it.locale.language in preferred }
                    .thenBy { it.locale.displayName }
                    .thenBy { it.name }
            )
        }.onFailure { ttsError = "Could not list TTS voices: ${it.message}" }
    }

    // ---- Owner voice (M2) ----
    val ownerVoice = remember { JarvisOwnerVoice(context.applicationContext) }
    var hasOwnerProfile by remember { mutableStateOf(ownerVoice.hasProfile()) }
    var ownerStatus by remember { mutableStateOf<String?>(null) }
    var recordingOwner by remember { mutableStateOf(false) }

    // ---- Dictation (M51) ----
    var dictationText by remember { mutableStateOf("") }
    var dictationStatus by remember { mutableStateOf<String?>(null) }
    val dictateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!heard.isNullOrBlank()) {
                dictationText = if (dictationText.isBlank()) heard else "$dictationText $heard"
                dictationStatus = null
            } else {
                dictationStatus = "Nothing heard — please try again, Sir."
            }
        }
    }

    // ---- Barge-in & clap (M1 / M57) ----
    // Read from the central settings — the voice engine reads the same
    // values, so the switches here drive the real behaviour.

    // ---- On-device LLM (M50) ----
    val llm = remember { JarvisOnDeviceLlm(context.applicationContext) }
    var downloadedModels by remember { mutableStateOf(llm.downloadedModels()) }
    var llmStatus by remember { mutableStateOf(llm.modelStatus()) }
    var downloadProgress by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var downloadingModel by remember { mutableStateOf<String?>(null) }
    fun refreshLlm() {
        downloadedModels = llm.downloadedModels()
        llmStatus = llm.modelStatus()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Voice Lab",
            color = JarvisTextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Voices, owner-voice check, dictation and the on-device model.",
            color = JarvisTextMuted,
            fontSize = 14.sp
        )

        // ================= Voice options (M49) =================
        VoiceLabSection(title = "Voice options") {
            if (ttsError != null) {
                Text(text = ttsError!!, color = JarvisAlertRed, fontSize = 13.sp)
            } else if (!ttsReady) {
                Text(text = "Loading installed voices…", color = JarvisTextMuted, fontSize = 13.sp)
            } else if (voices.isEmpty()) {
                Text(
                    text = "No TTS voices found on this phone.",
                    color = JarvisTextMuted,
                    fontSize = 13.sp
                )
            } else {
                Text(
                    text = "${voices.size} voices installed — Bangla, English and Hindi first. Tap one to select it.",
                    color = JarvisTextMuted,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                voices.forEach { voice ->
                    val selected = voice.name == selectedVoiceName
                    Surface(
                        color = if (selected) JarvisSurfaceElevated else JarvisNavy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching { tts.voice = voice }
                                selectedVoiceName = voice.name
                            }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = voice.name,
                                color = if (selected) JarvisCyan else JarvisTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = "${voice.locale.displayName} • ${voiceQualityLabel(voice.quality)} quality",
                                color = JarvisTextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        runCatching {
                            tts.speak(
                                "Hello Sir, I am Jarvis.",
                                TextToSpeech.QUEUE_FLUSH,
                                null,
                                "jarvis-voice-test"
                            )
                        }
                    },
                    enabled = ttsReady,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan)
                ) {
                    Text(text = "Test", color = JarvisNavy, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            voices = tts.voices?.toList()?.sortedWith(
                                compareByDescending<Voice> { it.locale.language in setOf("bn", "en", "hi") }
                                    .thenBy { it.locale.displayName }
                                    .thenBy { it.name }
                            ) ?: emptyList()
                        }
                    },
                    enabled = ttsReady
                ) {
                    Text(text = "Refresh voices", color = JarvisTextPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            VoiceLabNoteCard(
                title = "ElevenLabs — Otto",
                body = "Needs your ElevenLabs key in Settings → Multi-AI keys."
            )
            Spacer(modifier = Modifier.height(8.dp))
            VoiceLabNoteCard(
                title = "Kokoro / Fish Audio",
                body = "Model/API download required — not bundled yet."
            )
        }

        // ================= Owner voice (M2) =================
        VoiceLabSection(title = "Owner voice") {
            Text(
                text = if (hasOwnerProfile) "Voice profile saved on this phone."
                else "No voice profile yet — enroll to let Jarvis recognise you.",
                color = JarvisTextMuted,
                fontSize = 13.sp
            )
            Text(
                text = "Automatic wake-gating is a follow-up — enrollment + on-demand verification live now.",
                color = JarvisTextMuted,
                fontSize = 13.sp
            )
            if (ownerStatus != null) {
                Text(text = ownerStatus!!, color = JarvisTextPrimary, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        recordingOwner = true
                        ownerStatus = "Listening for $RECORD_SECONDS seconds — please speak, Sir…"
                        scope.launch {
                            val sample = recordSeconds()
                            recordingOwner = false
                            if (sample == null) {
                                ownerStatus = "Microphone recording failed — check the mic permission, Sir."
                            } else if (ownerVoice.enroll(sample)) {
                                hasOwnerProfile = true
                                ownerStatus = "Profile saved."
                            } else {
                                ownerStatus = "Too short — speak longer."
                            }
                        }
                    },
                    enabled = !recordingOwner,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisGold)
                ) {
                    Text(text = "Enroll", color = JarvisNavy, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        recordingOwner = true
                        ownerStatus = "Listening for $RECORD_SECONDS seconds — please speak, Sir…"
                        scope.launch {
                            val sample = recordSeconds()
                            recordingOwner = false
                            if (sample == null) {
                                ownerStatus = "Microphone recording failed — check the mic permission, Sir."
                            } else {
                                val similarity = ownerVoice.verify(sample)
                                ownerStatus = if (similarity < 0f) {
                                    "No voice profile yet — enroll first."
                                } else {
                                    val percent = (similarity * 100).toInt()
                                    if (similarity >= OWNER_MATCH_THRESHOLD) {
                                        "Match — $percent% similar to your voice."
                                    } else {
                                        "No match — $percent% similar to your voice."
                                    }
                                }
                            }
                        }
                    },
                    enabled = !recordingOwner,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan)
                ) {
                    Text(text = "Verify", color = JarvisNavy, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        ownerVoice.clearProfile()
                        hasOwnerProfile = false
                        ownerStatus = "Voice profile cleared."
                    },
                    enabled = hasOwnerProfile && !recordingOwner
                ) {
                    Text(text = "Clear", color = JarvisTextPrimary)
                }
            }
            VoiceLabSwitchRow(
                label = "Owner voice check",
                description = "Check the speaker is you before sensitive actions.",
                checked = uiState.settings.ownerVoiceCheckEnabled,
                onCheckedChange = { settingsRepo.setOwnerVoiceCheckEnabled(it) }
            )
        }

        // ================= Dictation (M51) =================
        VoiceLabSection(title = "Dictation") {
            OutlinedTextField(
                value = dictationText,
                onValueChange = { dictationText = it },
                label = { Text(text = "Dictate or type…", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth()
            )
            if (dictationStatus != null) {
                Text(text = dictationStatus!!, color = JarvisAlertRed, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now, Sir…")
                        }
                        runCatching { dictateLauncher.launch(intent) }
                            .onFailure { dictationStatus = "Speech recognition is not available on this phone." }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan)
                ) {
                    Text(text = "Dictate", color = JarvisNavy, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                            as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("Jarvis dictation", dictationText)
                        )
                        dictationStatus = "Copied to clipboard."
                    },
                    enabled = dictationText.isNotBlank()
                ) {
                    Text(text = "Copy", color = JarvisTextPrimary)
                }
                OutlinedButton(
                    onClick = {
                        if (dictationText.isNotBlank()) {
                            onSendMessage(dictationText)
                            dictationText = ""
                        }
                    },
                    enabled = dictationText.isNotBlank()
                ) {
                    Text(text = "Send to chat", color = JarvisTextPrimary)
                }
            }
        }

        // ================= Barge-in & clap (M1 / M57) =================
        VoiceLabSection(title = "Barge-in & clap") {
            VoiceLabSwitchRow(
                label = "Barge-in",
                description = "Barge-in: Jarvis stops speaking when you start talking.",
                checked = uiState.settings.bargeInEnabled,
                onCheckedChange = { settingsRepo.setBargeInEnabled(it) }
            )
            VoiceLabSwitchRow(
                label = "Clap-to-wake",
                description = "Clap-to-wake: two sharp claps wake Jarvis when wake-word listening is off.",
                checked = uiState.settings.clapToWakeEnabled,
                onCheckedChange = { settingsRepo.setClapToWakeEnabled(it) }
            )
        }

        // ================= On-device LLM (M50) =================
        VoiceLabSection(title = "On-device LLM") {
            Text(
                text = "Download a small model to this phone. There is no on-device inference engine in the app yet, so a downloaded model cannot chat on-device — chat still uses the cloud brain.",
                color = JarvisTextMuted,
                fontSize = 13.sp
            )
            llm.availableModels().forEach { model ->
                val alreadyDownloaded = downloadedModels.any { it.name == model.fileName }
                val progress = downloadProgress[model.name]
                val downloading = downloadingModel == model.name
                Surface(
                    color = JarvisNavy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = model.name, color = JarvisTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "%.1f GB".format(model.sizeGb) +
                                if (alreadyDownloaded) " • Downloaded" else "",
                            color = JarvisTextMuted,
                            fontSize = 12.sp
                        )
                        if (downloading && progress != null) {
                            Text(text = "Downloading… $progress%", color = JarvisCyan, fontSize = 13.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    downloadingModel = model.name
                                    scope.launch {
                                        val ok = runCatching {
                                            llm.downloadModel(model) { percent ->
                                                downloadProgress = downloadProgress + (model.name to percent)
                                            }
                                        }.getOrDefault(false)
                                        downloadingModel = null
                                        downloadProgress = downloadProgress - model.name
                                        llmStatus = if (ok) {
                                            refreshLlm()
                                            llm.modelStatus()
                                        } else {
                                            "Download failed — the model link may be wrong or the network dropped. Nothing was saved."
                                        }
                                    }
                                },
                                enabled = !downloading && !alreadyDownloaded,
                                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan)
                            ) {
                                Text(
                                    text = if (alreadyDownloaded) "Downloaded" else "Download",
                                    color = JarvisNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (alreadyDownloaded) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            llm.deleteModel(model.fileName)
                                            withContext(Dispatchers.Main) { refreshLlm() }
                                        }
                                    }
                                ) {
                                    Text(text = "Delete", color = JarvisTextPrimary)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (downloadedModels.isNotEmpty()) {
                Text(
                    text = "Downloaded: " + downloadedModels.joinToString(", ") { it.name },
                    color = JarvisTextMuted,
                    fontSize = 13.sp
                )
            }
            Text(text = llmStatus, color = JarvisTextPrimary, fontSize = 13.sp)
            OutlinedButton(
                onClick = {
                    onSendMessage("Answer using the cloud brain: on-device model is not ready for chat yet.")
                }
            ) {
                Text(text = "Chat with cloud fallback", color = JarvisTextPrimary)
            }
        }

        Button(
            onClick = onRunVoiceCheck,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold)
        ) {
            Text(text = "Run voice check", color = JarvisNavy, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun VoiceLabSection(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = JarvisSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                color = JarvisGold,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun VoiceLabNoteCard(title: String, body: String) {
    Surface(
        color = JarvisNavy,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = title, color = JarvisTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(text = body, color = JarvisTextMuted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun VoiceLabSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = JarvisTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(text = description, color = JarvisTextMuted, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun voiceQualityLabel(quality: Int): String = when (quality) {
    Voice.QUALITY_VERY_HIGH -> "Very high"
    Voice.QUALITY_HIGH -> "High"
    Voice.QUALITY_NORMAL -> "Normal"
    Voice.QUALITY_LOW -> "Low"
    Voice.QUALITY_VERY_LOW -> "Very low"
    else -> "Unknown"
}

/** Records [RECORD_SECONDS] of 16 kHz mono PCM into a ShortArray, or null on failure. */
private suspend fun recordSeconds(): ShortArray? = withContext(Dispatchers.IO) {
    runCatching {
        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) return@runCatching null
        val totalSamples = SAMPLE_RATE * RECORD_SECONDS
        val bufferBytes = maxOf(minBuffer, totalSamples * 2)
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferBytes
        )
        try {
            if (recorder.state != AudioRecord.STATE_INITIALIZED) return@runCatching null
            recorder.startRecording()
            val samples = ShortArray(totalSamples)
            var filled = 0
            while (filled < totalSamples) {
                val read = recorder.read(samples, filled, totalSamples - filled)
                if (read <= 0) break
                filled += read
            }
            recorder.stop()
            if (filled <= 0) null else samples.copyOf(filled)
        } finally {
            runCatching { recorder.release() }
        }
    }.getOrNull()
}
