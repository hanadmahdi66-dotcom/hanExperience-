package com.example

import android.app.WallpaperManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.GlassPreferencesRepository
import com.example.data.InstalledAppItem
import com.example.data.InstalledAppsRepository
import com.example.model.GlassConfig
import com.example.service.DeviceControlsHelper
import com.example.service.LiquidNotificationState
import com.example.service.OverlayPermissionHelper
import com.example.ui.screens.launcher.AppLibraryPage
import com.example.ui.screens.launcher.ControlCenterOverlay
import com.example.ui.screens.launcher.HomePage
import com.example.ui.screens.launcher.NotificationCenterOverlay
import com.example.ui.theme.GlassBlurTheme
import com.example.ui.theme.ObsidianBase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Flagship iOS-inspired Liquid Glass Android Home Launcher featuring:
 * - Minimalist Home Screen with live clock, balanced 4-column grid, and floating Glass Dock
 * - Categorized App Library with live Liquid Glass search
 * - Grouped expandable Notification Center powered by NotificationListenerService
 * - Floating Control Center with real Wi-Fi, Bluetooth, Brightness, and Volume controls
 */
class GlassHomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val prefsRepository = GlassPreferencesRepository(applicationContext)
        val appsRepository = InstalledAppsRepository(applicationContext)

        setContent {
            GlassBlurTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val scope = rememberCoroutineScope()

                val config by prefsRepository.configFlow.collectAsStateWithLifecycle(
                    initialValue = GlassConfig()
                )
                val notificationGroups by LiquidNotificationState.notificationGroups
                    .collectAsStateWithLifecycle()

                var allApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
                var wallpaperBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
                var hasNotifAccess by remember {
                    mutableStateOf(OverlayPermissionHelper.hasNotificationListenerAccess(context))
                }
                var wifiConnected by remember {
                    mutableStateOf(DeviceControlsHelper.isWifiConnected(context))
                }
                var bluetoothEnabled by remember {
                    mutableStateOf(DeviceControlsHelper.isBluetoothEnabled(context))
                }
                var volumeFraction by remember {
                    mutableFloatStateOf(DeviceControlsHelper.getMediaVolumeFraction(context))
                }
                var brightnessFraction by remember {
                    mutableFloatStateOf(
                        valOrDefaultBrightness(window.attributes.screenBrightness)
                    )
                }

                LaunchedEffect(Unit) {
                    allApps = appsRepository.loadLaunchableApps()
                    wallpaperBitmap = withContext(Dispatchers.IO) {
                        runCatching {
                            WallpaperManager.getInstance(context).drawable
                                ?.toBitmap(width = 720, height = 1280)
                                ?.asImageBitmap()
                        }.getOrNull()
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasNotifAccess = OverlayPermissionHelper.hasNotificationListenerAccess(context)
                            wifiConnected = DeviceControlsHelper.isWifiConnected(context)
                            bluetoothEnabled = DeviceControlsHelper.isBluetoothEnabled(context)
                            volumeFraction = DeviceControlsHelper.getMediaVolumeFraction(context)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val dockApps = remember(allApps) { appsRepository.pickDockApps(allApps) }
                val gridApps = remember(allApps, dockApps) {
                    val dockKeys = dockApps.mapTo(hashSetOf()) { it.key }
                    allApps.filterNot { it.key in dockKeys }
                }

                GlassLauncherHost(
                    config = config,
                    gridApps = gridApps,
                    dockApps = dockApps,
                    allApps = allApps,
                    wallpaperBitmap = wallpaperBitmap,
                    notificationGroups = notificationGroups,
                    hasNotificationAccess = hasNotifAccess,
                    wifiConnected = wifiConnected,
                    bluetoothEnabled = bluetoothEnabled,
                    brightnessFraction = brightnessFraction,
                    volumeFraction = volumeFraction,
                    onAppClick = { app ->
                        appsRepository.launchApp(app)
                    },
                    onWifiClick = { DeviceControlsHelper.openWifiPanel(context) },
                    onBluetoothClick = { DeviceControlsHelper.openBluetoothSettings(context) },
                    onToggleLiquidAlerts = {
                        scope.launch {
                            prefsRepository.setOverlayEnabled(!config.overlayEnabled)
                        }
                    },
                    onOpenStudio = {
                        startActivity(Intent(this@GlassHomeActivity, MainActivity::class.java))
                    },
                    onBrightnessChange = { value ->
                        val clamped = value.coerceIn(0.08f, 1.0f)
                        brightnessFraction = clamped
                        window.attributes = window.attributes.apply {
                            screenBrightness = clamped
                        }
                    },
                    onVolumeChange = { value ->
                        volumeFraction = value
                        DeviceControlsHelper.setMediaVolumeFraction(context, value)
                    },
                    onOpenDisplaySettings = { DeviceControlsHelper.openDisplaySettings(context) },
                    onOpenSoundSettings = { DeviceControlsHelper.openSoundSettings(context) },
                    onOpenNotificationAccess = {
                        startActivity(
                            OverlayPermissionHelper.createNotificationListenerSettingsIntent(context)
                        )
                    },
                )
            }
        }
    }

    private fun valOrDefaultBrightness(current: Float): Float {
        if (current in 0.05f..1.0f) return current
        return runCatching {
            val sys = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            (sys / 255f).coerceIn(0.1f, 1.0f)
        }.getOrDefault(0.65f)
    }
}

