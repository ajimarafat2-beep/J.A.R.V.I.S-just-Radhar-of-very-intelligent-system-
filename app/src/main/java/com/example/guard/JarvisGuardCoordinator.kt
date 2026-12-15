package com.example.guard

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.example.data.SecurityAlertEntity
import com.example.queue.JarvisLocalDatabase
import com.example.security.JarvisSecurityEngine
import com.example.security.ThreatLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class GuardLiveState(
    val notificationGuardConnected: Boolean = false,
    val callScreeningSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
    val callScreeningEnabled: Boolean = false,
    val callStateMonitorActive: Boolean = false,
    val isInActivePhoneCall: Boolean = false,
    val callWaitingDetected: Boolean = false,
    val lastCallerNumber: String? = null,
    val latestAlertBanner: SecurityAlertEntity? = null,
    val recentAlerts: List<SecurityAlertEntity> = emptyList()
)

/**
 * Coordinates Real-Time Call (including Call-Waiting) and Notification Security Guard
 * both online and offline across Android 8.0+ (API 26–36).
 */
object JarvisGuardCoordinator {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(GuardLiveState())
    val state: StateFlow<GuardLiveState> = _state.asStateFlow()

    fun refreshCapabilities(context: Context) {
        val notifConnected = isNotificationListenerEnabled(context)
        val callScreeningHeld = isCallScreeningRoleHeld(context)
        _state.update {
            it.copy(
                notificationGuardConnected = notifConnected,
                callScreeningEnabled = callScreeningHeld
            )
        }
        scope.launch {
            val saved = runCatching {
                JarvisLocalDatabase.getInstance(context).securityAlertDao().getRecentOnce()
            }.getOrDefault(emptyList())
            if (saved.isNotEmpty()) {
                _state.update { it.copy(recentAlerts = saved) }
            }
        }
    }

    fun setNotificationListenerConnected(connected: Boolean) {
        _state.update { it.copy(notificationGuardConnected = connected) }
    }

    fun setCallMonitorActive(active: Boolean) {
        _state.update { it.copy(callStateMonitorActive = active) }
    }

    fun onCallStateUpdate(
        context: Context,
        isOffHook: Boolean,
        isRinging: Boolean,
        incomingNumber: String?
    ) {
        val prevOffHook = _state.value.isInActivePhoneCall
        val isCallWaiting = prevOffHook && isRinging
        _state.update {
            it.copy(
                isInActivePhoneCall = isOffHook,
                callWaitingDetected = isCallWaiting,
                lastCallerNumber = incomingNumber?.takeIf { n -> n.isNotBlank() } ?: it.lastCallerNumber
            )
        }
        if (isRinging) {
            val callerLabel = incomingNumber?.takeIf { it.isNotBlank() } ?: "Unknown / Private Caller"
            val eval = evaluateCallerRisk(callerLabel, isCallWaiting = isCallWaiting)
            if (eval.riskLevel != ThreatLevel.SAFE || isCallWaiting) {
                recordAlert(
                    context = context,
                    sourceType = if (isCallWaiting) "CALL_WAITING" else "CALL",
                    senderOrNumber = callerLabel,
                    summary = eval.summary,
                    riskLevel = eval.riskLevel
                )
            }
        }
    }

    fun evaluateNotificationContent(
        context: Context,
        packageName: String,
        title: String,
        body: String
    ) {
        if (packageName == context.packageName) return
        val combined = "$title $body".trim()
        if (combined.length < 6) return

        val report = JarvisSecurityEngine.analyzeMessageOrAlert(combined)
        if (report.riskLevel != ThreatLevel.SAFE) {
            val summary = "${report.flags.firstOrNull() ?: "Suspicious message"} — ${report.recommendation}"
            recordAlert(
                context = context,
                sourceType = "NOTIFICATION",
                senderOrNumber = "$packageName • ${title.take(36)}",
                summary = summary,
                riskLevel = report.riskLevel
            )
        }
    }

    data class CallerRiskEval(
        val riskLevel: ThreatLevel,
        val summary: String
    )

    fun evaluateCallerRisk(rawNumber: String, isCallWaiting: Boolean): CallerRiskEval {
        val clean = rawNumber.trim()
        val suspiciousPrefix = Regex("^(\\+?(00|1900|882|881|371|375|234)|0{4,}|unknown|private)", RegexOption.IGNORE_CASE)
        return when {
            suspiciousPrefix.containsMatchIn(clean) -> CallerRiskEval(
                riskLevel = ThreatLevel.HIGH_RISK,
                summary = if (isCallWaiting) {
                    "Call-Waiting Alert: Suspicious/private caller ($clean) while on a call — never share OTP or PIN."
                } else {
                    "High-Risk Incoming Call ($clean): Matches common spoofing/scam prefix."
                }
            )
            isCallWaiting -> CallerRiskEval(
                riskLevel = ThreatLevel.CAUTION,
                summary = "Call-Waiting Active: Second incoming call ($clean). Stay alert against bank/OTP social engineering."
            )
            else -> CallerRiskEval(
                riskLevel = ThreatLevel.SAFE,
                summary = "Incoming call ($clean) cleared local check."
            )
        }
    }

    fun recordAlert(
        context: Context,
        sourceType: String,
        senderOrNumber: String,
        summary: String,
        riskLevel: ThreatLevel
    ) {
        val entity = SecurityAlertEntity(
            id = UUID.randomUUID().toString(),
            sourceType = sourceType,
            senderOrNumber = senderOrNumber.take(120),
            summary = summary.take(480),
            riskLevel = riskLevel.name,
            timestampMillis = System.currentTimeMillis()
        )
        _state.update {
            it.copy(
                latestAlertBanner = entity,
                recentAlerts = (listOf(entity) + it.recentAlerts).take(60)
            )
        }
        scope.launch {
            runCatching {
                JarvisLocalDatabase.getInstance(context).securityAlertDao().insert(entity)
            }
        }
    }

    fun dismissLiveBanner() {
        _state.update { it.copy(latestAlertBanner = null, callWaitingDetected = false) }
    }

    fun clearAllAlerts(context: Context) {
        _state.update { it.copy(recentAlerts = emptyList(), latestAlertBanner = null) }
        scope.launch {
            runCatching { JarvisLocalDatabase.getInstance(context).securityAlertDao().clearAll() }
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val target = ComponentName(context, JarvisNotificationGuardService::class.java).flattenToString()
        return enabled.contains(target, ignoreCase = true) ||
            enabled.contains(context.packageName, ignoreCase = true)
    }

    fun isCallScreeningRoleHeld(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            return rm?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
        }
        return false
    }

    fun createNotificationListenerSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createCallScreeningRoleIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            }
        }
        return null
    }
}
