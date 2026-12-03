package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.agent.JarvisAgentUiState
import com.example.agent.JarvisObjExporter
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import kotlin.math.roundToInt

private const val FOOD_LOG_PREFS = "jarvis_food_log"
private const val FOOD_LOG_KEY = "entries"

/** Decode a picked image off the main thread. Null when the uri cannot be read. */
private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source)
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
}.getOrNull()

private data class FoodEntry(val name: String, val kcal: Int, val at: Long)

private fun loadFoodEntries(context: Context): List<FoodEntry> {
    val raw = context.getSharedPreferences(FOOD_LOG_PREFS, Context.MODE_PRIVATE)
        .getString(FOOD_LOG_KEY, null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            FoodEntry(
                name = obj.optString("name"),
                kcal = obj.optInt("kcal"),
                at = obj.optLong("at")
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveFoodEntries(context: Context, entries: List<FoodEntry>) {
    val arr = JSONArray()
    for (entry in entries) {
        arr.put(
            JSONObject().apply {
                put("name", entry.name)
                put("kcal", entry.kcal)
                put("at", entry.at)
            }
        )
    }
    context.getSharedPreferences(FOOD_LOG_PREFS, Context.MODE_PRIVATE)
        .edit().putString(FOOD_LOG_KEY, arr.toString()).apply()
}

private fun isToday(millis: Long): Boolean {
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    val now = Calendar.getInstance()
    return then.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
}

/**
 * Vision Hub — point-at-stuff markers (M11), identify + recommend (M12),
 * food calories (M13), screen vision (M14) and the 3D floor-plan exporter (M47).
 */
@Composable
fun JarvisVisionHubScreen(
    uiState: JarvisAgentUiState,
    onSendMessage: (String) -> Unit,
    onSendMessageWithImage: (String, Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Vision Hub",
            color = JarvisTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        if (uiState.isProcessing) {
            Text(
                text = "Jarvis is working on your last request…",
                color = JarvisCyan,
                fontSize = 13.sp
            )
        }

        PointAtStuffCard(onSendMessageWithImage = onSendMessageWithImage)

        IdentifyRecommendCard(
            context = context,
            scope = scope,
            onSendMessageWithImage = onSendMessageWithImage
        )

        FoodCaloriesCard(context = context, onSendMessageWithImage = onSendMessageWithImage)

        ScreenVisionCard(
            context = context,
            scope = scope,
            onSendMessageWithImage = onSendMessageWithImage
        )

        FloorPlanCard(context = context)
    }
}

@Composable
private fun HubCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = JarvisSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = JarvisTextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun HubNote(text: String) {
    Text(
        text = text,
        color = JarvisTextMuted,
        fontSize = 12.sp
    )
}

/** One image picker: returns the picked bitmap state and a launch lambda. */
@Composable
private fun rememberImagePicker(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onPicked: (Bitmap?) -> Unit
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(context, uri) }
                onPicked(bitmap)
            }
        }
    }
    return { launcher.launch("image/*") }
}

// ---------------------------------------------------------------- M11: Point at stuff