@Composable
private fun GlassLauncherHost(
    config: GlassConfig,
    gridApps: List<InstalledAppItem>,
    dockApps: List<InstalledAppItem>,
    allApps: List<InstalledAppItem>,
    wallpaperBitmap: ImageBitmap?,
    notificationGroups: List<com.example.service.NotificationGroup>,
    hasNotificationAccess: Boolean,
    wifiConnected: Boolean,
    bluetoothEnabled: Boolean,
    brightnessFraction: Float,
    volumeFraction: Float,
    onAppClick: (InstalledAppItem) -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onToggleLiquidAlerts: () -> Unit,
    onOpenStudio: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    var showNotifications by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }

    BackHandler(enabled = pagerState.currentPage != 0 && !showNotifications && !showControlCenter) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    val blurDp = (config.blurRadius * 0.52f).dp
    val toneBase = Color(config.surfaceTone.baseArgb)
    val toneSecondary = Color(config.surfaceTone.secondaryArgb)
    val anyOverlayOpen = showNotifications || showControlCenter
    val unreadCount = remember(notificationGroups) {
        notificationGroups.sumOf { it.items.size }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        // Real blurred wallpaper backdrop with deeper frost when overlays open
        val effectiveBlur = if (anyOverlayOpen) blurDp + 12.dp else blurDp
        val backdropModifier = Modifier
            .fillMaxSize()
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (config.blurRadius > 0 || anyOverlayOpen)
                ) {
                    Modifier.blur(effectiveBlur)
                } else {
                    Modifier
                }
            )

        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap,
                contentDescription = stringResource(R.string.cd_backdrop),
                contentScale = ContentScale.Crop,
                modifier = backdropModifier,
            )
        } else {
            AsyncImage(
                model = R.drawable.img_glass_backdrop_1798225835657,
                contentDescription = stringResource(R.string.cd_backdrop),
                contentScale = ContentScale.Crop,
                modifier = backdropModifier,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBase.copy(alpha = 0.42f),
                            toneBase.copy(alpha = (config.tintAlpha * 0.35f).coerceIn(0.03f, 0.16f)),
                            ObsidianBase.copy(alpha = 0.54f),
                            toneSecondary.copy(alpha = (config.tintAlpha * 0.45f).coerceIn(0.04f, 0.22f)),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { page ->
                when (page) {
                    0 -> HomePage(
                        config = config,
                        gridApps = gridApps,
                        dockApps = dockApps,
                        unreadNotificationCount = unreadCount,
                        onAppClick = onAppClick,
                        onOpenNotifications = {
                            showControlCenter = false
                            showNotifications = true
                        },
                        onOpenControlCenter = {
                            showNotifications = false
                            showControlCenter = true
                        },
                    )
                    1 -> AppLibraryPage(
                        config = config,
                        apps = allApps,
                        onAppClick = onAppClick,
                    )
                }
            }

            // Minimal iOS-style Liquid Glass Page Dots
            Row(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 10.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(2) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 20.dp else 7.dp,
                        animationSpec = spring(stiffness = 460f),
                        label = "dot_width",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.36f),
                        label = "dot_color",
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                    )
                }
            }
        }

        // Notification Center Overlay
        NotificationCenterOverlay(
            visible = showNotifications,
            config = config,
            groups = notificationGroups,
            hasNotificationAccess = hasNotificationAccess,
            onDismiss = { showNotifications = false },
            onClearAll = { LiquidNotificationState.clearAllNotifications() },
            onDismissItem = { key -> LiquidNotificationState.dismissNotification(key) },
            onOpenItem = { item ->
                runCatching { item.contentIntent?.send() }
                showNotifications = false
            },
            onOpenNotificationAccess = {
                showNotifications = false
                onOpenNotificationAccess()
            },
        )

        // Control Center Overlay
        ControlCenterOverlay(
            visible = showControlCenter,
            config = config,
            wifiConnected = wifiConnected,
            bluetoothEnabled = bluetoothEnabled,
            brightnessFraction = brightnessFraction,
            volumeFraction = volumeFraction,
            onDismiss = { showControlCenter = false },
            onWifiClick = onWifiClick,
            onBluetoothClick = onBluetoothClick,
            onToggleLiquidAlerts = onToggleLiquidAlerts,
            onOpenStudio = {
                showControlCenter = false
                onOpenStudio()
            },
            onBrightnessChange = onBrightnessChange,
            onVolumeChange = onVolumeChange,
            onOpenDisplaySettings = onOpenDisplaySettings,
            onOpenSoundSettings = onOpenSoundSettings,
        )
    }
}
