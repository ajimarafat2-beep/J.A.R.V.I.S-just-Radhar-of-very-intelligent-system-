package com.example.agent

import android.app.KeyguardManager
import android.content.Context
import android.telephony.TelephonyManager
import com.example.settings.JarvisSettings

/**
 * Safety Center (M26 / M27 / M28 / M30): scam-pattern checks, anti-theft
 * status, and the write-actions safety gate.
 */

// ---------------------------------------------------------------------------
// Scam patterns (M27)
// ---------------------------------------------------------------------------

data class ScamPattern(
    val name: String,
    val description: String,
    val keywords: List<String>
)

object JarvisScamPatterns {

    val patterns: List<ScamPattern> = listOf(
        ScamPattern(
            name = "Fake customer care / refund / KYC blocked",
            description = "A caller or message claims your bank account, KYC or refund is blocked and asks you to install an app or share details. Banks never ask for this over a call.",
            keywords = listOf(
                "customer care", "kyc blocked", "kyc expired", "account blocked",
                "refund", "kyc update", "account will be closed", "verify your kyc",
                "কাস্টমার কেয়ার", "কেওয়াইসি", "অ্যাকাউন্ট বন্ধ", "রিফান্ড", "ব্যাংক"
            )
        ),
        ScamPattern(
            name = "Aadhaar / SIM-swap / OTP theft",
            description = "Someone asks for your Aadhaar number, SIM details or an OTP to \"verify\" you. Sharing an OTP hands over your account.",
            keywords = listOf(
                "aadhaar", "otp", "sim swap", "share otp", "send otp", "verification code",
                "আধার", "ওটিপি", "সিম", "যাচাইকরণ কোড"
            )
        ),
        ScamPattern(
            name = "Call-forwarding codes (*21* / **21*)",
            description = "You are told to dial *21* or **21* followed by a number. That forwards all your calls — including OTP calls — to the scammer.",
            keywords = listOf(
                "*21*", "**21*", "call forwarding", "dial *21", "forward your calls",
                "কল ফরওয়ার্ড", "*২১*"
            )
        ),
        ScamPattern(
            name = "UPI OTP / \"send OTP\" payment scam",
            description = "A buyer or seller asks you to share a UPI OTP or approve a collect request to \"receive\" money. Real payments never need your OTP.",
            keywords = listOf(
                "upi otp", "send otp", "upi pin", "collect request", "approve payment",
                "ইউপিআই", "ওটিপি পাঠান", "পিন"
            )
        ),
        ScamPattern(
            name = "Gmail third-party access grant",
            description = "A link asks you to grant a third-party app access to your Gmail. That app can then read your mail — including password resets and OTPs.",
            keywords = listOf(
                "grant access", "third-party access", "allow gmail access",
                "sign in with google", "connect your gmail", "gmail access",
                "জিমেইল", "অ্যাক্সেস দিন"
            )
        )
    )

    fun checkScam(text: String): List<ScamPattern> {
        val lower = text.lowercase()
        if (lower.isBlank()) return emptyList()
        return patterns.filter { pattern ->
            pattern.keywords.any { keyword -> lower.contains(keyword.lowercase()) }
        }
    }
}

// ---------------------------------------------------------------------------
// Anti-theft status (M26)
// ---------------------------------------------------------------------------

object JarvisAntiTheft {

    fun deviceSecure(context: Context): Boolean {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            ?: return false
        return keyguard.isDeviceSecure
    }

    fun simStateText(context: Context): String {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return "Unknown"
        return when (telephony.simState) {
            TelephonyManager.SIM_STATE_READY -> "Ready"
            TelephonyManager.SIM_STATE_ABSENT -> "Absent"
            TelephonyManager.SIM_STATE_PIN_REQUIRED,
            TelephonyManager.SIM_STATE_PUK_REQUIRED,
            TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "Locked"
            else -> "Unknown"
        }
    }

    fun findHubInstalled(context: Context): Boolean = runCatching {
        // Google Find Hub (formerly Find My Device).
        context.packageManager.getPackageInfo("com.google.android.apps.adm", 0)
        true
    }.getOrElse { false }

    fun appLockOn(settings: JarvisSettings): Boolean = settings.appLockEnabled
}

// ---------------------------------------------------------------------------
// Write-actions safety gate (M28)
// ---------------------------------------------------------------------------

object JarvisSafetyGate {

    private const val PREFS_NAME = "jarvis_ai_settings"
    private const val KEY_WRITE_ACTIONS = "write_actions_enabled"

    private val WRITE_VERBS = listOf("send", "delete", "pay", "uninstall", "transfer")

    fun isWriteAllowed(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_WRITE_ACTIONS, false)

    /**
     * Returns null when the action may proceed; otherwise a plain-language
     * refusal for the user. Non-write actions always return null.
     */
    fun guardWrite(context: Context, action: String): String? {
        if (isWriteAllowed(context)) return null
        val lower = action.lowercase()
        return if (WRITE_VERBS.any { lower.contains(it) }) {
            "Write actions are off, Sir — enable them in Jarvis Lab → Safety → Allow write actions."
        } else {
            null
        }
    }
}
