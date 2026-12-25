package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.GlassPreferencesRepository
import com.example.data.InstalledAppItem
import com.example.data.InstalledAppsRepository
import com.example.model.GlassConfig
import com.example.model.SurfaceTone
import com.example.service.LiquidNotificationBanner
import com.example.service.LiquidNotificationPayload
import com.example.service.LiquidNotificationState
import com.example.service.OverlayPermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    WELCOME,
    PERMISSIONS,
    CONTROL,
}

data class GlassUiState(
    val isReady: Boolean = false,
    val destination: AppDestination = AppDestination.WELCOME,
    val config: GlassConfig = GlassConfig(),
    val previewApps: List<InstalledAppItem> = emptyList(),
    val hasNotificationAccess: Boolean = false,
    val canDrawOverlays: Boolean = false,
    val isListenerConnected: Boolean = false,
    val hardwareBlurSupported: Boolean = false,
    val applyFeedback: String? = null,
    val applyError: String? = null,
) {
    val hasAllRequiredPermissions: Boolean
        get() = hasNotificationAccess && canDrawOverlays

    val isLiquidNotificationsActive: Boolean
        get() = config.overlayEnabled && hasAllRequiredPermissions
}

class GlassViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GlassPreferencesRepository(application.applicationContext)
    private val appsRepository = InstalledAppsRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        GlassUiState(
            hardwareBlurSupported = OverlayPermissionHelper.isCrossWindowBlurSupported(application)
        )
    )
    val uiState: StateFlow<GlassUiState> = _uiState.asStateFlow()

    private var explicitPermissionsView = false

    init {
        refreshPermissions()
        viewModelScope.launch {
            val installed = appsRepository.loadLaunchableApps()
            // Prefer Instagram first for the preview if installed on the device
            val sortedForPreview = installed.sortedByDescending {
                it.packageName.contains("instagram", ignoreCase = true)
            }.take(4)
            _uiState.update { it.copy(previewApps = sortedForPreview) }
        }
        viewModelScope.launch {
            combine(
                repository.configFlow,
                LiquidNotificationState.isConnected,
                LiquidNotificationState.lastError,
            ) { config, isConnected, lastError ->
                Triple(config, isConnected, lastError)
            }.collect { (config, isConnected, lastError) ->
                val app = getApplication<Application>()
                val notifAccess = OverlayPermissionHelper.hasNotificationListenerAccess(app)
                val overlayGranted = OverlayPermissionHelper.canDrawOverlays(app)
                val blurSupported = OverlayPermissionHelper.isCrossWindowBlurSupported(app)
                val destination = resolveDestination(
                    hasStarted = config.hasStartedExperience,
                    allGranted = notifAccess && overlayGranted,
                    explicitPermissions = explicitPermissionsView,
                )
                _uiState.update {
                    it.copy(
                        isReady = true,
                        destination = destination,
                        config = config,
                        hasNotificationAccess = notifAccess,
                        canDrawOverlays = overlayGranted,
                        isListenerConnected = isConnected,
                        hardwareBlurSupported = blurSupported,
                        applyError = lastError?.let { err ->
                            app.getString(R.string.applied_error_prefix, err)
                        },
                    )
                }
            }
        }
    }

    private fun resolveDestination(
        hasStarted: Boolean,
        allGranted: Boolean,
        explicitPermissions: Boolean,
    ): AppDestination {
        return when {
            !hasStarted -> AppDestination.WELCOME
            explicitPermissions || !allGranted -> AppDestination.PERMISSIONS
            else -> AppDestination.CONTROL
        }
    }

    fun onStartExperience() {
        val app = getApplication<Application>()
        val notifAccess = OverlayPermissionHelper.hasNotificationListenerAccess(app)
        val overlayGranted = OverlayPermissionHelper.canDrawOverlays(app)
        val allGranted = notifAccess && overlayGranted

        viewModelScope.launch {
            repository.setHasStartedExperience(true)
            explicitPermissionsView = !allGranted
            _uiState.update {
                it.copy(
                    hasNotificationAccess = notifAccess,
                    canDrawOverlays = overlayGranted,
                    destination = if (allGranted) AppDestination.CONTROL else AppDestination.PERMISSIONS,
                )
            }
        }
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        val notifAccess = OverlayPermissionHelper.hasNotificationListenerAccess(app)
        val overlayGranted = OverlayPermissionHelper.canDrawOverlays(app)
        val blurSupported = OverlayPermissionHelper.isCrossWindowBlurSupported(app)
        val allGranted = notifAccess && overlayGranted

        if (allGranted && explicitPermissionsView) {
            explicitPermissionsView = false
        }

        _uiState.update { state ->
            val destination = if (!state.isReady) {
                state.destination
            } else {
                resolveDestination(
                    hasStarted = state.config.hasStartedExperience,
                    allGranted = allGranted,
                    explicitPermissions = explicitPermissionsView,
                )
            }
            state.copy(
                hasNotificationAccess = notifAccess,
                canDrawOverlays = overlayGranted,
                hardwareBlurSupported = blurSupported,
                destination = destination,
            )
        }
    }

    fun onContinueFromPermissions() {
        val app = getApplication<Application>()
        val allGranted = OverlayPermissionHelper.hasNotificationListenerAccess(app) &&
            OverlayPermissionHelper.canDrawOverlays(app)
        if (!allGranted) return
        explicitPermissionsView = false
        _uiState.update { it.copy(destination = AppDestination.CONTROL) }
    }

    fun onOpenPermissionsScreen() {
        explicitPermissionsView = true
        _uiState.update { it.copy(destination = AppDestination.PERMISSIONS) }
    }

    fun onBackFromPermissions() {
        val state = _uiState.value
        if (state.hasAllRequiredPermissions) {
            explicitPermissionsView = false
            _uiState.update { it.copy(destination = AppDestination.CONTROL) }
        } else {
            explicitPermissionsView = false
            viewModelScope.launch { repository.setHasStartedExperience(false) }
            _uiState.update { it.copy(destination = AppDestination.WELCOME) }
        }
    }

    fun toggleLiquidNotifications(enabled: Boolean) {
        val app = getApplication<Application>()
        if (enabled && (!OverlayPermissionHelper.hasNotificationListenerAccess(app) ||
                !OverlayPermissionHelper.canDrawOverlays(app))
        ) {
            onOpenPermissionsScreen()
            return
        }
        val updated = _uiState.value.config.copy(overlayEnabled = enabled)
        viewModelScope.launch { repository.saveFullConfig(updated) }
        if (!enabled) {
            LiquidNotificationBanner.dismissImmediate()
            _uiState.update { it.copy(applyFeedback = null, applyError = null) }
        }
    }

    fun onApplyChanges() {
        val app = getApplication<Application>()
        if (!OverlayPermissionHelper.hasNotificationListenerAccess(app) ||
            !OverlayPermissionHelper.canDrawOverlays(app)
        ) {
            onOpenPermissionsScreen()
            return
        }
        val updated = _uiState.value.config.copy(overlayEnabled = true)
        LiquidNotificationState.setError(null)
        viewModelScope.launch { repository.saveFullConfig(updated) }
        _uiState.update {
            it.copy(
                config = updated,
                applyFeedback = app.getString(R.string.applied_feedback_live),
                applyError = null,
            )
        }
        showPreviewBanner()
    }

    fun showPreviewBanner() {
        val app = getApplication<Application>()
        if (!OverlayPermissionHelper.canDrawOverlays(app)) {
            onOpenPermissionsScreen()
            return
        }
        val sampleApp = _uiState.value.previewApps.firstOrNull()
        val iconBitmap: Bitmap? = runCatching { sampleApp?.icon?.asAndroidBitmap() }.getOrNull()
        val appName = sampleApp?.label ?: app.getString(R.string.preview_sample_app)

        LiquidNotificationBanner.show(
            context = app,
            payload = LiquidNotificationPayload(
                appName = appName,
                title = app.getString(R.string.preview_sample_title),
                body = app.getString(R.string.preview_sample_body),
                iconBitmap = iconBitmap,
                contentIntent = null,
            ),
            config = _uiState.value.config,
        )
    }

    fun updateBlurRadius(radius: Int) {
        _uiState.update {
            it.copy(config = it.config.copy(blurRadius = radius), applyFeedback = null)
        }
        viewModelScope.launch { repository.setBlurRadius(radius) }
    }

    fun updateTintAlpha(alpha: Float) {
        _uiState.update {
            it.copy(config = it.config.copy(tintAlpha = alpha), applyFeedback = null)
        }
        viewModelScope.launch { repository.setTintAlpha(alpha) }
    }

    fun updateIconContrast(contrast: Float) {
        _uiState.update {
            it.copy(config = it.config.copy(iconContrast = contrast), applyFeedback = null)
        }
        viewModelScope.launch { repository.setIconContrast(contrast) }
    }

    fun updateSurfaceTone(tone: SurfaceTone) {
        _uiState.update {
            it.copy(config = it.config.copy(surfaceTone = tone), applyFeedback = null)
        }
        viewModelScope.launch { repository.setSurfaceTone(tone) }
    }

    fun toggleEdgeGlow(enabled: Boolean) {
        _uiState.update {
            it.copy(config = it.config.copy(edgeGlowEnabled = enabled), applyFeedback = null)
        }
        viewModelScope.launch { repository.setEdgeGlowEnabled(enabled) }
    }
}
