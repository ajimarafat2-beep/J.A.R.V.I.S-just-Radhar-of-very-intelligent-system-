package com.example.guard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.agent.OfflineActionEngine
import com.example.security.ThreatLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JarvisGuardCoordinatorTest {

    @Test
    fun evaluateCallerRisk_flagsSuspiciousPrefixAndCallWaiting() {
        val scamWait = JarvisGuardCoordinator.evaluateCallerRisk("+88212345678", isCallWaiting = true)
        assertEquals(ThreatLevel.HIGH_RISK, scamWait.riskLevel)
        assertTrue(scamWait.summary.contains("Call-Waiting", ignoreCase = true))

        val normalCallWaiting = JarvisGuardCoordinator.evaluateCallerRisk("01712345678", isCallWaiting = true)
        assertEquals(ThreatLevel.CAUTION, normalCallWaiting.riskLevel)

        val safeDirect = JarvisGuardCoordinator.evaluateCallerRisk("01712345678", isCallWaiting = false)
        assertEquals(ThreatLevel.SAFE, safeDirect.riskLevel)
    }

    @Test
    fun evaluateNotificationContent_flagsOtpPhishingAndRecordsAlert() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JarvisGuardCoordinator.clearAllAlerts(context)

        JarvisGuardCoordinator.evaluateNotificationContent(
            context = context,
            packageName = "com.external.messaging",
            title = "Urgent Bank Verification",
            body = "Your account will be suspended! Send OTP code immediately at http://bit.ly/verify-now"
        )

        val state = JarvisGuardCoordinator.state.value
        assertTrue(state.recentAlerts.isNotEmpty())
        val alert = state.recentAlerts.first()
        assertEquals("NOTIFICATION", alert.sourceType)
        assertTrue(alert.riskLevel != ThreatLevel.SAFE.name)
    }

    @Test
    fun offlineActionEngine_treatsHiAsPureGreetingNeverLaunchingApp() {
        assertTrue(OfflineActionEngine.isPureGreetingOrSmallTalk("hi"))
        assertTrue(OfflineActionEngine.isPureGreetingOrSmallTalk("Hello!"))
        assertTrue(OfflineActionEngine.isPureGreetingOrSmallTalk("হাই"))
        assertFalse(OfflineActionEngine.isPureGreetingOrSmallTalk("open youtube"))
    }
}
