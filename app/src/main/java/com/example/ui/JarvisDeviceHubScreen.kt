package com.example.ui

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.CallLog
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.agent.JarvisAgentUiState
import com.example.agent.JarvisBackgroundWork
import com.example.agent.JarvisStatusServer
import com.example.calls.JarvisCallScreeningService
import com.example.settings.JarvisSettingsRepository
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class RecentCall(
    val number: String,
    val dateMillis: Long,
    val durationSec: Long,
    val type: Int
)

private data class UrgentCallItem(val subject: String, val draft: String)

private const val PREFS_AUTOREPLY = "jarvis_call_autoreply"
private const val PREFS_URGENT_CALLS = "jarvis_urgent_calls"
private const val KEY_URGENT_CALLS_JSON = "items"
private const val DEFAULT_AUTOREPLY = "I'm busy right now, Sir will call you back."
private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

/**
 * Slice C — Device Hub (M41–M46, M60, M61, M66–M71).
 *
 * One scrollable screen of honest, working cards: call management, voice
 * uploads, WhatsApp voice messages, Shizuku detection, "say it, build it",
 * the visual hub, the gaming co-pilot, the urgent-call queue, local website
 * hosting + status, PDF-to-Markdown, and telemetry. Anything that needs a
 * capability the phone does not have yet says so in the UI instead of
 * pretending to work.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JarvisDeviceHubScreen(
    uiState: JarvisAgentUiState,
    settingsRepo: JarvisSettingsRepository,
    onSendMessage: (String) -> Unit,
    onSendMessageWithImage: (String, Bitmap) -> Unit,
    onGenerateImage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val callDateFormat = remember {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    }

    // --- shared prefs handles -------------------------------------------------
    val blocklistPrefs = remember {
        context.getSharedPreferences(
            JarvisCallScreeningService.PREFS_BLOCKLIST, Context.MODE_PRIVATE
        )
    }
    val autoreplyPrefs = remember {
        context.getSharedPreferences(PREFS_AUTOREPLY, Context.MODE_PRIVATE)
    }
    val urgentPrefs = remember {
        context.getSharedPreferences(PREFS_URGENT_CALLS, Context.MODE_PRIVATE)
    }

    // --- status server (M70/M60) --------------------------------------------
    val statusServer = remember { JarvisStatusServer(context) }
    var serverRunning by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf("") }
    var serverStatusPreview by remember { mutableStateOf("{}") }
    var sitesRefresh by remember { mutableStateOf(0) }

    fun buildStatusJson(): String {
        return runCatching {
            JSONObject().apply {
                put("online", uiState.isOnline)
                put("processing", uiState.isProcessing)
                put("messages", uiState.messages.size)
                put("tasks", uiState.tasks.size)
                put("reminders", uiState.reminders.size)
            }.toString()
        }.getOrDefault("{}")
    }

    // --- morning briefing toggle (6:00 AM, via the real settings API) --------
    var briefingEnabled by remember {
        mutableStateOf(uiState.settings.morningBriefingEnabled)
    }

    // --- call log (M41) ------------------------------------------------------
    var recentCalls by remember { mutableStateOf<List<RecentCall>>(emptyList()) }
    var callLogState by remember { mutableStateOf("Loading…") }
    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            callLogState = "Call log permission needed"
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val projection = arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.DATE,
                    CallLog.Calls.DURATION,
                    CallLog.Calls.TYPE
                )
                val found = mutableListOf<RecentCall>()
                context.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${CallLog.Calls.DATE} DESC LIMIT 10"
                )?.use { cursor ->
                    val numberIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                    val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                    val durationIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
                    val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                    while (cursor.moveToNext()) {
                        found.add(
                            RecentCall(
                                number = if (numberIdx >= 0) cursor.getString(numberIdx) ?: "" else "",
                                dateMillis = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L,
                                durationSec = if (durationIdx >= 0) cursor.getLong(durationIdx) else 0L,
                                type = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
                            )
                        )
                    }
                }
                found
            }.getOrNull()
        }
        if (loaded == null) {
            callLogState = "Call log permission needed"
        } else {
            recentCalls = loaded
            callLogState = if (loaded.isEmpty()) "No recent calls" else ""
        }
    }

    // --- call management state (M41) -----------------------------------------
    var autoreplyEnabled by remember {
        mutableStateOf(autoreplyPrefs.getBoolean("enabled", false))
    }
    var autoreplyText by remember {
        mutableStateOf(autoreplyPrefs.getString("text", DEFAULT_AUTOREPLY) ?: DEFAULT_AUTOREPLY)
    }
    var dialInput by remember { mutableStateOf("") }
    var dialMessage by remember { mutableStateOf("") }
    var blocklist by remember {
        mutableStateOf(
            blocklistPrefs.getStringSet(
                JarvisCallScreeningService.KEY_NUMBERS, emptySet()
            )?.toList()?.sorted() ?: emptyList()
        )
    }
    var screenUnknown by remember {
        mutableStateOf(
            blocklistPrefs.getBoolean(JarvisCallScreeningService.KEY_SCREEN_UNKNOWN, false)
        )
    }
    var newBlockNumber by remember { mutableStateOf("") }
    val screeningAvailable = remember {
        JarvisCallScreeningService.isScreeningRoleAvailable(context)
    }

    // --- voice uploads state (M42/M67) ---------------------------------------
    var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var pickedMediaMime by remember { mutableStateOf("") }
    var uploadMessage by remember { mutableStateOf("") }
    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedMediaUri = uri
            pickedMediaMime = runCatching {
                context.contentResolver.getType(uri) ?: ""
            }.getOrDefault("")
            uploadMessage = ""
        }
    }

    // --- WhatsApp voice message state (M43) -----------------------------------
    var whatsappText by remember { mutableStateOf("") }
    var whatsappMessage by remember { mutableStateOf("") }
    val dictateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            whatsappText = if (whatsappText.isBlank()) spoken else "$whatsappText $spoken"
        }
    }

    // --- Shizuku state (M44) --------------------------------------------------
    val shizukuInstalled = remember {
        runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0) != null
        }.getOrDefault(false)
    }

    // --- say it, build it (M45) ----------------------------------------------
    var buildDescription by remember { mutableStateOf("") }

    // --- visual hub (M46) -----------------------------------------------------
    var diagramPrompt by remember { mutableStateOf("") }

    // --- gaming co-pilot (M66) ------------------------------------------------
    var gameName by remember { mutableStateOf("") }
    var sessionRunning by remember { mutableStateOf(false) }
    var sessionStartMillis by remember { mutableStateOf(0L) }
    var sessionElapsedSec by remember { mutableStateOf(0L) }
    var tipsUsed by remember { mutableStateOf<List<String>>(emptyList()) }
    var sessionRecap by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(sessionRunning) {
        while (sessionRunning) {
            sessionElapsedSec = (SystemClock.elapsedRealtime() - sessionStartMillis) / 1000L
            delay(1000L)
        }
    }

    // --- urgent-call queue (M69) ----------------------------------------------
    fun loadUrgentCalls(): List<UrgentCallItem> {
        return runCatching {
            val raw = urgentPrefs.getString(KEY_URGENT_CALLS_JSON, "[]") ?: "[]"
            val array = JSONArray(raw)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                UrgentCallItem(
                    subject = obj.optString("subject", ""),
                    draft = obj.optString("draft", "")
                )
            }
        }.getOrDefault(emptyList())
    }
    var urgentCalls by remember { mutableStateOf(loadUrgentCalls()) }
    var urgentSubject by remember { mutableStateOf("") }
    var urgentDraft by remember { mutableStateOf("") }
    var openUrgentCall by remember { mutableStateOf<UrgentCallItem?>(null) }

    fun saveUrgentCalls(items: List<UrgentCallItem>) {
        urgentCalls = items
        runCatching {
            val array = JSONArray()
            items.forEach { item ->
                array.put(JSONObject().apply {
                    put("subject", item.subject)
                    put("draft", item.draft)
                })
            }
            urgentPrefs.edit().putString(KEY_URGENT_CALLS_JSON, array.toString()).apply()
        }
    }

    // Local TTS for the urgent-call "Read aloud" card.
    val urgentTts = remember { TextToSpeech(context) { } }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { urgentTts.stop() }
            runCatching { urgentTts.shutdown() }
        }
    }

    // --- PDF -> Markdown (M71) -------------------------------------------------
    var pdfStatus by remember { mutableStateOf("") }
    val pdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        pdfStatus = "Reading PDF…"
        scope.launch {
            val bitmaps = withContext(Dispatchers.IO) {
                runCatching {
                    val cacheFile = File(context.cacheDir, "jarvis-pdf-page.pdf")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(cacheFile).use { output -> input.copyTo(output) }
                    }
                    val pfd = ParcelFileDescriptor.open(
                        cacheFile, ParcelFileDescriptor.MODE_READ_ONLY
                    )
                    val renderer = PdfRenderer(pfd)
                    try {
                        val pages = minOf(renderer.pageCount, 5)
                        List(pages) { index ->
                            val page = renderer.openPage(index)
                            try {
                                val bitmap = Bitmap.createBitmap(
                                    page.width, page.height, Bitmap.Config.ARGB_8888
                                )
                                page.render(
                                    bitmap, null, null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                                )
                                bitmap
                            } finally {
                                page.close()
                            }
                        }
                    } finally {
                        runCatching { renderer.close() }
                        runCatching { pfd.close() }
                    }
                }.getOrNull()
            }
            if (bitmaps.isNullOrEmpty()) {
                pdfStatus = "Could not read that PDF."
            } else {
                bitmaps.forEach { bitmap ->
                    onSendMessageWithImage("Transcribe this scanned page to Markdown.", bitmap)
                }
                pdfStatus = "Sent ${bitmaps.size} page(s) to Jarvis for Markdown transcription."
            }
        }
    }

    // --- telemetry (M61) -------------------------------------------------------
    val telemetry = remember { loadTelemetry(context) }

    val sitesDir = remember { File(context.filesDir, "sites") }
    val siteFiles = remember(serverRunning, sitesRefresh) {
        runCatching { sitesDir.listFiles()?.sortedBy { it.name } ?: emptyList() }
            .getOrDefault(emptyList())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Device Hub",
            color = JarvisTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (uiState.isOnline) {
                if (uiState.isProcessing) "Online — Jarvis is working…" else "Online"
            } else {
                "Offline — some cards need the network"
            },
            color = if (uiState.isOnline) JarvisEmerald else JarvisTextMuted,
            fontSize = 14.sp
        )

        // Morning briefing, 6:00 AM.
        HubCard(title = "Morning briefing") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily briefing at 6:00 AM",
                    color = JarvisTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = briefingEnabled,
                    onCheckedChange = { enabled ->
                        briefingEnabled = enabled
                        settingsRepo.setMorningBriefingEnabled(enabled)
                        if (enabled) {
                            JarvisBackgroundWork.scheduleDaily(
                                context, 6, 0, "morning_briefing"
                            )
                        } else {
                            JarvisBackgroundWork.cancelDaily(context)
                        }
                    }
                )
            }
            HubNote("Jarvis reads your day at 6:00 AM when this is on.")
        }

        // Call management (M41).
        HubCard(title = "Call management") {
            Text(text = "Recent calls", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
            if (callLogState.isNotBlank()) {
                Text(text = callLogState, color = JarvisTextMuted, fontSize = 14.sp)
            } else {
                recentCalls.forEach { call ->
                    val typeLabel = when (call.type) {
                        CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                        CallLog.Calls.MISSED_TYPE -> "Missed"
                        CallLog.Calls.REJECTED_TYPE -> "Rejected"
                        else -> "Incoming"
                    }
                    Text(
                        text = "$typeLabel  ${call.number}  ·  " +
                            "${callDateFormat.format(Date(call.dateMillis))}  ·  " +
                            "${call.durationSec}s",
                        color = JarvisTextPrimary,
                        fontSize = 14.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Auto-reply to missed calls",
                    color = JarvisTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = autoreplyEnabled,
                    onCheckedChange = { enabled ->
                        autoreplyEnabled = enabled
                        autoreplyPrefs.edit().putBoolean("enabled", enabled).apply()
                    }
                )
            }
            if (autoreplyEnabled) {
                OutlinedTextField(
                    value = autoreplyText,
                    onValueChange = {
                        autoreplyText = it
                        autoreplyPrefs.edit().putString("text", it).apply()
                    },
                    label = { Text("Auto-reply text", color = JarvisTextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = hubTextFieldColors()
                )
            }
            HubNote("SMS auto-reply sends via SMS. WhatsApp auto-reply is not possible without WhatsApp's own support.")
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = dialInput,
                onValueChange = { dialInput = it },
                label = { Text("Name or number to dial", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = hubTextFieldColors()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        val input = dialInput.trim()
                        if (input.isEmpty()) {
                            dialMessage = "Enter a number first."
                            return@Button
                        }
                        if (!input.all { it.isDigit() || it in "+- ()" }) {
                            dialMessage = "Name lookup isn't wired yet — enter a phone number."
                            return@Button
                        }
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CALL_PHONE
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!hasPermission) {
                            dialMessage = "Call permission needed"
                            return@Button
                        }
                        runCatching {
                            val intent = Intent(
                                Intent.ACTION_CALL,
                                Uri.parse("tel:${Uri.encode(input)}")
                            )
                            context.startActivity(intent)
                            dialMessage = "Dialling $input…"
                        }.onFailure { error ->
                            dialMessage = if (error is SecurityException) {
                                "Call permission needed"
                            } else {
                                "Could not place the call."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan, contentColor = Color.Black
                    )
                ) { Text("Dial") }
                Spacer(modifier = Modifier.width(8.dp))
                if (dialMessage.isNotBlank()) {
                    Text(text = dialMessage, color = JarvisTextMuted, fontSize = 14.sp)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Call screening", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
            Text(
                text = if (screeningAvailable) {
                    "Screening service is available on this phone."
                } else {
                    "Call screening is not available on this phone."
                },
                color = JarvisTextMuted,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Screen unknown callers",
                    color = JarvisTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = screenUnknown,
                    onCheckedChange = { enabled ->
                        screenUnknown = enabled
                        blocklistPrefs.edit()
                            .putBoolean(JarvisCallScreeningService.KEY_SCREEN_UNKNOWN, enabled)
                            .apply()
                    }
                )
            }
            OutlinedButton(
                onClick = { JarvisCallScreeningService.openScreeningSettings(context) }
            ) { Text("Open call screening settings", color = JarvisCyan) }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Blocklist", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
            if (blocklist.isEmpty()) {
                Text(text = "No numbers blocked.", color = JarvisTextMuted, fontSize = 14.sp)
            } else {
                blocklist.forEach { number ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = number,
                            color = JarvisTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            val updated = blocklist - number
                            blocklist = updated
                            blocklistPrefs.edit()
                                .putStringSet(
                                    JarvisCallScreeningService.KEY_NUMBERS,
                                    updated.toSet()
                                ).apply()
                        }) { Text("Remove", color = JarvisAlertRed) }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newBlockNumber,
                    onValueChange = { newBlockNumber = it },
                    label = { Text("Block a number", color = JarvisTextMuted) },
                    modifier = Modifier.weight(1f),
                    colors = hubTextFieldColors()
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val number = newBlockNumber.trim()
                        if (number.isNotBlank() && number !in blocklist) {
                            val updated = (blocklist + number).sorted()
                            blocklist = updated
                            blocklistPrefs.edit()
                                .putStringSet(
                                    JarvisCallScreeningService.KEY_NUMBERS,
                                    updated.toSet()
                                ).apply()
                            newBlockNumber = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan, contentColor = Color.Black
                    )
                ) { Text("Add") }
            }
        }

        // Voice uploads (M42/M67).
        HubCard(title = "Voice uploads") {
            Text(
                text = pickedMediaUri?.let { "Picked: ${it.lastPathSegment ?: "media"}" }
                    ?: "Pick a video or image to upload.",
                color = JarvisTextPrimary,
                fontSize = 14.sp
            )
            Row {
                OutlinedButton(onClick = { mediaPicker.launch("video/*") }) {
                    Text("Pick video", color = JarvisCyan)
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = { mediaPicker.launch("image/*") }) {
                    Text("Pick image", color = JarvisCyan)
                }
            }
            Row {
                Button(
                    enabled = pickedMediaUri != null,
                    onClick = {
                        uploadMessage = shareToApp(
                            context, pickedMediaUri, pickedMediaMime,
                            "com.google.android.youtube", "YouTube"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan, contentColor = Color.Black
                    )
                ) { Text("Upload to YouTube") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = pickedMediaUri != null,
                    onClick = {
                        uploadMessage = shareToApp(
                            context, pickedMediaUri, pickedMediaMime,
                            "com.instagram.android", "Instagram"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan, contentColor = Color.Black
                    )
                ) { Text("Upload to Instagram") }
            }
            if (uploadMessage.isNotBlank()) {
                Text(text = uploadMessage, color = JarvisTextMuted, fontSize = 14.sp)
            }
            HubNote("Direct API upload needs a YouTube/Instagram OAuth scope — this opens the app's own upload flow.")
        }

        // WhatsApp voice message (M43).
        HubCard(title = "WhatsApp voice message") {
            OutlinedTextField(
                value = whatsappText,
                onValueChange = { whatsappText = it },
                label = { Text("Message", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = hubTextFieldColors()
            )
            Row {
                OutlinedButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toString())
                    }
                    runCatching { dictateLauncher.launch(intent) }
                        .onFailure { whatsappMessage = "Speech recognition is not available." }
                }) { Text("Dictate", color = JarvisCyan) }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = whatsappText.isNotBlank(),
                    onClick = {
                        whatsappMessage = shareTextToApp(
                            context, whatsappText, "com.whatsapp", "WhatsApp"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan, contentColor = Color.Black
                    )
                ) { Text("Send via WhatsApp") }
            }
            if (whatsappMessage.isNotBlank()) {
                Text(text = whatsappMessage, color = JarvisTextMuted, fontSize = 14.sp)
            }
        }

        // Shizuku (M44).
        HubCard(title = "Shizuku") {
            Text(
                text = if (shizukuInstalled) {
                    "Shizuku is installed on this phone."
                } else {
                    "Shizuku is not installed."
                },
                color = if (shizukuInstalled) JarvisEmerald else JarvisTextMuted,
                fontSize = 14.sp
            )
            Text(
                text = "Setup: install Shizuku from the Play Store, open it, and start it " +
                    "via wireless debugging (or ADB: adb shell sh " +
                    "/storage/emulated/0/Android/data/moe.shizuku.privileged.api/files/start.sh). " +
                    "Then grant Jarvis access inside Shizuku.",
                color = JarvisTextPrimary,
                fontSize = 14.sp
            )
            OutlinedButton(onClick = {
                val launch = context.packageManager
                    .getLaunchIntentForPackage(SHIZUKU_PACKAGE)
                if (launch != null) {
                    runCatching { context.startActivity(launch) }
                } else {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=$SHIZUKU_PACKAGE")
                            )
                        )
                    }.onFailure {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(
                                        "https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE"
                                    )
                                )
                            )
                        }
                    }
                }
            }) { Text("Open Shizuku", color = JarvisCyan) }
            HubNote("Deep control via the Shizuku binder needs the Shizuku API library — detection + guide live now.")
        }

        // Say it, build it (M45).
        HubCard(title = "Say it, build it") {
            OutlinedTextField(
                value = buildDescription,
                onValueChange = { buildDescription = it },
                label = { Text("Describe the app or website…", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = hubTextFieldColors()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("a todo app", "a portfolio website").forEach { example ->
                    OutlinedButton(onClick = { buildDescription = example }) {
                        Text(example, color = JarvisCyan)
                    }
                }
                Button(
                    enabled = buildDescription.isNotBlank(),
                    onClick = {
                        onSendMessage("Build an app/website: ${buildDescription.trim()}")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisGold, contentColor = Color.Black
                    )
                ) { Text("Build") }
            }
        }

        // Visual Hub (M46).
        HubCard(title = "Visual Hub") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Starship blueprint",
                    "Black hole",
                    "Fusion reactor",
                    "Mars mission"
                ).forEach { template ->
                    OutlinedButton(onClick = { diagramPrompt = template }) {
                        Text(template, color = JarvisCyan)
                    }
                }
            }
            OutlinedTextField(
                value = diagramPrompt,
                onValueChange = { diagramPrompt = it },
                label = { Text("Diagram prompt", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = hubTextFieldColors()
            )
            Button(
                enabled = diagramPrompt.isNotBlank(),
                onClick = {
                    onGenerateImage(
                        "Detailed labelled diagram: ${diagramPrompt.trim()}, " +
                            "blueprint style, annotations"
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisGold, contentColor = Color.Black
                )
            ) { Text("Generate diagram") }
        }

        // Gaming co-pilot (M66).
        HubCard(title = "Gaming co-pilot") {
            OutlinedTextField(
                value = gameName,
                onValueChange = { gameName = it },
                label = { Text("Game name", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = hubTextFieldColors()
            )
            Text(
                text = "Session: ${formatElapsed(sessionElapsedSec)}",
                color = JarvisTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Row {
                Button(
                    enabled = !sessionRunning,
                    onClick = {
                        sessionStartMillis = SystemClock.elapsedRealtime()
                        sessionElapsedSec = 0L
                        tipsUsed = emptyList()
                        sessionRecap = null
                        sessionRunning = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisEmerald, contentColor = Color.Black
                    )
                ) { Text("Start session") }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    enabled = sessionRunning,
                    onClick = { sessionRunning = false }
                ) { Text("Stop", color = JarvisCyan) }
            }
            Text(text = "Voice tips", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Push now", "Check the flank", "Reload and hold").forEach { tip ->
                    OutlinedButton(onClick = { tipsUsed = tipsUsed + tip }) {
                        Text(tip, color = JarvisCyan)
                    }
                }
            }
            if (tipsUsed.isNotEmpty()) {
                Text(
                    text = "Tips used: ${tipsUsed.joinToString(", ")}",
                    color = JarvisTextMuted,
                    fontSize = 14.sp
                )
            }
            OutlinedButton(
                enabled = sessionElapsedSec > 0L || tipsUsed.isNotEmpty(),
                onClick = {
                    sessionRunning = false
                    val game = gameName.trim().ifBlank { "your game" }
                    sessionRecap = "Session recap — $game: ${formatElapsed(sessionElapsedSec)} played. " +
                        if (tipsUsed.isEmpty()) "No voice tips used."
                        else "Tips used (${tipsUsed.size}): ${tipsUsed.joinToString(", ")}."
                }
            ) { Text("End session & recap", color = JarvisCyan) }
            sessionRecap?.let { recap ->
                Text(text = recap, color = JarvisTextPrimary, fontSize = 14.sp)
            }
            HubNote("Screen-vision coaching needs screen capture (next update).")
        }

        // Urgent-call queue (M69).
        HubCard(title = "Urgent-call queue") {
            OutlinedTextField(
                value = urgentSubject,
                onValueChange = { urgentSubject = it },
                label = { Text("Subject", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = hubTextFieldColors()
            )
            OutlinedTextField(
                value = urgentDraft,
                onValueChange = { urgentDraft = it },
                label = { Text("Draft reply", color = JarvisTextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = hubTextFieldColors()
            )
            Button(
                enabled = urgentSubject.isNotBlank() && urgentDraft.isNotBlank(),
                onClick = {
                    saveUrgentCalls(
                        urgentCalls + UrgentCallItem(
                            subject = urgentSubject.trim(),
                            draft = urgentDraft.trim()
                        )
                    )
                    urgentSubject = ""
                    urgentDraft = ""
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisCyan, contentColor = Color.Black
                )
            ) { Text("Add to queue") }
            if (urgentCalls.isEmpty()) {
                Text(text = "Queue is empty.", color = JarvisTextMuted, fontSize = 14.sp)
            } else {
                urgentCalls.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.subject,
                            color = JarvisTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { openUrgentCall = item }) {
                            Text("Call me about this", color = JarvisCyan)
                        }
                        TextButton(onClick = {
                            saveUrgentCalls(urgentCalls - item)
                            if (openUrgentCall == item) openUrgentCall = null
                        }) { Text("Delete", color = JarvisAlertRed) }
                    }
                }
            }
            HubNote("Real phone calls need a paid telephony service — in-app voice call works now.")
            openUrgentCall?.let { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JarvisGold)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = item.subject,
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = item.draft, color = JarvisTextPrimary, fontSize = 14.sp)
                        Row {
                            Button(
                                onClick = {
                                    runCatching {
                                        urgentTts.setLanguage(Locale.US)
                                        urgentTts.speak(
                                            item.draft,
                                            TextToSpeech.QUEUE_FLUSH,
                                            null,
                                            "urgent-call"
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JarvisGold, contentColor = Color.Black
                                )
                            ) { Text("Read aloud") }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(onClick = { openUrgentCall = null }) {
                                Text("Dismiss", color = JarvisCyan)
                            }
                        }
                    }
                }
            }
        }

        // Host a website + status display (M70/M60).
        HubCard(title = "Host a website") {
            Text(
                text = if (serverRunning) "Running at $serverUrl" else "Server stopped.",
                color = if (serverRunning) JarvisEmerald else JarvisTextMuted,
                fontSize = 14.sp
            )
            Row {
                Button(
                    enabled = !serverRunning,
                    onClick = {
                        statusServer.statusJsonProvider = { buildStatusJson() }
                        serverRunning = statusServer.start(8765)
                        if (serverRunning) {
                            serverUrl = statusServer.url()
                            serverStatusPreview = buildStatusJson()
                            sitesRefresh++
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisEmerald, contentColor = Color.Black
                    )
                ) { Text("Start server") }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    enabled = serverRunning,
                    onClick = {
                        statusServer.stop()
                        serverRunning = false
                        sitesRefresh++
                    }
                ) { Text("Stop", color = JarvisCyan) }
            }
            Text(
                text = "Live status JSON: $serverStatusPreview",
                color = JarvisTextPrimary,
                fontSize = 14.sp
            )
            Text(text = "Published sites", color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
            if (siteFiles.isEmpty()) {
                Text(text = "No site published yet.", color = JarvisTextMuted, fontSize = 14.sp)
            } else {
                siteFiles.forEach { file ->
                    Text(text = file.name, color = JarvisTextPrimary, fontSize = 14.sp)
                }
            }
            HubNote("Public URL needs a Cloudflare tunnel (next update) — local-network URL works now.")
        }

        // PDF -> Markdown (M71).
        HubCard(title = "PDF to Markdown") {
            Text(
                text = "Pick a PDF — Jarvis transcribes up to 5 pages to Markdown.",
                color = JarvisTextPrimary,
                fontSize = 14.sp
            )
            OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                Text("Pick a PDF", color = JarvisCyan)
            }
            if (pdfStatus.isNotBlank()) {
                Text(text = pdfStatus, color = JarvisTextMuted, fontSize = 14.sp)
            }
            HubNote("OCR runs through Gemini vision — needs your Gemini key.")
        }

        // Telemetry (M61).
        HubCard(title = "Telemetry") {
            Text(text = "Memory: ${telemetry.memory}", color = JarvisTextPrimary, fontSize = 14.sp)
            Text(text = "Uptime: ${telemetry.uptime}", color = JarvisTextPrimary, fontSize = 14.sp)
            Text(text = "CPU: ${telemetry.cpu}", color = JarvisTextPrimary, fontSize = 14.sp)
            Text(
                text = "Last AI response time: —",
                color = JarvisTextPrimary,
                fontSize = 14.sp
            )
            HubNote("Last AI response time is not measured yet — shown honestly as “—”.")
        }
    }
}

@Composable
private fun HubCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, JarvisBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = JarvisCyan,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun HubNote(text: String) {
    Text(text = text, color = JarvisTextMuted, fontSize = 13.sp)
}

@Composable
private fun hubTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = JarvisTextPrimary,
    unfocusedTextColor = JarvisTextPrimary,
    focusedBorderColor = JarvisCyan,
    unfocusedBorderColor = JarvisBorder,
    cursorColor = JarvisCyan
)

private fun formatElapsed(totalSeconds: Long): String {
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

private fun formatUptime(millis: Long): String {
    val totalSeconds = millis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

private data class TelemetryData(val memory: String, val uptime: String, val cpu: String)

private fun loadTelemetry(context: Context): TelemetryData {
    val memory = runCatching {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        val availMb = info.availMem / (1024L * 1024L)
        val totalMb = info.totalMem / (1024L * 1024L)
        "$availMb MB free / $totalMb MB total"
    }.getOrDefault("—")
    val uptime = formatUptime(SystemClock.elapsedRealtime())
    val cpu = runCatching {
        val line = File("/proc/stat").bufferedReader().readLine() ?: return@runCatching "—"
        val parts = line.trim().split("\\s+".toRegex())
        if (parts.size < 5 || parts[0] != "cpu") return@runCatching "—"
        val values = parts.drop(1).mapNotNull { it.toLongOrNull() }
        if (values.isEmpty()) return@runCatching "—"
        val total = values.sum()
        if (total <= 0L) return@runCatching "—"
        val idle = values.getOrNull(3) ?: 0L
        val usedPercent = 100.0 * (total - idle).toDouble() / total.toDouble()
        "%.1f%% (best effort)".format(usedPercent)
    }.getOrDefault("—")
    return TelemetryData(memory = memory, uptime = uptime, cpu = cpu)
}

/** Shares a picked file with one app by package name; returns a status line. */
private fun shareToApp(
    context: Context,
    uri: Uri?,
    mimeType: String,
    packageName: String,
    appLabel: String
): String {
    if (uri == null) return "Pick a file first."
    return runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            setPackage(packageName)
            type = mimeType.ifBlank { "video/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Shared from Jarvis")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        "Opening $appLabel's upload flow…"
    }.getOrElse {
        "$appLabel is not installed."
    }
}

/** Shares plain text with one app by package name; returns a status line. */
private fun shareTextToApp(
    context: Context,
    text: String,
    packageName: String,
    appLabel: String
): String {
    return runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            setPackage(packageName)
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(intent)
        "Opening $appLabel…"
    }.getOrElse {
        "$appLabel is not installed."
    }
}
