package com.example.wearable

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import com.example.bluetooth.BluetoothAdapterState
import com.example.bluetooth.ConnectionStatus
import com.example.bluetooth.DiscoveryState
import com.example.bluetooth.JarvisBluetoothManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Universal Smartwatch & Fitband Companion Hub Manager:
 * - Connects any brand watch/fitband via [JarvisBluetoothManager] (BLE GATT + Classic companion)
 * - Subscribes to standard BLE GATT Health profiles: Heart Rate (0x180D), Battery (0x180F),
 *   Pulse Oximeter SpO2 (0x1822), Device Info (0x180A), and Immediate Alert (0x1802)
 * - Uses device accelerometer step-impulse detection during active workouts (zero extra permissions)
 * - Persists Watch Face choice, step totals per day, and watch alert toggles locally.
 */
class JarvisWearableHubManager(
    context: Context,
    private val bluetoothManager: JarvisBluetoothManager
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var workoutTimerJob: Job? = null
    private var accelStepThresholdLastMs = 0L
    private var lastAccelMag = 9.81f

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<WearableHubState> = _state.asStateFlow()

    private val gattQueue = ArrayDeque<Pair<BluetoothGatt, BluetoothGattCharacteristic>>()
    private var gattSubscribeJob: Job? = null

    private val accelListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val vals = event?.values ?: return
            if (vals.size < 3) return
            val mag = sqrt(vals[0] * vals[0] + vals[1] * vals[1] + vals[2] * vals[2])
            val delta = abs(mag - lastAccelMag)
            lastAccelMag = mag
            val now = System.currentTimeMillis()
            // Detect stride peak (cooldown 340ms) during active workout
            if (delta > 3.1f && now - accelStepThresholdLastMs > 340L) {
                accelStepThresholdLastMs = now
                recordStepIncrement(1)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val gattTelemetryListener = object : JarvisBluetoothManager.GattTelemetryListener {
        override fun onGattServicesDiscovered(address: String, gatt: BluetoothGatt) {
            val hasHr = gatt.getService(WearableGattUuids.HEART_RATE_SERVICE) != null
            val hasAlert = gatt.getService(WearableGattUuids.IMMEDIATE_ALERT_SERVICE) != null
            _state.update { current ->
                current.copy(
                    vitals = current.vitals.copy(
                        hasHeartRateService = hasHr,
                        hasImmediateAlertService = hasAlert,
                        liveBleStreaming = true,
                        lastSyncMillis = System.currentTimeMillis()
                    ),
                    statusFeedback = buildString {
                        append("BLE GATT synced (${gatt.services.size} services)")
                        if (hasHr) append(" • HR active")
                        if (hasAlert) append(" • Find Watch ready")
                    }
                )
            }

            // Queue standard readable / notifiable characteristics sequentially to avoid GATT busy drops
            gattQueue.clear()
            gatt.getService(WearableGattUuids.BATTERY_SERVICE)
                ?.getCharacteristic(WearableGattUuids.BATTERY_LEVEL)
                ?.let { gattQueue.addLast(gatt to it) }

            gatt.getService(WearableGattUuids.DEVICE_INFO_SERVICE)
                ?.getCharacteristic(WearableGattUuids.MANUFACTURER_NAME)
                ?.let { gattQueue.addLast(gatt to it) }

            gatt.getService(WearableGattUuids.DEVICE_INFO_SERVICE)
                ?.getCharacteristic(WearableGattUuids.FIRMWARE_REVISION)
                ?.let { gattQueue.addLast(gatt to it) }

            gatt.getService(WearableGattUuids.HEART_RATE_SERVICE)
                ?.getCharacteristic(WearableGattUuids.HEART_RATE_MEASUREMENT)
                ?.let { char ->
                    bluetoothManager.enableGattNotifications(gatt, char, WearableGattUuids.CCCD)
                }

            gatt.getService(WearableGattUuids.PULSE_OXIMETER_SERVICE)?.let { plx ->
                plx.getCharacteristic(WearableGattUuids.PLX_CONTINUOUS)?.let { char ->
                    bluetoothManager.enableGattNotifications(gatt, char, WearableGattUuids.CCCD)
                }
                plx.getCharacteristic(WearableGattUuids.PLX_SPOT_CHECK)?.let { char ->
                    gattQueue.addLast(gatt to char)
                }
            }

            drainGattReadQueue()
        }

        override fun onGattCharacteristicValue(address: String, characteristicUuid: UUID, value: ByteArray) {
            handleCharacteristicBytes(characteristicUuid, value)
        }

        override fun onGattDisconnected(address: String) {
            gattSubscribeJob?.cancel()
            gattQueue.clear()
            _state.update { current ->
                current.copy(
                    vitals = current.vitals.copy(
                        liveBleStreaming = false,
                        hasHeartRateService = false,
                        hasImmediateAlertService = false
                    ),
                    statusFeedback = "Wearable disconnected."
                )
            }
        }
    }

    init {
        bluetoothManager.setGattTelemetryListener(gattTelemetryListener)
        observeBluetoothStreams()
    }

    private fun observeBluetoothStreams() {
        scope.launch {
            bluetoothManager.adapterState.collect { adapter ->
                _state.update {
                    it.copy(
                        isBluetoothSupported = adapter != BluetoothAdapterState.Unsupported,
                        isBluetoothEnabled = adapter == BluetoothAdapterState.Enabled,
                        hasBluetoothPermissions = bluetoothManager.hasAllRequiredPermissions()
                    )
                }
            }
        }
        scope.launch {
            bluetoothManager.discoveryState.collect { disc ->
                _state.update { it.copy(isScanning = disc is DiscoveryState.Scanning) }
            }
        }
        scope.launch {
            bluetoothManager.devices.collect { list ->
                val uiItems = list
                    .map { BleGattWearableParser.inferBrandAndProtocol(it) }
                    .sortedWith(
                        compareByDescending<WearableDeviceUiItem> { it.connectionStatus == ConnectionStatus.CONNECTED }
                            .thenByDescending { it.isLikelyWearable }
                            .thenByDescending { it.rssi ?: Int.MIN_VALUE }
                            .thenBy { it.name.lowercase() }
                    )
                val connected = uiItems.firstOrNull {
                    it.connectionStatus == ConnectionStatus.CONNECTED && it.isLikelyWearable
                } ?: uiItems.firstOrNull { it.connectionStatus == ConnectionStatus.CONNECTED }

                _state.update {
                    it.copy(
                        discoveredDevices = uiItems,
                        connectedWearable = connected,
                        hasBluetoothPermissions = bluetoothManager.hasAllRequiredPermissions()
                    )
                }
            }
        }
    }

    fun selectTab(tab: WatchTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun refreshBluetoothPermissions() {
        bluetoothManager.refreshAdapterState()
        val hasPerms = bluetoothManager.hasAllRequiredPermissions()
        if (hasPerms && bluetoothManager.isBluetoothEnabled()) {
            bluetoothManager.loadBondedDevices()
        }
        _state.update {
            it.copy(
                hasBluetoothPermissions = hasPerms,
                isBluetoothSupported = bluetoothManager.isBluetoothSupported(),
                isBluetoothEnabled = bluetoothManager.isBluetoothEnabled()
            )
        }
    }

    fun startWearableScan(): Result<Unit> {
        refreshBluetoothPermissions()
        val res = bluetoothManager.startDiscovery(includeBle = true, timeoutMs = 15_000L)
        res.onSuccess {
            _state.update {
                it.copy(statusFeedback = "Scanning BLE & Classic wearables (HONOR, Xiaomi, Samsung, Amazfit, WearOS, Garmin, boAt, Noise)...")
            }
        }.onFailure { err ->
            _state.update { it.copy(statusFeedback = err.localizedMessage ?: "Unable to scan Bluetooth.") }
        }
        return res
    }

    fun stopWearableScan() {
        bluetoothManager.stopDiscovery()
    }

    fun connectWearable(address: String): Result<Unit> {
        val res = bluetoothManager.connectDevice(address)
        res.onSuccess {
            val targetName = _state.value.discoveredDevices.firstOrNull { it.address == address }?.name ?: address
            _state.update { it.copy(statusFeedback = "Connecting to $targetName via BLE GATT / Classic bridge...") }
        }.onFailure { err ->
            _state.update { it.copy(statusFeedback = err.localizedMessage ?: "Connection failed.") }
        }
        return res
    }

    fun disconnectWearable(address: String) {
        bluetoothManager.disconnectDevice(address)
        _state.update { it.copy(statusFeedback = "Disconnected wearable.") }
    }

    fun pairWearable(address: String): Result<Unit> {
        val res = bluetoothManager.pairDevice(address)
        res.onFailure { err ->
            _state.update { it.copy(statusFeedback = err.localizedMessage ?: "Pairing request failed.") }
        }
        return res
    }

    fun syncNow(): String {
        refreshBluetoothPermissions()
        val activeGatt = bluetoothManager.getFirstConnectedGatt()
        if (activeGatt != null) {
            val (addr, gatt) = activeGatt
            gattTelemetryListener.onGattServicesDiscovered(addr, gatt)
            val msg = "Synced live BLE GATT vitals from ${_state.value.connectedWearable?.name ?: "wearable"}."
            _state.update { it.copy(statusFeedback = msg) }
            return msg
        }

        val connected = _state.value.connectedWearable
        if (connected != null) {
            _state.update {
                it.copy(
                    vitals = it.vitals.copy(lastSyncMillis = System.currentTimeMillis()),
                    statusFeedback = "${connected.name} is linked via Classic/System BT. Connect via BLE GATT in All Brands for live Heart Rate & SpO2 streaming."
                )
            }
            return _state.value.statusFeedback.orEmpty()
        }

        val stepSummary = _state.value.vitals.stepsToday
        val msg = if (_state.value.isBluetoothEnabled) {
            "No watch actively connected yet (${stepSummary} workout steps saved today). Open All Brands to scan & connect any watch."
        } else {
            "Bluetooth is off. Turn on Bluetooth to connect your smartwatch or fitband."
        }
        _state.update { it.copy(statusFeedback = msg) }
        return msg
    }

    fun findWatch(): String {
        val connectedPair = bluetoothManager.getFirstConnectedGatt()
        if (connectedPair != null) {
            val (_, gatt) = connectedPair
            val alertChar = gatt.getService(WearableGattUuids.IMMEDIATE_ALERT_SERVICE)
                ?.getCharacteristic(WearableGattUuids.ALERT_LEVEL_CHAR)
            if (alertChar != null) {
                val sent = bluetoothManager.writeGattCharacteristic(
                    gatt = gatt,
                    characteristic = alertChar,
                    payload = byteArrayOf(0x02) // High Alert (ring/vibrate)
                )
                val msg = if (sent) {
                    "BLE Immediate Alert sent — ${_state.value.connectedWearable?.name ?: "Watch"} should vibrate/ring now!"
                } else {
                    "Connected watch refused Immediate Alert write — try ringing from its companion app."
                }
                _state.update { it.copy(statusFeedback = msg) }
                return msg
            }
        }

        val msg = if (_state.value.connectedWearable != null) {
            "${_state.value.connectedWearable?.name} does not expose BLE Immediate Alert (0x1802). Use its official companion feature or reconnect BLE."
        } else {
            "No BLE smartwatch connected. Connect a watch in All Brands first to trigger Find Watch."
        }
        _state.update { it.copy(statusFeedback = msg) }
        return msg
    }

    fun sendSecurityAlertPingToWatch(summary: String): Boolean {
        if (!_state.value.alertSettings.jarvisSecurityAlerts || _state.value.alertSettings.dndMode) {
            return false
        }
        val (_, gatt) = bluetoothManager.getFirstConnectedGatt() ?: return false
        val alertChar = gatt.getService(WearableGattUuids.IMMEDIATE_ALERT_SERVICE)
            ?.getCharacteristic(WearableGattUuids.ALERT_LEVEL_CHAR) ?: return false
        val sent = bluetoothManager.writeGattCharacteristic(gatt, alertChar, byteArrayOf(0x01))
        if (sent) {
            _state.update { it.copy(statusFeedback = "Security alert pinged to watch: ${summary.take(60)}") }
        }
        return sent
    }

    fun startWorkout(type: WorkoutType) {
        stopWorkoutInternal(saveNotice = false)
        val startedAt = System.currentTimeMillis()
        _state.update {
            it.copy(
                activeWorkout = ActiveWorkoutSession(
                    type = type,
                    startedAtMillis = startedAt,
                    elapsedSeconds = 0,
                    estimatedCalories = 0,
                    workoutSteps = 0,
                    peakHeartRateBpm = it.vitals.heartRateBpm
                ),
                statusFeedback = "${type.title} started — tracking duration, motion steps & live BLE heart rate."
            )
        }

        // Register real accelerometer motion step listener (requires zero dangerous permissions)
        runCatching {
            accelSensor?.let { sensor ->
                sensorManager?.registerListener(accelListener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }

        workoutTimerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                _state.update { current ->
                    val session = current.activeWorkout ?: return@update current
                    val nextSec = session.elapsedSeconds + 1
                    val estCal = ((nextSec / 60f) * session.type.kcalPerMinute).roundToInt()
                    val currentHr = current.vitals.heartRateBpm
                    val peakHr = listOfNotNull(session.peakHeartRateBpm, currentHr).maxOrNull()
                    current.copy(
                        activeWorkout = session.copy(
                            elapsedSeconds = nextSec,
                            estimatedCalories = estCal,
                            peakHeartRateBpm = peakHr
                        )
                    )
                }
            }
        }
    }

    fun stopWorkout(): String {
        val finished = _state.value.activeWorkout
        stopWorkoutInternal(saveNotice = false)
        if (finished == null) return "No active workout."

        val mins = finished.elapsedSeconds / 60
        val secs = finished.elapsedSeconds % 60
        val durationFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)
        val updatedTotalCalories = _state.value.vitals.caloriesKcal + finished.estimatedCalories
        prefs.edit().putInt(keyForToday(KEY_CALORIES_PREFIX), updatedTotalCalories).apply()

        val summary = "${finished.type.title} saved • Duration $durationFormatted • ${finished.estimatedCalories} kcal • ${finished.workoutSteps} steps"
        _state.update {
            it.copy(
                vitals = it.vitals.copy(caloriesKcal = updatedTotalCalories),
                statusFeedback = summary
            )
        }
        return summary
    }

    private fun stopWorkoutInternal(saveNotice: Boolean) {
        workoutTimerJob?.cancel()
        workoutTimerJob = null
        runCatching { sensorManager?.unregisterListener(accelListener) }
        if (saveNotice) {
            _state.update { it.copy(activeWorkout = null, statusFeedback = "Workout stopped.") }
        } else {
            _state.update { it.copy(activeWorkout = null) }
        }
    }

    fun selectWatchFace(preset: WatchFacePreset): String {
        prefs.edit().putString(KEY_WATCH_FACE, preset.id).apply()
        val targetName = _state.value.connectedWearable?.name ?: "Universal Watch HUD"
        val msg = "Watch face \"${preset.title}\" applied for $targetName."
        _state.update {
            it.copy(
                selectedWatchFace = preset,
                statusFeedback = msg
            )
        }
        return msg
    }

    fun toggleAlertSetting(key: String) {
        _state.update { current ->
            val a = current.alertSettings
            val updated = when (key) {
                "callAlerts" -> a.copy(callAlerts = !a.callAlerts)
                "whatsappAlerts" -> a.copy(whatsappAlerts = !a.whatsappAlerts)
                "jarvisSecurityAlerts" -> a.copy(jarvisSecurityAlerts = !a.jarvisSecurityAlerts)
                "sedentaryReminder" -> a.copy(sedentaryReminder = !a.sedentaryReminder)
                "waterReminder" -> a.copy(waterReminder = !a.waterReminder)
                "raiseToWake" -> a.copy(raiseToWake = !a.raiseToWake)
                "dndMode" -> a.copy(dndMode = !a.dndMode)
                "autoHrMonitor" -> a.copy(autoHrMonitor = !a.autoHrMonitor)
                else -> a
            }
            saveAlertSettings(updated)
            current.copy(alertSettings = updated)
        }
    }

    fun postRemoteFeedback(message: String) {
        _state.update { it.copy(statusFeedback = message) }
    }

    private fun recordStepIncrement(deltaSteps: Int) {
        if (deltaSteps <= 0) return
        _state.update { current ->
            val newTotal = current.vitals.stepsToday + deltaSteps
            val newDist = ((newTotal * 0.00074f) * 100f).roundToInt() / 100f
            prefs.edit()
                .putInt(keyForToday(KEY_STEPS_PREFIX), newTotal)
                .putFloat(keyForToday(KEY_DISTANCE_PREFIX), newDist)
                .apply()

            val updatedSession = current.activeWorkout?.let {
                it.copy(workoutSteps = it.workoutSteps + deltaSteps)
            }
            current.copy(
                vitals = current.vitals.copy(
                    stepsToday = newTotal,
                    distanceKm = newDist
                ),
                activeWorkout = updatedSession
            )
        }
    }

    private fun drainGattReadQueue() {
        gattSubscribeJob?.cancel()
        gattSubscribeJob = scope.launch {
            while (gattQueue.isNotEmpty()) {
                val (gatt, char) = gattQueue.removeFirst()
                bluetoothManager.readGattCharacteristic(gatt, char)
                delay(260L)
            }
        }
    }

    private fun handleCharacteristicBytes(uuid: UUID, bytes: ByteArray) {
        when (uuid) {
            WearableGattUuids.HEART_RATE_MEASUREMENT -> {
                val bpm = BleGattWearableParser.parseHeartRateBpm(bytes) ?: return
                _state.update { current ->
                    val oldMin = current.vitals.hrMinBpm
                    val oldMax = current.vitals.hrMaxBpm
                    val newMin = if (oldMin == null) bpm else minOf(oldMin, bpm)
                    val newMax = if (oldMax == null) bpm else maxOf(oldMax, bpm)
                    val session = current.activeWorkout?.let { s ->
                        s.copy(peakHeartRateBpm = listOfNotNull(s.peakHeartRateBpm, bpm).maxOrNull())
                    }
                    current.copy(
                        vitals = current.vitals.copy(
                            heartRateBpm = bpm,
                            hrMinBpm = newMin,
                            hrMaxBpm = newMax,
                            liveBleStreaming = true,
                            lastSyncMillis = System.currentTimeMillis()
                        ),
                        activeWorkout = session
                    )
                }
            }
            WearableGattUuids.BATTERY_LEVEL -> {
                val pct = BleGattWearableParser.parseBatteryPercent(bytes) ?: return
                _state.update { current ->
                    current.copy(
                        vitals = current.vitals.copy(
                            batteryPercent = pct,
                            lastSyncMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
            WearableGattUuids.PLX_SPOT_CHECK,
            WearableGattUuids.PLX_CONTINUOUS -> {
                val spo2 = BleGattWearableParser.parseSpo2Percent(bytes) ?: return
                _state.update { current ->
                    current.copy(
                        vitals = current.vitals.copy(
                            spo2Percent = spo2,
                            lastSyncMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
            WearableGattUuids.MANUFACTURER_NAME -> {
                val mfg = String(bytes, StandardCharsets.UTF_8).trim().takeIf { it.isNotEmpty() } ?: return
                _state.update { current ->
                    current.copy(vitals = current.vitals.copy(manufacturerName = mfg))
                }
            }
            WearableGattUuids.FIRMWARE_REVISION -> {
                val fw = String(bytes, StandardCharsets.UTF_8).trim().takeIf { it.isNotEmpty() } ?: return
                _state.update { current ->
                    current.copy(vitals = current.vitals.copy(firmwareRevision = fw))
                }
            }
        }
    }

    private fun loadInitialState(): WearableHubState {
        val steps = prefs.getInt(keyForToday(KEY_STEPS_PREFIX), 0)
        val dist = prefs.getFloat(keyForToday(KEY_DISTANCE_PREFIX), 0f)
        val cal = prefs.getInt(keyForToday(KEY_CALORIES_PREFIX), 0)
        val goal = prefs.getInt(KEY_STEP_GOAL, 8000)
        val face = WatchFacePreset.fromId(prefs.getString(KEY_WATCH_FACE, WatchFacePreset.ARC_REACTOR_GOLD.id))
        val alerts = WatchAlertSettings(
            callAlerts = prefs.getBoolean("alert_call", true),
            whatsappAlerts = prefs.getBoolean("alert_whatsapp", true),
            jarvisSecurityAlerts = prefs.getBoolean("alert_security", true),
            sedentaryReminder = prefs.getBoolean("alert_sedentary", true),
            waterReminder = prefs.getBoolean("alert_water", true),
            raiseToWake = prefs.getBoolean("alert_raise", true),
            dndMode = prefs.getBoolean("alert_dnd", false),
            autoHrMonitor = prefs.getBoolean("alert_auto_hr", true)
        )
        return WearableHubState(
            isBluetoothSupported = bluetoothManager.isBluetoothSupported(),
            isBluetoothEnabled = bluetoothManager.isBluetoothEnabled(),
            hasBluetoothPermissions = bluetoothManager.hasAllRequiredPermissions(),
            vitals = WatchVitalsSnapshot(
                stepsToday = steps,
                stepGoal = goal,
                caloriesKcal = cal,
                distanceKm = dist
            ),
            selectedWatchFace = face,
            alertSettings = alerts
        )
    }

    private fun saveAlertSettings(a: WatchAlertSettings) {
        prefs.edit()
            .putBoolean("alert_call", a.callAlerts)
            .putBoolean("alert_whatsapp", a.whatsappAlerts)
            .putBoolean("alert_security", a.jarvisSecurityAlerts)
            .putBoolean("alert_sedentary", a.sedentaryReminder)
            .putBoolean("alert_water", a.waterReminder)
            .putBoolean("alert_raise", a.raiseToWake)
            .putBoolean("alert_dnd", a.dndMode)
            .putBoolean("alert_auto_hr", a.autoHrMonitor)
            .apply()
    }

    private fun keyForToday(prefix: String): String {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "${prefix}_$day"
    }

    fun release() {
        stopWorkoutInternal(saveNotice = false)
        gattSubscribeJob?.cancel()
        bluetoothManager.setGattTelemetryListener(null)
        scope.cancel()
        Log.d(TAG, "Wearable hub manager released")
    }

    companion object {
        private const val TAG = "JarvisWearableHub"
        private const val PREFS_NAME = "jarvis_wearable_hub_prefs"
        private const val KEY_WATCH_FACE = "watch_face_id"
        private const val KEY_STEP_GOAL = "step_goal"
        private const val KEY_STEPS_PREFIX = "steps"
        private const val KEY_DISTANCE_PREFIX = "distance_km"
        private const val KEY_CALORIES_PREFIX = "calories"
    }
}
