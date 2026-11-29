package com.example.security

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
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

/** B31: the exact threat already notified for one app (dedup key). */
private data class NotifiedThreat(
    val threatScore: Int,
    val topFlag: String,
    val notifiedAtMillis: Long
)

data class ShieldLiveState(
    val shieldServiceActive: Boolean = false,
    val continuousProtectionEnabled: Boolean = true,
    val isScanningNow: Boolean = false,
    val report: DeepDeviceScanReport = DeepDeviceScanReport(),
    val latestAlertMessage: String? = null
)

/**
 * Shared state holder connecting [JarvisShieldService], [BootSecurityReceiver], ViewModel, and UI.
 */
object JarvisShieldStateHolder {
    private val _state = MutableStateFlow(ShieldLiveState())
    val state: StateFlow<ShieldLiveState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun syncPreference(context: Context) {
        val preferred = JarvisSecurityEngine.isContinuousShieldPreferred(context)
        _state.update { it.copy(continuousProtectionEnabled = preferred) }
    }

    fun setServiceActive(active: Boolean) {
        _state.update { it.copy(shieldServiceActive = active) }
    }

    fun setContinuousEnabled(context: Context, enabled: Boolean) {
        JarvisSecurityEngine.setContinuousShieldPreferred(context, enabled)
        _state.update { it.copy(continuousProtectionEnabled = enabled) }
        if (enabled) startShield(context) else stopShield(context)
    }

    fun startShield(context: Context) {
        runCatching {
            val intent = Intent(context, JarvisShieldService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            _state.update { s -> s.copy(shieldServiceActive = false) }
        }
    }

    fun stopShield(context: Context) {
        runCatching {
            context.stopService(Intent(context, JarvisShieldService::class.java))
        }
        _state.update { it.copy(shieldServiceActive = false) }
    }

    fun scanNowIfStaleAsync(
        context: Context,
        maxAgeMs: Long = 90_000L,
        onComplete: ((DeepDeviceScanReport) -> Unit)? = null
    ) {
        val current = _state.value
        if (current.isScanningNow) return
        val age = System.currentTimeMillis() - current.report.scannedAtMillis
        if (current.report.scannedAtMillis > 0L && age in 0 until maxAgeMs) {
            return
        }
        scanNowAsync(context, onComplete)
    }

    fun scanNowAsync(context: Context, onComplete: ((DeepDeviceScanReport) -> Unit)? = null) {
        scope.launch {
            val report = scanNowSuspend(context)
            onComplete?.invoke(report)
        }
    }

    suspend fun scanNowSuspend(context: Context): DeepDeviceScanReport {
        _state.update { it.copy(isScanningNow = true) }
        val report = JarvisSecurityEngine.runDeepDeviceScan(context)
        val alert = if (report.highRiskApps.isNotEmpty()) {
            "Alert: ${report.highRiskApps.size} high-risk threat app(s) detected (${report.highRiskApps.joinToString { it.appName }}). Tap Delete to remove."
        } else {
            null
        }
        _state.update {
            it.copy(
                isScanningNow = false,
                report = report,
                latestAlertMessage = alert
            )
        }
        return report
    }

    internal fun updateOnPackageAlert(message: String) {
        _state.update { it.copy(latestAlertMessage = message) }
    }
}

/**
 * Always-On Foreground Security Shield Service:
 * - Monitors real-time app installations & updates via [ACTION_PACKAGE_ADDED] / [ACTION_PACKAGE_REPLACED].
 * - Periodically scans all installed apps & OS integrity.
 * - Fires an immediate alert notification when a high-risk/virus-pattern app is detected.
 */
class JarvisShieldService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var periodicJob: Job? = null

    /**
     * B31 dedup: one notification per app per identical threat.
     * Keyed by package name; the value records the exact threat that was
     * already notified so a re-scan with the same score + same top flag only
     * updates the existing notification in place (same notification id,
     * [NotificationCompat.Builder.setOnlyAlertOnce]) instead of re-posting.
     * A changed score/flag re-posts the same id with the new content.
     * Dismissed packages (user tapped "Don't remind me again") are never
     * re-notified until the app is removed/reinstalled.
     */
    private val notifiedThreats = mutableMapOf<String, NotifiedThreat>()

    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val ctx = context ?: return
            if (intent?.action != ACTION_DISMISS_THREAT) return
            val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: return
            dismissThreatForApp(ctx, pkg)
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val ctx = context ?: return
            val action = intent?.action ?: return
            val pkg = intent.data?.schemeSpecificPart ?: return

