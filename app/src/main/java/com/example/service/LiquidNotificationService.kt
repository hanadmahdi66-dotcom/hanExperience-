package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import com.example.data.GlassPreferencesRepository
import com.example.model.GlassConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class ActiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val body: String,
    val postTime: Long,
    val iconBitmap: Bitmap?,
    val contentIntent: PendingIntent?,
)

data class NotificationGroup(
    val packageName: String,
    val appName: String,
    val iconBitmap: Bitmap?,
    val items: List<ActiveNotificationItem>,
) {
    val latestTime: Long get() = items.maxOfOrNull { it.postTime } ?: 0L
}

object LiquidNotificationState {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _notificationGroups = MutableStateFlow<List<NotificationGroup>>(emptyList())
    val notificationGroups: StateFlow<List<NotificationGroup>> = _notificationGroups.asStateFlow()

    internal var serviceRef: LiquidNotificationService? = null

    internal fun setConnected(connected: Boolean) {
        _isConnected.value = connected
    }

    internal fun updateGroups(groups: List<NotificationGroup>) {
        _notificationGroups.value = groups
    }

    fun setError(message: String?) {
        _lastError.value = message
    }

    fun dismissNotification(key: String) {
        runCatching { serviceRef?.cancelNotification(key) }
    }

    fun clearAllNotifications() {
        runCatching { serviceRef?.cancelAllNotifications() }
    }
}

/**
 * Listens for real incoming notifications (e.g., Instagram, WhatsApp, Messages),
 * renders them as compact Liquid Glass banners, and powers the grouped Notification Center.
 */
class LiquidNotificationService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: GlassPreferencesRepository
    private var latestConfig: GlassConfig = GlassConfig()

    override fun onCreate() {
        super.onCreate()
        LiquidNotificationState.serviceRef = this
        repository = GlassPreferencesRepository(applicationContext)
        serviceScope.launch {
            repository.configFlow.collectLatest { config ->
                latestConfig = config
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        LiquidNotificationState.serviceRef = this
        LiquidNotificationState.setConnected(true)
        syncActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        LiquidNotificationState.setConnected(false)
        LiquidNotificationState.updateGroups(emptyList())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        syncActiveNotifications()
        val statusBarNotification = sbn ?: return
        if (!latestConfig.overlayEnabled) return
        if (!OverlayPermissionHelper.canDrawOverlays(this)) return
        val item = toActiveItem(statusBarNotification) ?: return

        LiquidNotificationBanner.show(
            context = this,
            payload = LiquidNotificationPayload(
                appName = item.appName,
                title = item.title,
                body = item.body,
                iconBitmap = item.iconBitmap,
                contentIntent = item.contentIntent,
            ),
            config = latestConfig,
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncActiveNotifications()
    }

    private fun syncActiveNotifications() {
        val raw = runCatching { activeNotifications }.getOrNull().orEmpty()
        val grouped = raw
            .mapNotNull { toActiveItem(it) }
            .groupBy { it.packageName }
            .map { (pkg, items) ->
                val sortedItems = items.sortedByDescending { it.postTime }
                NotificationGroup(
                    packageName = pkg,
                    appName = sortedItems.first().appName,
                    iconBitmap = sortedItems.first().iconBitmap,
                    items = sortedItems,
                )
            }
            .sortedByDescending { it.latestTime }
        LiquidNotificationState.updateGroups(grouped)
    }

    private fun toActiveItem(sbn: StatusBarNotification): ActiveNotificationItem? {
        if (sbn.packageName == packageName) return null
        if (sbn.isOngoing) return null

        val notification = sbn.notification ?: return null
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        val extras = notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = bigText.ifEmpty {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        }
        if (title.isBlank() && text.isBlank()) return null

        val appName = resolveAppName(sbn.packageName)
        val iconBitmap = runCatching {
            packageManager.getApplicationIcon(sbn.packageName)
                .toBitmap(width = 128, height = 128)
        }.getOrNull()

        return ActiveNotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = title.ifBlank { appName },
            body = text,
            postTime = sbn.postTime,
            iconBitmap = iconBitmap,
            contentIntent = notification.contentIntent,
        )
    }

    private fun resolveAppName(pkg: String): String {
        return runCatching {
            val appInfo = packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    override fun onDestroy() {
        LiquidNotificationBanner.dismissImmediate()
        LiquidNotificationState.setConnected(false)
        LiquidNotificationState.serviceRef = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
