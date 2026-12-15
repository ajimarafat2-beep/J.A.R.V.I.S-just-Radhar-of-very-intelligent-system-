package com.example.wearable

import com.example.bluetooth.BondStatus
import com.example.bluetooth.ConnectionStatus
import com.example.bluetooth.DeviceCategory
import com.example.bluetooth.JarvisBluetoothDevice
import com.example.bluetooth.TransportType
import java.util.UUID
import kotlin.math.roundToInt

enum class WatchTab(val label: String) {
    VITALS("Health & Vitals"),
    DEVICES("All Brands"),
    WORKOUTS("Workouts"),
    FACES("Watch Faces"),
    CONTROLS("Alerts & Remote")
}

enum class WatchFacePreset(
    val id: String,
    val title: String,
    val subtitle: String
) {
    ARC_REACTOR_GOLD(
        id = "arc_gold",
        title = "JARVIS Arc Reactor Gold",
        subtitle = "Liquid Gold HUD + Live HR & Steps"
    ),
    CYBER_TELEMETRY_CYAN(
        id = "cyber_cyan",
        title = "Cyber Telemetry Cyan",
        subtitle = "Neon Cyan Digital + Battery & SpO2"
    ),
    STEALTH_MINIMAL_DARK(
        id = "stealth_dark",
        title = "Stealth Minimal Dark",
        subtitle = "AMOLED Battery Saver Dial"
    );

    companion object {
        fun fromId(id: String?): WatchFacePreset =
            entries.firstOrNull { it.id == id } ?: ARC_REACTOR_GOLD
    }
}

enum class WorkoutType(
    val title: String,
    val subtitle: String,
    val kcalPerMinute: Float,
    val stepsPerSecond: Float
) {
    OUTDOOR_WALK("Outdoor Walk", "Cadence + Step & HR Zone", 4.5f, 1.8f),
    OUTDOOR_RUN("Outdoor Run", "Pace + Cadence + Voice Coach", 9.8f, 2.7f),
    CYCLING("Cycling", "Speed + Endurance HR", 7.6f, 0.4f),
    GYM_STRENGTH("Gym & Strength", "Calorie & Recovery Timer", 6.2f, 0.5f)
}

data class WatchAlertSettings(
    val callAlerts: Boolean = true,
    val whatsappAlerts: Boolean = true,
    val jarvisSecurityAlerts: Boolean = true,
    val sedentaryReminder: Boolean = true,
    val waterReminder: Boolean = true,
    val raiseToWake: Boolean = true,
    val dndMode: Boolean = false,
    val autoHrMonitor: Boolean = true
)

data class WatchVitalsSnapshot(
    val heartRateBpm: Int? = null,
    val hrMinBpm: Int? = null,
    val hrMaxBpm: Int? = null,
    val spo2Percent: Int? = null,
    val stepsToday: Int = 0,
    val stepGoal: Int = 8000,
    val caloriesKcal: Int = 0,
    val distanceKm: Float = 0f,
    val sleepDurationLabel: String = "--",
    val sleepScore: Int? = null,
    val stressLevel: Int? = null,
    val batteryPercent: Int? = null,
    val manufacturerName: String? = null,
    val firmwareRevision: String? = null,
    val hasImmediateAlertService: Boolean = false,
    val hasHeartRateService: Boolean = false,
    val liveBleStreaming: Boolean = false,
    val lastSyncMillis: Long? = null
) {
    val stepProgress: Float
        get() = if (stepGoal <= 0) 0f else (stepsToday.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f)

    val stepPercent: Int
        get() = (stepProgress * 100f).roundToInt().coerceIn(0, 100)
}

data class ActiveWorkoutSession(
    val type: WorkoutType,
    val startedAtMillis: Long,
    val elapsedSeconds: Int = 0,
    val estimatedCalories: Int = 0,
    val workoutSteps: Int = 0,
    val peakHeartRateBpm: Int? = null
)

data class WearableDeviceUiItem(
    val address: String,
    val name: String,
    val brandHint: String,
    val protocolHint: String,
    val rssi: Int?,
    val bondStatus: BondStatus,
    val connectionStatus: ConnectionStatus,
    val servicesCount: Int,
    val isLikelyWearable: Boolean,
    val sourceDevice: JarvisBluetoothDevice
)

data class WearableHubState(
    val selectedTab: WatchTab = WatchTab.VITALS,
    val isBluetoothSupported: Boolean = true,
    val isBluetoothEnabled: Boolean = false,
    val hasBluetoothPermissions: Boolean = false,
    val isScanning: Boolean = false,
    val connectedWearable: WearableDeviceUiItem? = null,
    val discoveredDevices: List<WearableDeviceUiItem> = emptyList(),
    val vitals: WatchVitalsSnapshot = WatchVitalsSnapshot(),
    val activeWorkout: ActiveWorkoutSession? = null,
    val selectedWatchFace: WatchFacePreset = WatchFacePreset.ARC_REACTOR_GOLD,
    val alertSettings: WatchAlertSettings = WatchAlertSettings(),
    val statusFeedback: String? = null
)

object WearableGattUuids {
    val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
    val HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")

    val BATTERY_SERVICE: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    val BATTERY_LEVEL: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    val IMMEDIATE_ALERT_SERVICE: UUID = UUID.fromString("00001802-0000-1000-8000-00805f9b34fb")
    val ALERT_LEVEL_CHAR: UUID = UUID.fromString("00002a06-0000-1000-8000-00805f9b34fb")

