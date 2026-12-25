package com.example.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.core.NotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationHub {
    private val _activeNotifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val activeNotifications: StateFlow<List<NotificationItem>> = _activeNotifications.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    @Volatile
    private var serviceRef: AbrarNotificationListener? = null

    fun attach(service: AbrarNotificationListener) {
        serviceRef = service
        _connected.value = true
    }

    fun detach() {
        serviceRef = null
        _connected.value = false
    }

    fun updateList(items: List<NotificationItem>) {
        _activeNotifications.value = items
    }

    fun dismiss(key: String) {
        runCatching { serviceRef?.cancelNotification(key) }
    }

    fun clearAll() {
        runCatching { serviceRef?.cancelAllNotifications() }
    }

    fun refresh() {
        serviceRef?.syncNotifications()
    }
}

class AbrarNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationHub.attach(this)
        syncNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationHub.detach()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        syncNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        syncNotifications()
    }

    fun syncNotifications() {
        val list = runCatching { activeNotifications }.getOrNull().orEmpty()
        val pm = packageManager
        val items = list.mapNotNull { sbn ->
            val n = sbn.notification ?: return@mapNotNull null
            if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return@mapNotNull null
            val extras = n.extras ?: return@mapNotNull null
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
            if (title.isBlank() && text.isBlank()) return@mapNotNull null
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            val appName = runCatching {
                val ai = pm.getApplicationInfo(sbn.packageName, 0)
                pm.getApplicationLabel(ai).toString()
            }.getOrDefault(sbn.packageName)

            NotificationItem(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifBlank { appName },
                text = text,
                subText = subText,
                postTime = sbn.postTime,
                groupKey = sbn.groupKey ?: sbn.packageName,
                isClearable = sbn.isClearable
            )
        }.sortedByDescending { it.postTime }

        NotificationHub.updateList(items)
    }
}