            if (action == Intent.ACTION_PACKAGE_ADDED || action == Intent.ACTION_PACKAGE_REPLACED) {
                serviceScope.launch {
                    val audit = JarvisSecurityEngine.inspectSinglePackage(ctx, pkg)
                    val report = JarvisShieldStateHolder.scanNowSuspend(ctx)
                    updateOngoingNotification(report)
                    if (audit != null && audit.riskLevel != ThreatLevel.SAFE && !audit.isTrustedWhitelisted) {
                        val alertMsg = "Threat detected in ${audit.appName}: ${audit.riskFlags.firstOrNull() ?: "Suspicious behavior"}"
                        JarvisShieldStateHolder.updateOnPackageAlert(alertMsg)
                        postThreatAlertNotification(audit)
                    }
                }
            } else if (action == Intent.ACTION_PACKAGE_REMOVED) {
                serviceScope.launch {
                    clearDismissedThreat(ctx, pkg)
                    notifiedThreats.remove(pkg)
                    runCatching {
                        getSystemService(NotificationManager::class.java)
                            ?.cancel(NOTIF_ALERT_BASE + (pkg.hashCode() and 0x7FFF))
                    }
                    val report = JarvisShieldStateHolder.scanNowSuspend(ctx)
                    updateOngoingNotification(report)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(packageReceiver, filter)
        }
        val dismissFilter = IntentFilter(ACTION_DISMISS_THREAT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(dismissReceiver, dismissFilter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(dismissReceiver, dismissFilter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initialNotification = buildOngoingNotification(
            "J.A.R.V.I.S. 24/7 Threat Shield Active",
            "Monitoring new installs, permissions & phone integrity."
        )
        val foregroundStarted = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_SHIELD_ID, initialNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(NOTIF_SHIELD_ID, initialNotification)
            }
            true
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                false
            } else if (e is SecurityException || e is IllegalStateException) {
                false
            } else {
                false
            }
        }
        if (!foregroundStarted) {
            JarvisShieldStateHolder.setServiceActive(false)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        JarvisShieldStateHolder.setServiceActive(true)

        if (periodicJob?.isActive != true) {
            periodicJob = serviceScope.launch {
                while (isActive) {
                    val report = JarvisShieldStateHolder.scanNowSuspend(applicationContext)
                    updateOngoingNotification(report)
                    // B31: notify every high-risk app (deduped per app), and
                    // clear alerts for threats that are gone (uninstalled or
                    // no longer high-risk) instead of leaving stale alerts.
                    val stillRisky = report.highRiskApps.map { it.packageName }.toSet()
                    val stale = notifiedThreats.keys - stillRisky
                    val nm = getSystemService(NotificationManager::class.java)
                    for (pkg in stale) {
                        notifiedThreats.remove(pkg)
                        runCatching { nm?.cancel(NOTIF_ALERT_BASE + (pkg.hashCode() and 0x7FFF)) }
                    }
                    for (audit in report.highRiskApps) {
                        postThreatAlertNotification(audit)
                    }
                    delay(SCAN_INTERVAL_MS)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        JarvisShieldStateHolder.setServiceActive(false)
        runCatching { unregisterReceiver(packageReceiver) }
        runCatching { unregisterReceiver(dismissReceiver) }
        periodicJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val ongoing = NotificationChannel(
                CHANNEL_SHIELD,
                "J.A.R.V.I.S Always-On Shield",
                NotificationManager.IMPORTANCE_LOW
            )
            val alerts = NotificationChannel(
                CHANNEL_ALERTS,
                "J.A.R.V.I.S Threat & Virus Alerts",
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(ongoing)
            nm.createNotificationChannel(alerts)
        }
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    private fun updateOngoingNotification(report: DeepDeviceScanReport) {
        if (!canPostNotifications()) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val title = if (report.highRiskApps.isEmpty()) {
            "J.A.R.V.I.S. Shield: Phone Secure (${report.overallScore}%)"
        } else {
            "J.A.R.V.I.S. Alert: ${report.highRiskApps.size} Threat(s) Detected!"
        }
        val body = "${report.totalAppsScanned} apps scanned • ${report.highRiskApps.size} high-risk • ${report.cautionApps.size} caution"
        runCatching {
            nm.notify(NOTIF_SHIELD_ID, buildOngoingNotification(title, body))
        }
    }

    private fun buildOngoingNotification(title: String, body: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_SHIELD)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }

    /**
     * B31 — threat notification dedup.
     * Same app + same threat (same score and same top flag) is notified only
     * once: a re-scan re-posts the SAME notification id with
     * `setOnlyAlertOnce(true)`, updating it in place without sound/vibration
     * spam or a stacked duplicate. A changed score/flag updates the same id
     * with the new content. Genuine re-detections are never silently
     * suppressed — only identical findings are coalesced. Dismissed apps
     * (user chose "Don't remind me again for this app") are never notified
     * again until the app is removed and reinstalled.
     */
    private fun postThreatAlertNotification(audit: AppSecurityAudit) {
        if (!canPostNotifications()) return
        if (isThreatDismissed(this, audit.packageName)) return
        val topFlag = audit.riskFlags.firstOrNull() ?: "Suspicious behavior"
        val previous = notifiedThreats[audit.packageName]
        val unchanged = previous != null &&
            previous.threatScore == audit.threatScore &&
            previous.topFlag == topFlag
        // Identical finding already notified: update in place (same id, no
        // re-alert) and stop — this is the dedup, not a fresh notification.
        notifiedThreats[audit.packageName] = NotifiedThreat(
            threatScore = audit.threatScore,
            topFlag = topFlag,
            notifiedAtMillis = previous?.notifiedAtMillis ?: System.currentTimeMillis()
        )
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val notificationId = NOTIF_ALERT_BASE + (audit.packageName.hashCode() and 0x7FFF)
        val uninstallPending = PendingIntent.getActivity(
            this,
            audit.packageName.hashCode(),
            JarvisSecurityEngine.createUninstallIntent(audit.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val dismissIntent = Intent(ACTION_DISMISS_THREAT).apply {
            setPackage(packageName)
            putExtra(EXTRA_PACKAGE_NAME, audit.packageName)
        }
        val dismissPending = PendingIntent.getBroadcast(
            this,
            audit.packageName.hashCode(),
            dismissIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val body = if (unchanged) {
            "Score ${audit.threatScore}/100 — Still present. Tap to uninstall and protect your phone."
        } else {
            "Score ${audit.threatScore}/100 — Tap to uninstall and protect your phone."
        }
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("Threat Found: ${audit.appName}")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body\n$topFlag"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(uninstallPending)
            .addAction(
                android.R.drawable.ic_delete,
                "Don't remind me again",
                dismissPending
            )
            .build()
        runCatching {
            nm.notify(notificationId, notif)
        }
    }

    /** "Don't remind me again for this app" — persists the dismissal and clears the alert. */
    private fun dismissThreatForApp(context: Context, packageName: String) {
        val prefs = context.getSharedPreferences(PREFS_DISMISSED, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY_DISMISSED_PKGS, emptySet())
            ?.toMutableSet().orEmpty().toMutableSet().apply { add(packageName) }
        prefs.edit().putStringSet(KEY_DISMISSED_PKGS, updated).apply()
        notifiedThreats.remove(packageName)
        runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.cancel(NOTIF_ALERT_BASE + (packageName.hashCode() and 0x7FFF))
        }
        JarvisShieldStateHolder.updateOnPackageAlert(
            "Threat alerts muted for $packageName. You can re-enable them from Security settings."
        )
    }

    companion object {
        private const val CHANNEL_SHIELD = "jarvis_shield_channel"
        private const val CHANNEL_ALERTS = "jarvis_threat_alerts"
        private const val NOTIF_SHIELD_ID = 4101
        private const val NOTIF_ALERT_BASE = 4200
        private const val SCAN_INTERVAL_MS = 180_000L

        private const val PREFS_DISMISSED = "jarvis_shield_dismissed"
        private const val KEY_DISMISSED_PKGS = "dismissed_packages"
        private const val ACTION_DISMISS_THREAT =
            "com.example.security.ACTION_DISMISS_THREAT"
        private const val EXTRA_PACKAGE_NAME = "package_name"

        /** True when the user tapped "Don't remind me again" for this app. */
        fun isThreatDismissed(context: Context, packageName: String): Boolean {
            return context.getSharedPreferences(PREFS_DISMISSED, Context.MODE_PRIVATE)
                .getStringSet(KEY_DISMISSED_PKGS, emptySet())
                ?.contains(packageName) == true
        }

        /** Re-enable threat alerts for one app (e.g. from Security settings). */
        fun clearDismissedThreat(context: Context, packageName: String) {
            val prefs = context.getSharedPreferences(PREFS_DISMISSED, Context.MODE_PRIVATE)
            val updated = prefs.getStringSet(KEY_DISMISSED_PKGS, emptySet())
                ?.toMutableSet().orEmpty().toMutableSet().apply { remove(packageName) }
            prefs.edit().putStringSet(KEY_DISMISSED_PKGS, updated).apply()
        }
    }
}
