package com.example.ui.screens.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlassConfig
import com.example.ui.components.LiquidCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.ActiveBlue
import com.example.ui.theme.IcePrimary
import com.example.ui.theme.LiquidRadii
import com.example.ui.theme.ObsidianScrim
import com.example.ui.theme.OnLightButton
import com.example.ui.theme.StatusActive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    config: GlassConfig,
    wifiConnected: Boolean,
    bluetoothEnabled: Boolean,
    brightnessFraction: Float,
    volumeFraction: Float,
    onDismiss: () -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onToggleLiquidAlerts: () -> Unit,
    onOpenStudio: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
) {
    val toneBase = Color(config.surfaceTone.baseArgb)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 380f)),
        exit = fadeOut(spring(stiffness = 440f)),
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianScrim)
                .clickable(onClick = onDismiss),
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)) + fadeIn(),
                exit = scaleOut(targetScale = 0.94f) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .clickable(enabled = false, onClick = {}),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.control_center_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        LiquidCircleButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.notif_center_close),
                            active = false,
                            size = 48.dp,
                            onClick = onDismiss,
                            modifier = Modifier.testTag("control_center_close_button"),
                        )
                    }

                    // 2x2 Connectivity & Liquid Glass Toggles Panel
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(LiquidRadii.Panel),
                        tintColor = toneBase,
                        tintAlpha = config.tintAlpha,
                        baseDarkAlpha = 0.56f,
                        edgeGlow = config.edgeGlowEnabled,
                        shadowElevation = 18.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                ControlToggleItem(
                                    icon = Icons.Rounded.Wifi,
                                    label = stringResource(R.string.cc_wifi),
                                    status = stringResource(if (wifiConnected) R.string.cc_on else R.string.cc_off),
                                    active = wifiConnected,
                                    activeColor = ActiveBlue,
                                    onClick = onWifiClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cc_wifi_toggle"),
                                )
                                ControlToggleItem(
                                    icon = Icons.Rounded.Bluetooth,
                                    label = stringResource(R.string.cc_bluetooth),
                                    status = stringResource(if (bluetoothEnabled) R.string.cc_on else R.string.cc_off),
                                    active = bluetoothEnabled,
                                    activeColor = ActiveBlue,
                                    onClick = onBluetoothClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cc_bluetooth_toggle"),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                ControlToggleItem(
                                    icon = Icons.Rounded.NotificationsActive,
                                    label = stringResource(R.string.cc_alerts),
                                    status = stringResource(if (config.overlayEnabled) R.string.cc_on else R.string.cc_off),
                                    active = config.overlayEnabled,
                                    activeColor = StatusActive,
                                    onClick = onToggleLiquidAlerts,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cc_alerts_toggle"),
                                )
                                ControlToggleItem(
                                    icon = Icons.Rounded.AutoAwesome,
                                    label = stringResource(R.string.cc_studio),
                                    status = stringResource(R.string.app_name),
                                    active = false,
                                    activeColor = ActiveBlue,
                                    onClick = onOpenStudio,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cc_studio_button"),
                                )
                            }
                        }
                    }

                    // Brightness & Volume Liquid Glass Capsules
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(LiquidRadii.Panel),
                        tintColor = toneBase,
                        tintAlpha = config.tintAlpha,
                        baseDarkAlpha = 0.56f,
                        edgeGlow = config.edgeGlowEnabled,
                        shadowElevation = 18.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            LiquidCapsuleSlider(
                                icon = Icons.Rounded.Brightness6,
                                label = stringResource(R.string.cc_brightness),
                                value = brightnessFraction,
                                onValueChange = onBrightnessChange,
                                testTag = "cc_brightness_slider",
                            )
                            LiquidCapsuleSlider(
                                icon = Icons.Rounded.VolumeUp,
                                label = stringResource(R.string.cc_volume),
                                value = volumeFraction,
                                onValueChange = onVolumeChange,
                                testTag = "cc_volume_slider",
                            )
                        }
                    }

                    // Quick Settings Shortcut Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        QuickShortcutPill(
                            icon = Icons.Rounded.Tune,
                            label = stringResource(R.string.cc_display),
                            edgeGlow = config.edgeGlowEnabled,
                            onClick = onOpenDisplaySettings,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cc_display_settings"),
                        )
                        QuickShortcutPill(
                            icon = Icons.Rounded.GraphicEq,
                            label = stringResource(R.string.cc_sound),
                            edgeGlow = config.edgeGlowEnabled,
                            onClick = onOpenSoundSettings,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cc_sound_settings"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlToggleItem(
    icon: ImageVector,
    label: String,
    status: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LiquidCircleButton(
            icon = icon,
            contentDescription = label,
            active = active,
            activeColor = activeColor,
            size = 48.dp,
            onClick = onClick,
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LiquidCapsuleSlider(
    icon: ImageVector,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    val clamped = value.coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
            )
            Text(
                text = "${(clamped * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(fraction)
                    }
                }
                .testTag(testTag),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(IcePrimary),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (clamped > 0.12f) OnLightButton else TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun QuickShortcutPill(
    icon: ImageVector,
    label: String,
    edgeGlow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidGlassSurface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(LiquidRadii.Card))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(LiquidRadii.Card),
        baseDarkAlpha = 0.52f,
        edgeGlow = edgeGlow,
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
            )
        }
    }
}
