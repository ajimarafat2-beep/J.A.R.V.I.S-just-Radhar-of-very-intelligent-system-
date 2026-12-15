package com.example.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.avatar.JarvisAvatarState
import com.example.avatar.RobotHeadShape
import com.example.bluetooth.BondStatus
import com.example.bluetooth.ConnectionStatus
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBrightCyan
import com.example.ui.theme.JarvisCrimsonAlarm
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDim
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldDim
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.wearable.WatchFacePreset
import com.example.wearable.WatchTab
import com.example.wearable.WearableDeviceUiItem
import com.example.wearable.WearableHubState
import com.example.wearable.WorkoutType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisWatchHubScreen(
    state: WearableHubState,
    avatarState: JarvisAvatarState = JarvisAvatarState.IDLE,
    robotShape: RobotHeadShape = RobotHeadShape.CIRCLE,
    onSelectTab: (WatchTab) -> Unit,
    onRequestBluetoothPermissions: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onPairDevice: (String) -> Unit,
    onConnectDevice: (String) -> Unit,
    onDisconnectDevice: (String) -> Unit,
    onSyncNow: () -> Unit,
    onFindWatch: () -> Unit,
    onStartWorkout: (WorkoutType) -> Unit,
    onStopWorkout: () -> Unit,
    onSelectWatchFace: (WatchFacePreset) -> Unit,
    onToggleAlertSetting: (String) -> Unit,
    onRemoteCameraShutter: () -> Unit,
    onRemoteMusicPlayPause: () -> Unit,
    onRemoteMusicNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val navTabs = remember {
        listOf(
            GlassyNavTabItem("Vitals", Icons.Filled.Favorite, "watch_tab_vitals"),
            GlassyNavTabItem("Brands", Icons.Filled.Bluetooth, "watch_tab_devices"),
            GlassyNavTabItem("Workout", Icons.Filled.DirectionsRun, "watch_tab_workouts"),
            GlassyNavTabItem("Dials", Icons.Filled.Palette, "watch_tab_faces"),
            GlassyNavTabItem("Alerts", Icons.Filled.NotificationsActive, "watch_tab_controls")
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
            .testTag("watch_hub_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Obsidian Header Card
        item {
            WatchHubHeaderCard(
                state = state,
                avatarState = avatarState,
                robotShape = robotShape,
                onSyncNow = onSyncNow,
                onFindWatch = onFindWatch,
                modifier = Modifier.widthIn(max = 760.dp)
            )
        }

        // Glassy 5-Tab Bar
        item {
            GlassyNavTabBar(
                items = navTabs,
                selectedIndex = state.selectedTab.ordinal,
                onSelect = { idx -> onSelectTab(WatchTab.entries[idx]) },
                accentColor = JarvisEmerald,
                modifier = Modifier.widthIn(max = 760.dp)
            )
        }

        state.statusFeedback?.let { feedback ->
            item {
                Surface(
                    color = JarvisEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, JarvisEmerald.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .testTag("watch_feedback_banner")
                ) {
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        when (state.selectedTab) {
            WatchTab.VITALS -> {
                item {
                    VitalsDashboardSection(
                        state = state,
                        onOpenDevices = { onSelectTab(WatchTab.DEVICES) },
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }

            WatchTab.DEVICES -> {
                item {
                    BrandsConnectHeaderSection(
                        state = state,
                        onRequestPermissions = onRequestBluetoothPermissions,
                        onEnableBluetooth = {
                            runCatching { context.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                        },
                        onOpenBtSettings = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                        },
                        onStartScan = onStartScan,
                        onStopScan = onStopScan,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
                if (state.discoveredDevices.isEmpty()) {
                    item {
                        EmptyWearablesCard(
                            isScanning = state.isScanning,
                            hasPermissions = state.hasBluetoothPermissions,
                            onStartScan = onStartScan,
                            modifier = Modifier.widthIn(max = 760.dp)
                        )
                    }
                } else {
                    items(state.discoveredDevices, key = { it.address }) { dev ->
                        WearableDeviceRowCard(
                            item = dev,
                            onPair = { onPairDevice(dev.address) },
                            onConnect = { onConnectDevice(dev.address) },
                            onDisconnect = { onDisconnectDevice(dev.address) },
                            modifier = Modifier.widthIn(max = 760.dp)
                        )
                    }
                }
            }

            WatchTab.WORKOUTS -> {
                item {
                    WorkoutsSection(
                        state = state,
                        onStartWorkout = onStartWorkout,
                        onStopWorkout = onStopWorkout,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }

            WatchTab.FACES -> {
                item {
                    WatchFacesSection(
                        state = state,
                        onSelectWatchFace = onSelectWatchFace,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }

            WatchTab.CONTROLS -> {
                item {
                    AlertsAndRemoteSection(
                        state = state,
                        onToggleAlert = onToggleAlertSetting,
                        onRemoteCameraShutter = onRemoteCameraShutter,
                        onRemoteMusicPlayPause = onRemoteMusicPlayPause,
                        onRemoteMusicNext = onRemoteMusicNext,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchHubHeaderCard(
    state: WearableHubState,
    avatarState: JarvisAvatarState,
    robotShape: RobotHeadShape,
    onSyncNow: () -> Unit,
    onFindWatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val connected = state.connectedWearable
    val batteryText = state.vitals.batteryPercent?.let { "$it%" }
        ?: if (connected != null) "Linked" else "Standby"
    val stateAccent = avatarAccentForState(avatarState)

    Card(
        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
        border = BorderStroke(
            1.dp,
            if (connected != null) JarvisEmerald.copy(alpha = 0.55f) else JarvisBorder
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = JarvisNavy,
                    border = BorderStroke(1.dp, JarvisBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        JarvisWearableStateRobotIcon(
                            state = avatarState,
                            shape = robotShape,
                            size = 34.dp
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = connected?.name ?: stringResource(R.string.watch_hub_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (connected != null) {
                            "${connected.brandHint} • ${connected.protocolHint}"
                        } else {
                            stringResource(R.string.watch_hub_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (connected != null) JarvisEmerald else JarvisTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = if (connected != null) JarvisEmerald.copy(alpha = 0.15f) else JarvisSurfaceElevated,
                    border = BorderStroke(1.dp, if (connected != null) JarvisEmerald.copy(alpha = 0.6f) else JarvisBorder),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BatteryChargingFull,
                            contentDescription = "Wearable battery",
                            tint = if (connected != null) JarvisEmerald else JarvisTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = batteryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (connected != null) JarvisEmerald else JarvisTextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Live 60fps ECG Pulse Trace
            LivePulseWaveStrip(
                active = state.vitals.liveBleStreaming || state.activeWorkout != null,
                accentColor = if (state.vitals.heartRateBpm != null) JarvisCrimsonAlarm else JarvisEmerald
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSyncNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisBrightCyan,
                        contentColor = JarvisNavy
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("watch_sync_now_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.watch_sync_now), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onFindWatch,
                    border = BorderStroke(1.dp, JarvisGold.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("watch_find_button")
                ) {
                    Icon(Icons.Filled.Vibration, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.watch_find_device), color = JarvisGold, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LivePulseWaveStrip(
    active: Boolean,
    accentColor: Color
) {
    val transition = rememberInfiniteTransition(label = "ecg_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 1600 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ecg_phase"
    )

    val trackColor = JarvisSurfaceElevated
    val gridColor = JarvisBorder.copy(alpha = 0.45f)
    val waveColor = if (active) accentColor else JarvisCyanDim.copy(alpha = 0.65f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(trackColor)
            .drawWithCache {
                val path = Path()
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                onDrawBehind {
                    val midY = size.height / 2f
                    drawLine(gridColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)
                    path.reset()
                    val steps = 48
                    val dx = size.width / steps
                    val spikeX = phase * size.width
                    for (i in 0..steps) {
                        val x = i * dx
                        val dist = kotlin.math.abs(x - spikeX)
                        val env = (1f - (dist / (size.width * 0.14f))).coerceIn(0f, 1f)
                        val wave = if (env > 0f) {
                            val amp = if (active) 0.44f else 0.22f
                            sin((x - spikeX) * 0.16f) * size.height * amp * env
                        } else 0f
                        val y = midY - wave
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = waveColor,
                        style = stroke
                    )
                }
            }
    )
}

@Composable
private fun VitalsDashboardSection(
    state: WearableHubState,
    onOpenDevices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val v = state.vitals
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VitalKpiCard(
                title = "Heart Rate",
                value = v.heartRateBpm?.toString() ?: "--",
                unit = "BPM",
                subtitle = if (v.hrMinBpm != null && v.hrMaxBpm != null) {
                    "Range ${v.hrMinBpm}–${v.hrMaxBpm} BPM"
                } else if (state.connectedWearable != null) {
                    "BLE 0x180D listening"
                } else {
                    "Connect BLE watch"
                },
                icon = Icons.Filled.Favorite,
                accent = JarvisCrimsonAlarm,
                modifier = Modifier.weight(1f)
            )
            VitalKpiCard(
                title = "SpO2 Oxygen",
                value = v.spo2Percent?.toString() ?: "--",
                unit = "%",
                subtitle = if (v.spo2Percent != null) "Blood O2 saturation" else "PLX GATT 0x1822",
                icon = Icons.Filled.WaterDrop,
                accent = JarvisBrightCyan,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VitalKpiCard(
                title = "Daily Steps",
                value = v.stepsToday.toString(),
                unit = "",
                subtitle = "Goal ${v.stepGoal} • ${String.format(Locale.US, "%.2f", v.distanceKm)} km",
                icon = Icons.Filled.DirectionsWalk,
                accent = JarvisEmerald,
                modifier = Modifier.weight(1f)
            )
            VitalKpiCard(
                title = "Sleep & Readiness",
                value = v.sleepScore?.toString() ?: "--",
                unit = if (v.sleepScore != null) "/100" else "",
                subtitle = if (v.manufacturerName != null) {
                    "HW: ${v.manufacturerName}"
                } else {
                    "Duration: ${v.sleepDurationLabel}"
                },
                icon = Icons.Filled.NightsStay,
                accent = JarvisCyan,
                modifier = Modifier.weight(1f)
            )
        }

        // Daily Goal Progress & JARVIS AI Health Insight
        Card(
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            border = BorderStroke(1.dp, JarvisBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Daily Activity Goal (${v.stepPercent}%)",
                            style = MaterialTheme.typography.titleSmall,
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "${v.caloriesKcal} kcal",
                        style = MaterialTheme.typography.labelLarge,
                        color = JarvisGold,
                        fontWeight = FontWeight.Bold
                    )
                }

                LinearProgressIndicator(
                    progress = { v.stepProgress },
                    color = JarvisEmerald,
                    trackColor = JarvisSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Surface(
                    color = JarvisSurfaceElevated,
                    border = BorderStroke(1.dp, JarvisBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val remainingSteps = (v.stepGoal - v.stepsToday).coerceAtLeast(0)
                    val insight = when {
                        state.connectedWearable == null ->
                            "JARVIS Health Bridge: Pair or connect any HONOR, Xiaomi, Samsung, Amazfit, WearOS, boAt, Noise, or Garmin BLE device in the Brands tab to stream live Heart Rate & Battery."
                        v.heartRateBpm != null ->
                            "JARVIS AI Health Insight: Live HR ${v.heartRateBpm} BPM from ${state.connectedWearable.name}. $remainingSteps steps remaining to reach your ${v.stepGoal} daily target."
                        else ->
                            "JARVIS Health Bridge: ${state.connectedWearable.name} connected. Tap Sync Now to refresh battery/GATT services, or start a Workout to track live calories & cadence."
                    }
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = insight,
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextPrimary
                        )
                        if (state.connectedWearable == null) {
                            OutlinedButton(
                                onClick = onOpenDevices,
                                border = BorderStroke(1.dp, JarvisBrightCyan.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp).testTag("watch_vitals_connect_cta")
                            ) {
                                Icon(Icons.Filled.BluetoothSearching, contentDescription = null, tint = JarvisBrightCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan & Connect Any Watch", color = JarvisBrightCyan, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalKpiCard(
    title: String,
    value: String,
    unit: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = JarvisTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium,
                        color = JarvisTextMuted,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = JarvisTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrandsConnectHeaderSection(
    state: WearableHubState,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onOpenBtSettings: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val supportedBrands = remember {
        listOf("HONOR", "Xiaomi", "Samsung", "Amazfit", "WearOS", "Garmin", "boAt", "Noise", "Fire-Boltt")
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Universal Multi-Brand Wearable Bridge",
                style = MaterialTheme.typography.titleSmall,
                color = JarvisBrightCyan,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                supportedBrands.forEach { brand ->
                    Surface(
                        color = JarvisSurfaceElevated,
                        border = BorderStroke(1.dp, JarvisBorder),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = brand,
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisTextMuted,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            when {
                !state.isBluetoothSupported -> {
                    Text(
                        text = "Bluetooth hardware is unavailable on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisAlertRed
                    )
                }
                !state.hasBluetoothPermissions -> {
                    Button(
                        onClick = onRequestPermissions,
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("watch_grant_bt_button")
                    ) {
                        Text("Grant Bluetooth Permissions", fontWeight = FontWeight.Bold)
                    }
                }
                !state.isBluetoothEnabled -> {
                    Button(
                        onClick = onEnableBluetooth,
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisBrightCyan, contentColor = JarvisNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("watch_enable_bt_button")
                    ) {
                        Text("Enable Bluetooth Radio", fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = if (state.isScanning) onStopScan else onStartScan,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isScanning) JarvisGold else JarvisBrightCyan,
                                contentColor = JarvisNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("watch_scan_button")
                        ) {
                            Icon(Icons.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isScanning) "Stop Scan" else "Scan Watches", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenBtSettings,
                            border = BorderStroke(1.dp, JarvisBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("watch_system_bt_button")
                        ) {
                            Text("System BT", color = JarvisTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyWearablesCard(
    isScanning: Boolean,
    hasPermissions: Boolean,
    onStartScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Watch, contentDescription = null, tint = JarvisCyanDim, modifier = Modifier.size(34.dp))
            Text(
                text = if (isScanning) "Scanning nearby BLE watches & fitbands..." else "No Watches Discovered Yet",
                style = MaterialTheme.typography.titleSmall,
                color = JarvisTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Keep your smartwatch/fitband nearby or already paired in Bluetooth. Tap Scan Watches to discover BLE Health peripherals.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted,
                textAlign = TextAlign.Center
            )
            if (hasPermissions && !isScanning) {
                Button(
                    onClick = onStartScan,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisEmerald, contentColor = JarvisNavy),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Start BLE Scan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun WearableDeviceRowCard(
    item: WearableDeviceUiItem,
    onPair: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = item.connectionStatus == ConnectionStatus.CONNECTED
    val isConnecting = item.connectionStatus == ConnectionStatus.CONNECTING

    Surface(
        color = if (isConnected) JarvisEmerald.copy(alpha = 0.12f) else JarvisSurface,
        border = BorderStroke(
            1.dp,
            when {
                isConnected -> JarvisEmerald.copy(alpha = 0.7f)
                item.isLikelyWearable -> JarvisBrightCyan.copy(alpha = 0.4f)
                else -> JarvisBorder
            }
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isLikelyWearable) {
                        Surface(
                            color = JarvisBrightCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Wearable",
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisBrightCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${item.brandHint} • ${item.protocolHint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    append(if (item.bondStatus == BondStatus.BONDED) "Paired" else "Unpaired")
                    item.rssi?.let { append(" • $it dBm") }
                    if (item.servicesCount > 0) append(" • ${item.servicesCount} GATT")
                }
                Text(text = meta, style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
            }

            if (item.bondStatus == BondStatus.NONE && !item.isLikelyWearable) {
                OutlinedButton(
                    onClick = onPair,
                    border = BorderStroke(1.dp, JarvisGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Pair", color = JarvisGold, fontWeight = FontWeight.SemiBold)
                }
            }

            Button(
                onClick = { if (isConnected || isConnecting) onDisconnect() else onConnect() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isConnected) JarvisSurfaceElevated else JarvisBrightCyan,
                    contentColor = if (isConnected) JarvisEmerald else JarvisNavy
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("watch_connect_${item.address}")
            ) {
                Text(
                    text = when {
                        isConnected -> "Active"
                        isConnecting -> "Linking"
                        else -> "Connect"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WorkoutsSection(
    state: WearableHubState,
    onStartWorkout: (WorkoutType) -> Unit,
    onStopWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.activeWorkout
    if (active != null) {
        val mm = String.format(Locale.US, "%02d", active.elapsedSeconds / 60)
        val ss = String.format(Locale.US, "%02d", active.elapsedSeconds % 60)
        Card(
            colors = CardDefaults.cardColors(containerColor = JarvisEmerald.copy(alpha = 0.14f)),
            border = BorderStroke(1.5.dp, JarvisEmerald),
            shape = RoundedCornerShape(22.dp),
            modifier = modifier.fillMaxWidth().testTag("watch_active_workout_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LIVE WORKOUT • ${active.type.title.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = JarvisEmerald,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$mm:$ss",
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = FontFamily.Monospace,
                    color = JarvisTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Heart Rate", style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
                        Text(
                            text = state.vitals.heartRateBpm?.let { "$it BPM" } ?: "-- BPM",
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisCrimsonAlarm,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Est. Burn", style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
                        Text(
                            text = "${active.estimatedCalories} kcal",
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Steps", style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
                        Text(
                            text = "${active.workoutSteps}",
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisBrightCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Button(
                    onClick = onStopWorkout,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCrimsonAlarm, contentColor = Color.White),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("watch_stop_workout_button")
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stop & Save Workout", fontWeight = FontWeight.Bold)
                }
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val types = WorkoutType.entries
            for (rowIdx in types.indices step 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val left = types[rowIdx]
                    WorkoutTypeTile(
                        type = left,
                        icon = workoutIconFor(left),
                        onClick = { onStartWorkout(left) },
                        modifier = Modifier.weight(1f)
                    )
                    if (rowIdx + 1 < types.size) {
                        val right = types[rowIdx + 1]
                        WorkoutTypeTile(
                            type = right,
                            icon = workoutIconFor(right),
                            onClick = { onStartWorkout(right) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private fun workoutIconFor(type: WorkoutType): ImageVector = when (type) {
    WorkoutType.OUTDOOR_WALK -> Icons.Filled.DirectionsWalk
    WorkoutType.OUTDOOR_RUN -> Icons.Filled.DirectionsRun
    WorkoutType.CYCLING -> Icons.Filled.PedalBike
    WorkoutType.GYM_STRENGTH -> Icons.Filled.FitnessCenter
}

@Composable
private fun WorkoutTypeTile(
    type: WorkoutType,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = JarvisSurface,
        border = BorderStroke(1.dp, JarvisBrightCyan.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        modifier = modifier
            .height(104.dp)
            .testTag("watch_workout_${type.name.lowercase(Locale.US)}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = JarvisBrightCyan, modifier = Modifier.size(22.dp))
                Icon(Icons.Filled.PlayArrow, contentDescription = "Start ${type.title}", tint = JarvisEmerald, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = JarvisTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = type.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WatchFacesSection(
    state: WearableHubState,
    onSelectWatchFace: (WatchFacePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTime = remember(state.selectedWatchFace, state.vitals.lastSyncMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Watch Dial Studio • Select HUD Dial",
            style = MaterialTheme.typography.titleSmall,
            color = JarvisGold,
            fontWeight = FontWeight.SemiBold
        )
        WatchFacePreset.entries.forEach { preset ->
            val selected = state.selectedWatchFace == preset
            val ringColor = when (preset) {
                WatchFacePreset.ARC_REACTOR_GOLD -> JarvisGold
                WatchFacePreset.CYBER_TELEMETRY_CYAN -> JarvisBrightCyan
                WatchFacePreset.STEALTH_MINIMAL_DARK -> JarvisEmerald
            }
            Surface(
                color = JarvisSurface,
                border = BorderStroke(1.dp, if (selected) ringColor else JarvisBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WatchDialCanvasPreview(
                        preset = preset,
                        timeText = currentTime,
                        stepProgress = state.vitals.stepProgress
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextMuted
                        )
                    }
                    Button(
                        onClick = { onSelectWatchFace(preset) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) ringColor else JarvisSurfaceElevated,
                            contentColor = if (selected) JarvisNavy else JarvisTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("watch_face_${preset.id}")
                    ) {
                        Text(if (selected) "Applied" else "Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchDialCanvasPreview(
    preset: WatchFacePreset,
    timeText: String,
    stepProgress: Float
) {
    val accent = when (preset) {
        WatchFacePreset.ARC_REACTOR_GOLD -> JarvisGold
        WatchFacePreset.CYBER_TELEMETRY_CYAN -> JarvisBrightCyan
        WatchFacePreset.STEALTH_MINIMAL_DARK -> JarvisEmerald
    }
    val dialCenterBg = JarvisSurfaceElevated
    val dialEdgeBg = JarvisNavy
    val dialBorderColor = JarvisBorder
    val dialTickColor = JarvisGold.copy(alpha = 0.65f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(66.dp)
            .drawWithCache {
                val strokeRing = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                val strokeTrack = Stroke(width = 4.dp.toPx())
                val center = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 4.dp.toPx()
                val arcSize = Size(r * 2f, r * 2f)
                val arcTopLeft = Offset(center.x - r, center.y - r)
                val bgBrush = Brush.radialGradient(
                    colors = listOf(dialCenterBg, dialEdgeBg),
                    center = center,
                    radius = r
                )
                onDrawBehind {
                    drawCircle(brush = bgBrush, radius = r, center = center)
                    drawCircle(color = dialBorderColor, radius = r, center = center, style = strokeTrack)
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = (stepProgress.coerceAtLeast(0.25f) * 360f),
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = strokeRing
                    )
                    if (preset == WatchFacePreset.ARC_REACTOR_GOLD) {
                        for (i in 0 until 8) {
                            val rad = (i * 45.0 * PI / 180.0).toFloat()
                            drawCircle(
                                color = dialTickColor,
                                radius = 1.5.dp.toPx(),
                                center = Offset(center.x + cos(rad) * (r * 0.76f), center.y + sin(rad) * (r * 0.76f))
                            )
                        }
                    }
                }
            }
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AlertsAndRemoteSection(
    state: WearableHubState,
    onToggleAlert: (String) -> Unit,
    onRemoteCameraShutter: () -> Unit,
    onRemoteMusicPlayPause: () -> Unit,
    onRemoteMusicNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val a = state.alertSettings
    val toggles = remember(a) {
        listOf(
            Triple("callAlerts", "Incoming Call & Caller ID Vibrate", a.callAlerts),
            Triple("whatsappAlerts", "WhatsApp / SMS / Messenger Sync", a.whatsappAlerts),
            Triple("jarvisSecurityAlerts", "JARVIS Intruder & Scam Watch Alert", a.jarvisSecurityAlerts),
            Triple("sedentaryReminder", "Sedentary Stand & Walk Reminder", a.sedentaryReminder),
            Triple("waterReminder", "Drink Water Hydration Reminder", a.waterReminder),
            Triple("raiseToWake", "Raise Wrist to Wake Screen", a.raiseToWake),
            Triple("dndMode", "Do Not Disturb (DND) on Watch", a.dndMode)
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            border = BorderStroke(1.dp, JarvisBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Watch Alerts & Health Reminders",
                    style = MaterialTheme.typography.titleSmall,
                    color = JarvisBrightCyan,
                    fontWeight = FontWeight.Bold
                )
                toggles.forEach { (key, label, checked) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAlert(key) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = checked,
                            onCheckedChange = { onToggleAlert(key) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = JarvisNavy,
                                checkedTrackColor = JarvisEmerald
                            ),
                            modifier = Modifier.testTag("watch_alert_toggle_$key")
                        )
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            border = BorderStroke(1.dp, JarvisBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Watch-to-Phone Remote Tools",
                    style = MaterialTheme.typography.titleSmall,
                    color = JarvisGold,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = onRemoteCameraShutter,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisSurfaceElevated, contentColor = JarvisTextPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("watch_remote_camera_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = JarvisCyanDim)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Remote Camera Shutter", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("Launch", style = MaterialTheme.typography.labelMedium, color = JarvisBrightCyan)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRemoteMusicPlayPause,
                        border = BorderStroke(1.dp, JarvisGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("watch_remote_music_play_button")
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play / Pause", color = JarvisTextPrimary)
                    }
                    OutlinedButton(
                        onClick = onRemoteMusicNext,
                        border = BorderStroke(1.dp, JarvisBrightCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("watch_remote_music_next_button")
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = null, tint = JarvisBrightCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Next Track", color = JarvisTextPrimary)
                    }
                }
            }
        }
    }
}
