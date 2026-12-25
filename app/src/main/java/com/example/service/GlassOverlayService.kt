package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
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
import java.util.function.Consumer

object GlassOverlayState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _crossWindowBlurActive = MutableStateFlow(false)
    val crossWindowBlurActive: StateFlow<Boolean> = _crossWindowBlurActive.asStateFlow()

    internal fun setRunning(running: Boolean) {
        _isRunning.value = running
    }

    internal fun setCrossWindowBlurActive(active: Boolean) {
        _crossWindowBlurActive.value = active
    }
}

class GlassOverlayService : Service() {

    companion object {
        private const val TAG = "GlassOverlayService"
        private const val CHANNEL_ID = "glass_blur_overlay_channel"
        private const val NOTIFICATION_ID = 4107

        const val ACTION_START = "com.example.action.START_GLASS_OVERLAY"
        const val ACTION_STOP = "com.example.action.STOP_GLASS_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, GlassOverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, GlassOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: GlassPreferencesRepository
    private var windowManager: WindowManager? = null
    private var overlayView: GlassOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var blurEnabledListener: Consumer<Boolean>? = null
    private var latestConfig: GlassConfig = GlassConfig()

    override fun onCreate() {
        super.onCreate()
        repository = GlassPreferencesRepository(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        createNotificationChannel()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val listener = Consumer<Boolean> { enabled ->
                GlassOverlayState.setCrossWindowBlurActive(enabled)
                applyOverlayParams(latestConfig, enabled)
            }
            blurEnabledListener = listener
            windowManager?.addCrossWindowBlurEnabledListener(mainExecutor, listener)
            GlassOverlayState.setCrossWindowBlurActive(
                windowManager?.isCrossWindowBlurEnabled == true
            )
        }

        serviceScope.launch {
            repository.configFlow.collectLatest { config ->
                latestConfig = config
                overlayView?.updateConfig(config)
                val blurEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    windowManager?.isCrossWindowBlurEnabled == true
                } else {
                    false
                }
                applyOverlayParams(config, blurEnabled)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    repository.setOverlayEnabled(false)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            else -> {
                if (!OverlayPermissionHelper.canDrawOverlays(this)) {
                    serviceScope.launch { repository.setOverlayEnabled(false) }
                    stopSelf()
                    return START_NOT_STICKY
                }
                promoteToForeground()
                attachOverlayIfNeeded()
                GlassOverlayState.setRunning(true)
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun attachOverlayIfNeeded() {
        if (overlayView != null) return
        val wm = windowManager ?: return

        val view = GlassOverlayView(this).apply {
            updateConfig(latestConfig)
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val blurEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            wm.isCrossWindowBlurEnabled
        } else {
            false
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            buildWindowFlags(blurEnabled && latestConfig.blurRadius > 0),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurEnabled) {
                blurBehindRadius = latestConfig.blurRadius
            }
        }

        try {
            wm.addView(view, params)
            overlayView = view
            layoutParams = params
            GlassOverlayState.setCrossWindowBlurActive(blurEnabled && latestConfig.blurRadius > 0)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to add glass overlay view", e)
            serviceScope.launch { repository.setOverlayEnabled(false) }
            stopSelf()
        }
    }

    private fun applyOverlayParams(config: GlassConfig, crossWindowBlurEnabled: Boolean) {
        val wm = windowManager ?: return
        val view = overlayView ?: return
        val params = layoutParams ?: return

        val shouldBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            crossWindowBlurEnabled &&
            config.blurRadius > 0

        params.flags = buildWindowFlags(shouldBlur)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.blurBehindRadius = if (shouldBlur) config.blurRadius else 0
        }

        GlassOverlayState.setCrossWindowBlurActive(shouldBlur)

        try {
            wm.updateViewLayout(view, params)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to update glass overlay layout", e)
        }
    }

    private fun buildWindowFlags(includeBlurBehind: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        if (includeBlurBehind && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        }
        return flags
    }

    private fun detachOverlay() {
        val view = overlayView ?: return
        try {
            windowManager?.removeViewImmediate(view)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to remove overlay view cleanly", e)
        } finally {
            overlayView = null
            layoutParams = null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, GlassOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_glass)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                getString(R.string.notification_action_turn_off),
                stopPendingIntent,
            )
            .build()
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blurEnabledListener?.let { listener ->
                windowManager?.removeCrossWindowBlurEnabledListener(listener)
            }
            blurEnabledListener = null
        }
        detachOverlay()
        GlassOverlayState.setRunning(false)
        GlassOverlayState.setCrossWindowBlurActive(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
