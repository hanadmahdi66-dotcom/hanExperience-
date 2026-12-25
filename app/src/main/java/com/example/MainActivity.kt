package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.OverlayPermissionHelper
import com.example.ui.AppDestination
import com.example.ui.GlassViewModel
import com.example.ui.components.GlassBackdrop
import com.example.ui.screens.GlassControlScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.GlassBlurTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GlassViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            GlassBlurTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                val settingsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult(),
                ) {
                    viewModel.refreshPermissions()
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshPermissions()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                GlassBackdrop {
                    if (uiState.isReady) {
                        Crossfade(
                            targetState = uiState.destination,
                            animationSpec = tween(durationMillis = 260),
                            label = "screen_crossfade",
                        ) { destination ->
                            when (destination) {
                                AppDestination.WELCOME -> {
                                    WelcomeScreen(
                                        onStartExperience = viewModel::onStartExperience,
                                    )
                                }
                                AppDestination.PERMISSIONS -> {
                                    PermissionsScreen(
                                        state = uiState,
                                        onRequestNotificationAccess = {
                                            settingsLauncher.launch(
                                                OverlayPermissionHelper.createNotificationListenerSettingsIntent(
                                                    this@MainActivity
                                                )
                                            )
                                        },
                                        onRequestOverlayPermission = {
                                            settingsLauncher.launch(
                                                OverlayPermissionHelper.createOverlaySettingsIntent(
                                                    this@MainActivity
                                                )
                                            )
                                        },
                                        onContinue = viewModel::onContinueFromPermissions,
                                        onBack = viewModel::onBackFromPermissions,
                                    )
                                }
                                AppDestination.CONTROL -> {
                                    GlassControlScreen(
                                        state = uiState,
                                        onToggleLiquidNotifications = viewModel::toggleLiquidNotifications,
                                        onBlurRadiusChange = viewModel::updateBlurRadius,
                                        onTintAlphaChange = viewModel::updateTintAlpha,
                                        onIconContrastChange = viewModel::updateIconContrast,
                                        onSurfaceToneChange = viewModel::updateSurfaceTone,
                                        onEdgeGlowToggle = viewModel::toggleEdgeGlow,
                                        onApplyClick = viewModel::onApplyChanges,
                                        onTestBannerClick = viewModel::showPreviewBanner,
                                        onOpenGlassHome = {
                                            startActivity(
                                                Intent(this@MainActivity, GlassHomeActivity::class.java)
                                            )
                                        },
                                        onOpenDefaultHomeSettings = {
                                            startActivity(
                                                OverlayPermissionHelper.createHomeSettingsIntent(
                                                    this@MainActivity
                                                )
                                            )
                                        },
                                        onOpenNotificationAccessSettings = {
                                            settingsLauncher.launch(
                                                OverlayPermissionHelper.createNotificationListenerSettingsIntent(
                                                    this@MainActivity
                                                )
                                            )
                                        },
                                        onOpenOverlaySettings = {
                                            settingsLauncher.launch(
                                                OverlayPermissionHelper.createOverlaySettingsIntent(
                                                    this@MainActivity
                                                )
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