@Composable
private fun PointAtStuffCard(
    onSendMessageWithImage: (String, Bitmap) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var markers by remember { mutableStateOf<List<Pair<Offset, String>>>(emptyList()) }
    var selectedIndex by remember { mutableIntStateOf(-1) }
    val pickImage = rememberImagePicker(context, scope) { picked ->
        bitmap = picked
        markers = emptyList()
        selectedIndex = -1
    }

    HubCard(title = "Point at stuff") {
        OutlinedButton(onClick = pickImage) {
            Text(if (bitmap == null) "Pick an image" else "Pick a different image")
        }
        Spacer(modifier = Modifier.height(12.dp))
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(JarvisSurfaceElevated)
                    .pointerInput(markers) {
                        detectTapGestures { tapOffset ->
                            // Tap near an existing marker selects it; otherwise add a new one.
                            val hitRadiusPx = 48.dp.toPx()
                            val hit = markers.indexOfFirst { (point, _) ->
                                (point - tapOffset).getDistance() <= hitRadiusPx
                            }
                            if (hit >= 0) {
                                selectedIndex = hit
                            } else {
                                markers = markers + (tapOffset to "Object ${markers.size + 1}")
                                selectedIndex = markers.size
                            }
                        }
                    }
            ) {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = "Image to mark",
                    modifier = Modifier.fillMaxSize()
                )
                markers.forEachIndexed { index, (point, _) ->
                    val selected = index == selectedIndex
                    val markerSize = if (selected) 34.dp else 28.dp
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (point.x - markerSize.toPx() / 2).roundToInt(),
                                    (point.y - markerSize.toPx() / 2).roundToInt()
                                )
                            }
                            .size(markerSize)
                            .background(JarvisGold, CircleShape)
                            .then(
                                if (selected) Modifier.border(2.dp, JarvisCyan, CircleShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            color = JarvisNavy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onSendMessageWithImage(
                            "Label each numbered marked object in this image briefly, one line per number.",
                            currentBitmap
                        )
                    },
                    enabled = markers.isNotEmpty()
                ) { Text("Label with Jarvis") }
                OutlinedButton(
                    onClick = {
                        val kept = if (selectedIndex in markers.indices) {
                            listOf(markers[selectedIndex])
                        } else {
                            emptyList()
                        }
                        markers = kept
                        selectedIndex = if (kept.isEmpty()) -1 else 0
                    },
                    enabled = selectedIndex in markers.indices && markers.size > 1
                ) { Text("Clear others") }
                TextButton(
                    onClick = { markers = emptyList(); selectedIndex = -1 },
                    enabled = markers.isNotEmpty()
                ) { Text("Clear all") }
            }
            if (markers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${markers.size} marker(s) placed" +
                        if (selectedIndex in markers.indices) " — #${selectedIndex + 1} selected" else "",
                    color = JarvisTextMuted,
                    fontSize = 12.sp
                )
            }
        } else {
            HubNote("Pick a photo, then tap on it to drop numbered markers.")
        }
        Spacer(modifier = Modifier.height(8.dp))
        HubNote("Markers are placed by tapping — on-device object detection needs an ML model (next update).")
    }
}

// ------------------------------------------------------- M12: Identify + recommend

@Composable
private fun IdentifyRecommendCard(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onSendMessageWithImage: (String, Bitmap) -> Unit
) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    val pickImage = rememberImagePicker(context, scope) { picked -> bitmap = picked }

    HubCard(title = "Identify + recommend") {
        OutlinedButton(onClick = pickImage) {
            Text(if (bitmap == null) "Pick an image" else "Pick a different image")
        }
        Spacer(modifier = Modifier.height(12.dp))
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Image to identify",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(JarvisSurfaceElevated)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    onSendMessageWithImage(
                        "What is this? Find its specs, compare with alternatives, " +
                            "and recommend the best option. Never invent prices.",
                        currentBitmap
                    )
                }
            ) { Text("What is this?") }
        } else {
            HubNote("Pick a photo of a product or thing and Jarvis will identify it, compare alternatives and recommend the best option.")
        }
    }
}

// ------------------------------------------------------------ M13: Food calories

@Composable
private fun FoodCaloriesCard(
    context: Context,
    onSendMessageWithImage: (String, Bitmap) -> Unit
) {
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    val pickImage = rememberImagePicker(context, scope) { picked -> bitmap = picked }

    var foodName by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }
    var logVersion by remember { mutableIntStateOf(0) }
    val entries = remember(logVersion) { loadFoodEntries(context) }
    val todayEntries = remember(entries) { entries.filter { isToday(it.at) } }
    val todayTotal = todayEntries.sumOf { it.kcal }

    HubCard(title = "Food calories") {
        OutlinedButton(onClick = pickImage) {
            Text(if (bitmap == null) "Pick a food photo" else "Pick a different food photo")
        }
        Spacer(modifier = Modifier.height(12.dp))
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Food photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(JarvisSurfaceElevated)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    onSendMessageWithImage(
                        "Identify this food and estimate calories (approximate) and macros.",
                        currentBitmap
                    )
                }
            ) { Text("Identify food") }
            Spacer(modifier = Modifier.height(12.dp))
        } else {
            HubNote("Pick a food photo and Jarvis will identify it and estimate calories.")
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
            text = "Add to today's log",
            color = JarvisTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = foodName,
            onValueChange = { foodName = it },
            label = { Text("Food name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = kcalText,
            onValueChange = { kcalText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Calories (kcal)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val kcal = kcalText.toIntOrNull() ?: return@Button
                val name = foodName.trim().ifEmpty { "Food" }
                saveFoodEntries(
                    context,
                    entries + FoodEntry(name = name, kcal = kcal, at = System.currentTimeMillis())
                )
                foodName = ""
                kcalText = ""
                logVersion++
            },
            enabled = foodName.isNotBlank() && kcalText.toIntOrNull() != null
        ) { Text("Add") }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Today's log — total $todayTotal kcal, আনুমানিক (approximate)",
            color = JarvisTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        if (todayEntries.isEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            HubNote("Nothing logged today yet.")
        } else {
            Spacer(modifier = Modifier.height(4.dp))
            for (entry in todayEntries) {
                Text(
                    text = "${entry.name} — ${entry.kcal} kcal, আনুমানিক (approximate)",
                    color = JarvisTextMuted,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// ------------------------------------------------------------ M14: Screen vision

@Composable
private fun ScreenVisionCard(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onSendMessageWithImage: (String, Bitmap) -> Unit
) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    val pickImage = rememberImagePicker(context, scope) { picked -> bitmap = picked }

    HubCard(title = "Screen vision") {
        OutlinedButton(onClick = pickImage) {
            Text(if (bitmap == null) "Pick a screenshot" else "Pick a different screenshot")
        }
        Spacer(modifier = Modifier.height(12.dp))
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Screenshot to explain",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(JarvisSurfaceElevated)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    onSendMessageWithImage(
                        "Explain what is on this screen in exactly 2 short sentences.",
                        currentBitmap
                    )
                }
            ) { Text("Explain this screen") }
            Spacer(modifier = Modifier.height(8.dp))
        }
        HubNote("Take a screenshot first, then pick it here — in-app capture comes next.")
    }
}

