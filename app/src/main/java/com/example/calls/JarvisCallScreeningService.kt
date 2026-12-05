package com.example.calls

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import android.telecom.TelecomManager

/**
 * Slice C — call screening (M41).
 *
 * Blocks calls from numbers on the user's blocklist (SharedPreferences
 * "jarvis_call_blocklist", string-set "numbers"), and — when the user turns
 * it on — unknown callers whose number failed verification
 * ("screen_unknown" boolean, default false).
 *
 * Everything is wrapped in runCatching: on any exception the call is
 * allowed through. Jarvis never silently drops a call it does not
 * understand.
 *
 * NOTE (merge): this service must be declared in AndroidManifest.xml with
 * the BIND_SCREENING_SERVICE permission and the CALL_SCREENING role for
 * the system to deliver calls to it — that declaration lives outside this
 * file and is not added here.
 */
class JarvisCallScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        runCatching {
            val prefs = applicationContext.getSharedPreferences(
                PREFS_BLOCKLIST, Context.MODE_PRIVATE
            )
            val blocklist = prefs.getStringSet(KEY_NUMBERS, emptySet()) ?: emptySet()
            val screenUnknown = prefs.getBoolean(KEY_SCREEN_UNKNOWN, false)
            val number = details.handle?.schemeSpecificPart ?: ""
            // getCallerNumberVerificationStatus() exists from API 30; on
            // older phones verification is unavailable, so an unknown
            // caller counts as unverified when screening is turned on.
            val verified = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                details.callerNumberVerificationStatus ==
                    Connection.VERIFICATION_STATUS_PASSED
            } else {
                false
            }
            val blocked = number.isNotBlank() &&
                (number in blocklist || (screenUnknown && !verified))
            if (blocked) {
                respondToCall(
                    details,
                    CallScreeningService.CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                )
            } else {
                respondToCall(
                    details,
                    CallScreeningService.CallResponse.Builder()
                        .setDisallowCall(false)
                        .setRejectCall(false)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                )
            }
        }.onFailure {
            // Never fail closed: if anything goes wrong, let the call ring.
            runCatching {
                respondToCall(
                    details,
                    CallScreeningService.CallResponse.Builder()
                        .setDisallowCall(false)
                        .setRejectCall(false)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                )
            }
        }
    }

    companion object {
        const val PREFS_BLOCKLIST = "jarvis_call_blocklist"
        const val KEY_NUMBERS = "numbers"
        const val KEY_SCREEN_UNKNOWN = "screen_unknown"

        /** Opens the system screen where the user picks the call-screening app. */
        fun openScreeningSettings(context: Context) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }

        /** Best effort: true when this phone has a TelecomManager at all. */
        fun isScreeningRoleAvailable(context: Context): Boolean {
            return runCatching {
                context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager != null
            }.getOrDefault(false)
        }
    }
}
