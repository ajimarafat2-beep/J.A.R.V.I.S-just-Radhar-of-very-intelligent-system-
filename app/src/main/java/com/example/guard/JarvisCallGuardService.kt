package com.example.guard

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.security.ThreatLevel

/**
 * Real-Time Call Screening Service (Android 10+ / API 29+) that evaluates incoming calls
 * including Call-Waiting without requiring restricted READ_CALL_LOG permissions.
 */
@RequiresApi(Build.VERSION_CODES.Q)
class JarvisCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart
            ?: callDetails.callerDisplayName
            ?: "Unknown Number"

        val wasOffHook = JarvisGuardCoordinator.state.value.isInActivePhoneCall
        val eval = JarvisGuardCoordinator.evaluateCallerRisk(number, isCallWaiting = wasOffHook)

        JarvisGuardCoordinator.onCallStateUpdate(
            context = applicationContext,
            isOffHook = wasOffHook,
            isRinging = true,
            incomingNumber = number
        )

        val response = CallResponse.Builder()
            .setDisallowCall(false) // Never auto-block calls silently; warn the user clearly
            .setRejectCall(false)
            .setSilenceCall(eval.riskLevel == ThreatLevel.HIGH_RISK)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }
}

/**
 * Cross-version Call & Call-Waiting Monitor supporting Android 8.0 (API 26) through Android 16 (API 36).
 * Only registers when READ_PHONE_STATE is explicitly granted by the user.
 */
class JarvisCallStateMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val telephonyManager = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private var legacyListener: Any? = null
    private var modernCallback: Any? = null
    private var registered = false

    fun startIfPermitted() {
        val tm = telephonyManager ?: return
        if (registered) return
        val granted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                registerModernCallback(tm)
            } else {
                registerLegacyListener(tm)
            }
            registered = true
            JarvisGuardCoordinator.setCallMonitorActive(true)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun registerModernCallback(tm: TelephonyManager) {
        val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) {
                JarvisGuardCoordinator.onCallStateUpdate(
                    context = appContext,
                    isOffHook = state == TelephonyManager.CALL_STATE_OFFHOOK,
                    isRinging = state == TelephonyManager.CALL_STATE_RINGING,
                    incomingNumber = null
                )
            }
        }
        tm.registerTelephonyCallback(appContext.mainExecutor, cb)
        modernCallback = cb
    }

    @Suppress("DEPRECATION")
    private fun registerLegacyListener(tm: TelephonyManager) {
        val listener = object : PhoneStateListener() {
            @Deprecated("Deprecated in Java")
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                JarvisGuardCoordinator.onCallStateUpdate(
                    context = appContext,
                    isOffHook = state == TelephonyManager.CALL_STATE_OFFHOOK,
                    isRinging = state == TelephonyManager.CALL_STATE_RINGING,
                    incomingNumber = phoneNumber
                )
            }
        }
        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        legacyListener = listener
    }

    fun stop() {
        val tm = telephonyManager ?: return
        if (!registered) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && modernCallback != null) {
                tm.unregisterTelephonyCallback(modernCallback as TelephonyCallback)
            } else if (legacyListener != null) {
                @Suppress("DEPRECATION")
                tm.listen(legacyListener as PhoneStateListener, PhoneStateListener.LISTEN_NONE)
            }
        }
        registered = false
        JarvisGuardCoordinator.setCallMonitorActive(false)
    }
}
