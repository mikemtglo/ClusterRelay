package com.example.clusterrelay

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MapsNotificationListener : NotificationListenerService() {

    private val MAPS = "com.google.android.apps.maps"

    override fun onListenerConnected() {
        try { activeNotifications?.forEach { handle(it) } } catch (_: Exception) {}
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn)

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == MAPS && isNav(sbn.notification)) {
            NavState.update(false, "", "", "", "")
        }
    }

    private fun isNav(n: Notification): Boolean =
        (n.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            n.category == Notification.CATEGORY_NAVIGATION

    private fun handle(sbn: StatusBarNotification) {
        if (sbn.packageName != MAPS) return
        val n = sbn.notification
        if (!isNav(n)) return
        val e = n.extras
        val title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = e.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val sub = e.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val raw = "title=$title\ntext=$text\nsub=$sub\ncategory=${n.category}\nflags=${n.flags}"
        NavState.update(true, title, text, sub, raw)
    }
}
