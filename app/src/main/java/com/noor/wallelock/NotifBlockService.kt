package com.noor.wallelock

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Hides notifications of "masked" apps. */
class NotifBlockService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName in Prefs.masked(this)) {
            try {
                cancelNotification(sbn.key)
            } catch (_: Exception) {
            }
        }
    }

    override fun onListenerConnected() {
        try {
            activeNotifications?.forEach { onNotificationPosted(it) }
        } catch (_: Exception) {
        }
    }
}
