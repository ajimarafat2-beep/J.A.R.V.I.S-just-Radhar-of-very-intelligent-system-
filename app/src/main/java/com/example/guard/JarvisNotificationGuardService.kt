package com.example.guard

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Real-Time Notification Security Guard:
 * Inspects incoming SMS/chat/payment notifications locally offline & online
 * to detect phishing links, fake OTP/PIN urgency, and brand impersonation.
 */
class JarvisNotificationGuardService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        JarvisGuardCoordinator.setNotificationListenerConnected(true)
    }

    override fun onListenerDisconnected() {
        JarvisGuardCoordinator.setNotificationListenerConnected(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBar = sbn ?: return
        val pkg = statusBar.packageName ?: return
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return
        val notif = statusBar.notification ?: return
        if ((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notif.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val body = bigText ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        JarvisGuardCoordinator.evaluateNotificationContent(
            context = applicationContext,
            packageName = pkg,
            title = title,
            body = body
        )
    }
}
