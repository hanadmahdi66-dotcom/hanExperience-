package com.example.service

import android.app.Notification
import android.content.pm.PackageManager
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

object LiquidNotificationState {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    internal fun setConnected(connected: Boolean) {
        _isConnected.value = connected
    }

    fun setError(message: String?) {
        _lastError.value = message
    }
}

/**
 * Listens for real incoming notifications (e.g., Instagram, WhatsApp, Messages)
 * and renders them as compact Liquid Glass banners without blurring the whole phone UI.
 */
class LiquidNotificationService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: GlassPreferencesRepository
    private var latestConfig: GlassConfig = GlassConfig()

    override fun onCreate() {
        super.onCreate()
        repository = GlassPreferencesRepository(applicationContext)
        serviceScope.launch {
            repository.configFlow.collectLatest { config ->
                latestConfig = config
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        LiquidNotificationState.setConnected(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        LiquidNotificationState.setConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        if (!latestConfig.overlayEnabled) return
        if (!OverlayPermissionHelper.canDrawOverlays(this)) return
        if (statusBarNotification.packageName == packageName) return
        if (statusBarNotification.isOngoing) return

        val notification = statusBarNotification.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = bigText.ifEmpty {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        }
        if (title.isBlank() && text.isBlank()) return

        val appName = resolveAppName(statusBarNotification.packageName)
        val iconBitmap = runCatching {
            packageManager.getApplicationIcon(statusBarNotification.packageName)
                .toBitmap(width = 128, height = 128)
        }.getOrNull()

        LiquidNotificationBanner.show(
            context = this,
            payload = LiquidNotificationPayload(
                appName = appName,
                title = title.ifBlank { appName },
                body = text,
                iconBitmap = iconBitmap,
                contentIntent = notification.contentIntent,
            ),
            config = latestConfig,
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
        serviceScope.cancel()
        super.onDestroy()
    }
}
