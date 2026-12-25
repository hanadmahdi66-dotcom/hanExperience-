package com.example.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GlassPreferencesRepository
import com.example.model.GlassConfig
import com.example.model.SurfaceTone
import com.example.service.GlassOverlayService
import com.example.service.GlassOverlayState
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
    val canDrawOverlays: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isOverlayRunning: Boolean = false,
    val isCrossWindowBlurActive: Boolean = false,
    val needsNotificationPrompt: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
)

class GlassViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GlassPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(GlassUiState())
    val uiState: StateFlow<GlassUiState> = _uiState.asStateFlow()

    private var explicitPermissionsView = false

    init {
        refreshPermissions()
        viewModelScope.launch {
            combine(
                repository.configFlow,
                GlassOverlayState.isRunning,
                GlassOverlayState.crossWindowBlurActive,
            ) { config, isRunning, blurActive ->
                Triple(config, isRunning, blurActive)
            }.collect { (config, isRunning, blurActive) ->
                val app = getApplication<Application>()
                val overlayGranted = OverlayPermissionHelper.canDrawOverlays(app)
                val notifGranted = OverlayPermissionHelper.hasNotificationPermission(app)
                val destination = resolveDestination(
                    hasStarted = config.hasStartedExperience,
                    overlayGranted = overlayGranted,
                    explicitPermissions = explicitPermissionsView,
                )
                _uiState.update {
                    it.copy(
                        isReady = true,
                        destination = destination,
                        config = config,
                        canDrawOverlays = overlayGranted,
                        hasNotificationPermission = notifGranted,
                        isOverlayRunning = isRunning,
                        isCrossWindowBlurActive = blurActive,
                    )
                }
            }
        }
    }

    private fun resolveDestination(
        hasStarted: Boolean,
        overlayGranted: Boolean,
        explicitPermissions: Boolean,
    ): AppDestination {
        return when {
            !hasStarted -> AppDestination.WELCOME
            explicitPermissions || !overlayGranted -> AppDestination.PERMISSIONS
            else -> AppDestination.CONTROL
        }
    }

    fun onStartExperience() {
        val app = getApplication<Application>()
        val overlayGranted = OverlayPermissionHelper.canDrawOverlays(app)
        val notifGranted = OverlayPermissionHelper.hasNotificationPermission(app)
        val needsNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted

        viewModelScope.launch {
            repository.setHasStartedExperience(true)
            explicitPermissionsView = !overlayGranted || needsNotif
            _uiState.update {
                it.copy(
                    canDrawOverlays = overlayGranted,
                    hasNotificationPermission = notifGranted,
                    destination = if (!overlayGranted || needsNotif) {
                        AppDestination.PERMISSIONS
                    } else {
                        AppDestination.CONTROL
                    },
                )
            }
        }
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        val overlayGranted = OverlayPermissionHelper.canDrawOverlays(app)
        val notifGranted = OverlayPermissionHelper.hasNotificationPermission(app)

        if (overlayGranted && explicitPermissionsView &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notifGranted)
        ) {
            explicitPermissionsView = false
        }

        _uiState.update { state ->
            val destination = if (!state.isReady) {
                state.destination
            } else {
                resolveDestination(
                    hasStarted = state.config.hasStartedExperience,
                    overlayGranted = overlayGranted,
                    explicitPermissions = explicitPermissionsView,
                )
            }
            state.copy(
                canDrawOverlays = overlayGranted,
                hasNotificationPermission = notifGranted,
                destination = destination,
            )
        }

        if (!overlayGranted && GlassOverlayState.isRunning.value) {
            GlassOverlayService.stop(app)
        }
    }

    fun onContinueFromPermissions() {
        val app = getApplication<Application>()
        val overlayGranted = OverlayPermissionHelper.canDrawOverlays(app)
        if (!overlayGranted) return
        explicitPermissionsView = false
        _uiState.update { it.copy(destination = AppDestination.CONTROL) }
    }

    fun onOpenPermissionsScreen() {
        explicitPermissionsView = true
        _uiState.update { it.copy(destination = AppDestination.PERMISSIONS) }
    }

    fun onBackFromPermissions() {
        val state = _uiState.value
        if (state.canDrawOverlays) {
            explicitPermissionsView = false
            _uiState.update { it.copy(destination = AppDestination.CONTROL) }
        } else {
            explicitPermissionsView = false
            viewModelScope.launch {
                repository.setHasStartedExperience(false)
            }
            _uiState.update { it.copy(destination = AppDestination.WELCOME) }
        }
    }

    fun toggleOverlay(enabled: Boolean) {
        val app = getApplication<Application>()
        if (enabled && !OverlayPermissionHelper.canDrawOverlays(app)) {
            onOpenPermissionsScreen()
            return
        }
        viewModelScope.launch {
            repository.setOverlayEnabled(enabled)
            if (enabled) {
                GlassOverlayService.start(app)
            } else {
                GlassOverlayService.stop(app)
            }
        }
    }

    fun updateBlurRadius(radius: Int) {
        viewModelScope.launch {
            repository.setBlurRadius(radius)
        }
    }

    fun updateTintAlpha(alpha: Float) {
        viewModelScope.launch {
            repository.setTintAlpha(alpha)
        }
    }

    fun updateSurfaceTone(tone: SurfaceTone) {
        viewModelScope.launch {
            repository.setSurfaceTone(tone)
        }
    }

    fun toggleEdgeGlow(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEdgeGlowEnabled(enabled)
        }
    }
}