    val PULSE_OXIMETER_SERVICE: UUID = UUID.fromString("00001822-0000-1000-8000-00805f9b34fb")
    val PLX_SPOT_CHECK: UUID = UUID.fromString("00002a5e-0000-1000-8000-00805f9b34fb")
    val PLX_CONTINUOUS: UUID = UUID.fromString("00002a5f-0000-1000-8000-00805f9b34fb")

    val RUNNING_SPEED_CADENCE_SERVICE: UUID = UUID.fromString("00001814-0000-1000-8000-00805f9b34fb")
    val RSC_MEASUREMENT: UUID = UUID.fromString("00002a53-0000-1000-8000-00805f9b34fb")

    val DEVICE_INFO_SERVICE: UUID = UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")
    val MANUFACTURER_NAME: UUID = UUID.fromString("00002a29-0000-1000-8000-00805f9b34fb")
    val FIRMWARE_REVISION: UUID = UUID.fromString("00002a26-0000-1000-8000-00805f9b34fb")

    val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
}

object BleGattWearableParser {

    fun parseHeartRateBpm(data: ByteArray): Int? {
        if (data.size < 2) return null
        val flags = data[0].toInt() and 0xFF
        val isUint16 = (flags and 0x01) != 0
        val bpm = if (isUint16) {
            if (data.size < 3) return null
            (data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8)
        } else {
            data[1].toInt() and 0xFF
        }
        return bpm.takeIf { it in 25..245 }
    }

    fun parseBatteryPercent(data: ByteArray): Int? {
        if (data.isEmpty()) return null
        return (data[0].toInt() and 0xFF).coerceIn(0, 100)
    }

    /**
     * Standard BLE Pulse Oximeter (0x2A5E / 0x2A5F):
     * Flags (1 byte), SpO2 SFLOAT (2 bytes, IEEE-11073 16-bit float).
     */
    fun parseSpo2Percent(data: ByteArray): Int? {
        if (data.size < 3) return null
        val raw = (data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8)
        val spo2 = decodeSfloat(raw)?.roundToInt() ?: return null
        return spo2.takeIf { it in 50..100 }
    }

    private fun decodeSfloat(raw: Int): Float? {
        val mantissaUnsigned = raw and 0x0FFF
        val exponentUnsigned = (raw shr 12) and 0x0F
        if (mantissaUnsigned == 0x07FF || mantissaUnsigned == 0x0800 || mantissaUnsigned == 0x0801) {
            return null
        }
        val mantissa = if (mantissaUnsigned >= 0x0800) mantissaUnsigned - 0x1000 else mantissaUnsigned
        val exponent = if (exponentUnsigned >= 0x08) exponentUnsigned - 0x10 else exponentUnsigned
        var value = mantissa.toFloat()
        if (exponent > 0) {
            repeat(exponent) { value *= 10f }
        } else if (exponent < 0) {
            repeat(-exponent) { value /= 10f }
        }
        return value
    }

    fun inferBrandAndProtocol(device: JarvisBluetoothDevice): WearableDeviceUiItem {
        val lower = device.name.lowercase()
        val brand = when {
            lower.contains("honor") -> "HONOR / Huawei Health"
            lower.contains("huawei") -> "Huawei Health"
            lower.contains("xiaomi") || lower.contains("mi band") || lower.contains("redmi") -> "Xiaomi / Mi Fitness"
            lower.contains("galaxy") || lower.contains("samsung") || lower.contains("gear") -> "Samsung / WearOS"
            lower.contains("amazfit") || lower.contains("zepp") -> "Amazfit / Zepp OS"
            lower.contains("garmin") -> "Garmin BLE"
            lower.contains("fitbit") -> "Fitbit BLE"
            lower.contains("boat") -> "boAt Crest / BLE"
            lower.contains("noise") -> "NoiseFit BLE"
            lower.contains("fire-boltt") || lower.contains("fireboltt") -> "Fire-Boltt BLE"
            lower.contains("realme") || lower.contains("oneplus") || lower.contains("oppo") -> "WearOS / HeyTap"
            lower.contains("pixel watch") || lower.contains("fossil") || lower.contains("ticwatch") -> "WearOS / BLE"
            lower.contains("watch") || lower.contains("band") || lower.contains("fit") -> "Universal BLE Wearable"
            device.category == DeviceCategory.WEARABLE || device.category == DeviceCategory.IOT_HEALTH -> "Wearable / Health"
            else -> device.category.label
        }

        val protocol = when (device.transportType) {
            TransportType.BLE -> "BLE GATT Health Profile"
            TransportType.DUAL -> "BLE GATT + Classic Bridge"
            TransportType.CLASSIC -> "Classic BT / System Companion"
        }

        val isWearable = device.category == DeviceCategory.WEARABLE ||
            device.category == DeviceCategory.IOT_HEALTH ||
            Regex("(watch|band|fit|honor|huawei|xiaomi|mi |redmi|galaxy|amazfit|zepp|garmin|fitbit|boat|noise|fire|coros|whoop|oura)")
                .containsMatchIn(lower)

        return WearableDeviceUiItem(
            address = device.address,
            name = device.name,
            brandHint = brand,
            protocolHint = protocol,
            rssi = device.rssi,
            bondStatus = device.bondStatus,
            connectionStatus = device.connectionStatus,
            servicesCount = device.servicesCount,
            isLikelyWearable = isWearable,
            sourceDevice = device
        )
    }
}