// ----------------------------------------------------------- M47: 3D floor plan

@Composable
private fun FloorPlanCard(context: Context) {
    var roomName by remember { mutableStateOf("") }
    var widthText by remember { mutableStateOf("") }
    var depthText by remember { mutableStateOf("") }
    var rooms by remember { mutableStateOf<List<JarvisObjExporter.RoomRect>>(emptyList()) }
    var objPreview by remember { mutableStateOf<String?>(null) }
    var shareStatus by remember { mutableStateOf<String?>(null) }

    HubCard(title = "3D floor plan") {
        OutlinedTextField(
            value = roomName,
            onValueChange = { roomName = it },
            label = { Text("Room name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = widthText,
                onValueChange = { widthText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Width (m)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = depthText,
                onValueChange = { depthText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Depth (m)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val width = widthText.toFloatOrNull() ?: return@Button
                val depth = depthText.toFloatOrNull() ?: return@Button
                if (width <= 0f || depth <= 0f) return@Button
                val x = rooms.sumOf { it.width.toDouble() }.toFloat()
                rooms = rooms + JarvisObjExporter.RoomRect(
                    name = roomName.trim().ifEmpty { "Room ${rooms.size + 1}" },
                    x = x,
                    z = 0f,
                    width = width,
                    depth = depth
                )
                roomName = ""
                widthText = ""
                depthText = ""
            },
            enabled = roomName.isNotBlank() &&
                (widthText.toFloatOrNull() ?: 0f) > 0f &&
                (depthText.toFloatOrNull() ?: 0f) > 0f
        ) { Text("Add room") }

        Spacer(modifier = Modifier.height(12.dp))
        if (rooms.isEmpty()) {
            HubNote("No rooms yet — add one above. Rooms are placed side by side along the plan.")
        } else {
            for ((index, room) in rooms.withIndex()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${room.name} — ${room.width} m × ${room.depth} m",
                        color = JarvisTextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { rooms = rooms.filterIndexed { i, _ -> i != index } }) {
                        Text("Delete")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val objText = JarvisObjExporter.roomsToObj(rooms)
                objPreview = objText.lines().take(20).joinToString("\n")
                shareStatus = runCatching {
                    val dir = File(context.filesDir, "jarvis_3d").apply { mkdirs() }
                    val file = File(dir, "plan.obj").apply { writeText(objText) }
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Share plan.obj"))
                    "Saved plan.obj — share sheet opened."
                }.getOrElse {
                    runCatching {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, objText)
                        }
                        context.startActivity(Intent.createChooser(send, "Share plan.obj (text)"))
                        "File share failed — shared the OBJ text instead."
                    }.getOrElse { "Could not share the OBJ file." }
                }
            },
            enabled = rooms.isNotEmpty()
        ) { Text("Generate .OBJ") }

        shareStatus?.let { status ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = status, color = JarvisCyan, fontSize = 12.sp)
        }
        objPreview?.let { preview ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = preview,
                color = JarvisTextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JarvisSurfaceElevated, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        HubNote("Open the .OBJ in any 3D viewer.")
    }
}
