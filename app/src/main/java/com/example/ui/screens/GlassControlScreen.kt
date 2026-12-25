package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.InstalledAppItem
import com.example.model.GlassConfig
import com.example.model.SurfaceTone
import com.example.ui.GlassUiState
import com.example.ui.components.GlassFooter
import com.example.ui.components.GlassPanel
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.GlassStrokeBottom
import com.example.ui.theme.GlassStrokeTop
import com.example.ui.theme.IceAccent
import com.example.ui.theme.IcePrimary
import com.example.ui.theme.OnLightButton
import com.example.ui.theme.StatusActive
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.buildIconContrastFilter
import kotlin.math.roundToInt

@Composable
fun GlassControlScreen(
    state: GlassUiState,
    onToggleLiquidNotifications: (Boolean) -> Unit,
    onBlurRadiusChange: (Int) -> Unit,
    onTintAlphaChange: (Float) -> Unit,
    onIconContrastChange: (Float) -> Unit,
    onSurfaceToneChange: (SurfaceTone) -> Unit,
    onEdgeGlowToggle: (Boolean) -> Unit,
    onApplyClick: () -> Unit,
    onTestBannerClick: () -> Unit,
    onOpenGlassHome: () -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = state.config
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.control_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                modifier = Modifier.padding(top = 18.dp, start = 4.dp),
            )

            LiquidNotificationPreviewCard(
                config = config,
                previewApp = state.previewApps.firstOrNull(),
                isActive = state.isLiquidNotificationsActive,
                onClick = onTestBannerClick,
            )

            if (!state.hardwareBlurSupported) {
                Text(
                    text = stringResource(R.string.preview_no_hardware_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleLiquidNotifications(!state.isLiquidNotificationsActive) }
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .testTag("liquid_notifications_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (state.isLiquidNotificationsActive) StatusActive else IcePrimary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.liquid_toggle_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(
                                if (state.isLiquidNotificationsActive) R.string.liquid_toggle_active
                                else R.string.liquid_toggle_inactive
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.isLiquidNotificationsActive) StatusActive else TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.isLiquidNotificationsActive,
                        onCheckedChange = onToggleLiquidNotifications,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnLightButton,
                            checkedTrackColor = IcePrimary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                            uncheckedBorderColor = GlassStrokeTop,
                        ),
                        modifier = Modifier.testTag("liquid_notifications_switch"),
                    )
                }
            }

            SectionLabel(text = stringResource(R.string.section_appearance))

            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                SliderSettingRow(
                    label = stringResource(R.string.label_blur_radius),
                    valueText = "${config.blurRadius} px",
                    value = config.blurRadius.toFloat(),
                    valueRange = GlassConfig.MIN_BLUR_RADIUS.toFloat()..GlassConfig.MAX_BLUR_RADIUS.toFloat(),
                    onValueChange = { onBlurRadiusChange(it.roundToInt()) },
                    testTag = "blur_radius_slider",
                )

                HorizontalDivider(
                    color = GlassDivider,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                SliderSettingRow(
                    label = stringResource(R.string.label_glass_tint),
                    valueText = "${(config.tintAlpha * 100f).roundToInt()}%",
                    value = config.tintAlpha,
                    valueRange = GlassConfig.MIN_TINT_ALPHA..GlassConfig.MAX_TINT_ALPHA,
                    onValueChange = onTintAlphaChange,
                    testTag = "glass_tint_slider",
                )

                HorizontalDivider(
                    color = GlassDivider,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                SliderSettingRow(
                    label = stringResource(R.string.label_icon_contrast),
                    valueText = "${(config.iconContrast * 100f).roundToInt()}%",
                    value = config.iconContrast,
                    valueRange = GlassConfig.MIN_ICON_CONTRAST..GlassConfig.MAX_ICON_CONTRAST,
                    onValueChange = onIconContrastChange,
                    testTag = "icon_contrast_slider",
                )

                HorizontalDivider(
                    color = GlassDivider,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                SurfaceToneRow(
                    selected = config.surfaceTone,
                    onSelect = onSurfaceToneChange,
                )

                HorizontalDivider(
                    color = GlassDivider,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEdgeGlowToggle(!config.edgeGlowEnabled) }
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .testTag("edge_glow_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_edge_glow),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.label_edge_glow_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = config.edgeGlowEnabled,
                        onCheckedChange = onEdgeGlowToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnLightButton,
                            checkedTrackColor = IcePrimary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                            uncheckedBorderColor = GlassStrokeTop,
                        ),
                        modifier = Modifier.testTag("edge_glow_switch"),
                    )
                }
            }

            Button(
                onClick = onApplyClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = IcePrimary,
                    contentColor = OnLightButton,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("apply_glass_button"),
            ) {
                if (state.applyFeedback != null) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_applied),
                        style = MaterialTheme.typography.labelLarge,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.action_apply),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            state.applyError?.let { errorText ->
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusWarning,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            state.applyFeedback?.let { feedback ->
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusActive,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            SectionLabel(text = stringResource(R.string.section_system))

            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                SystemNavRow(
                    icon = Icons.Rounded.Apps,
                    iconTint = IceAccent,
                    title = stringResource(R.string.system_glass_home),
                    subtitle = stringResource(R.string.system_glass_home_desc),
                    onClick = onOpenGlassHome,
                    testTag = "open_glass_home_row",
                )

                HorizontalDivider(
                    color = GlassDivider,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                SystemNavRow(
                    icon = Icons.Rounded.Home,
                    iconTint = IcePrimary,
                    title = stringResource(R.string.system_set_default_home),
                    subtitle = stringResource(R.string.system_set_default_home_desc),
                    onClick = onOpenDefaultHomeSettings,
                    testTag = "default_home_settings_row",
                )

                HorizontalDivider(
                    color = GlassDivider,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                SystemNavRow(
                    icon = Icons.Rounded.NotificationsActive,
                    iconTint = if (state.hasNotificationAccess) StatusActive else StatusWarning,
                    title = stringResource(R.string.system_notif_access),
                    subtitle = stringResource(
                        if (state.hasNotificationAccess) R.string.system_notif_access_granted
                        else R.string.system_notif_access_missing
                    ),
                    subtitleColor = if (state.hasNotificationAccess) TextSecondary else StatusWarning,
                    onClick = onOpenNotificationAccessSettings,
                    testTag = "system_notif_access_row",
                )

                HorizontalDivider(
                    color = GlassDivider,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                SystemNavRow(
                    icon = Icons.Rounded.Shield,
                    iconTint = if (state.canDrawOverlays) StatusActive else StatusWarning,
                    title = stringResource(R.string.system_overlay_settings),
                    subtitle = stringResource(
                        if (state.canDrawOverlays) R.string.system_overlay_settings_granted
                        else R.string.system_overlay_settings_missing
                    ),
                    subtitleColor = if (state.canDrawOverlays) TextSecondary else StatusWarning,
                    onClick = onOpenOverlaySettings,
                    testTag = "system_overlay_settings_row",
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        GlassFooter()
    }
}

@Composable
private fun LiquidNotificationPreviewCard(
    config: GlassConfig,
    previewApp: InstalledAppItem?,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_glass_backdrop_1798225835657)
    } else {
        null
    }

    val blurDp = (config.blurRadius * 0.45f).dp
    val toneBase = Color(config.surfaceTone.baseArgb)
    val toneSecondary = Color(config.surfaceTone.secondaryArgb)
    val rimColor = Color(config.surfaceTone.rimArgb)
    val contrastFilter = remember(config.iconContrast) {
        buildIconContrastFilter(config.iconContrast)
    }

    val borderBrush = if (config.edgeGlowEnabled) {
        Brush.linearGradient(
            listOf(
                rimColor.copy(alpha = 0.72f),
                toneSecondary.copy(alpha = 0.25f),
                rimColor.copy(alpha = 0.50f),
            )
        )
    } else {
        Brush.linearGradient(listOf(GlassStrokeTop, GlassStrokeBottom))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("liquid_preview_card"),
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(if (config.edgeGlowEnabled) 1.25.dp else 1.dp, borderBrush),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_glass_backdrop_1798225835657,
                contentDescription = stringResource(R.string.cd_backdrop),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurRadius > 0) {
                            Modifier.blur(blurDp)
                        } else {
                            Modifier
                        }
                    ),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.34f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (isActive) StatusActive else IceAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(
                                if (isActive) R.string.preview_badge_active
                                else R.string.preview_badge_standby
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }

                    Text(
                        text = stringResource(R.string.preview_tap_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }

                // Miniature Liquid Glass notification card with live specular sheen
                val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(
                    label = "liquid_preview_shimmer"
                )
                val shimmerOffset by infiniteTransition.animateFloat(
                    initialValue = -0.5f,
                    targetValue = 1.6f,
                    animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                        animation = androidx.compose.animation.core.tween(
                            durationMillis = 3600,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing,
                        ),
                        repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
                    ),
                    label = "shimmer_x",
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = toneBase.copy(alpha = (0.14f + config.tintAlpha * 0.45f).coerceIn(0.14f, 0.36f)),
                    border = BorderStroke(
                        width = if (config.edgeGlowEnabled) 1.2.dp else 0.8.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                rimColor.copy(alpha = 0.82f),
                                toneSecondary.copy(alpha = 0.32f),
                                rimColor.copy(alpha = 0.56f),
                            )
                        ),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xB80E141F),
                                        Color(0x9E142033),
                                    )
                                )
                            )
                            .drawWithContent {
                                drawContent()
                                val w = size.width
                                val center = w * shimmerOffset
                                val band = w * 0.28f
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.14f),
                                            Color.White.copy(alpha = 0.22f),
                                            Color(0xFF91D2FF).copy(alpha = 0.10f),
                                            Color.Transparent,
                                        ),
                                        start = androidx.compose.ui.geometry.Offset(center - band, 0f),
                                        end = androidx.compose.ui.geometry.Offset(center + band, size.height),
                                    )
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (previewApp != null) {
                                    Image(
                                        bitmap = previewApp.icon,
                                        contentDescription = previewApp.label,
                                        colorFilter = contrastFilter,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = null,
                                        tint = IcePrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = previewApp?.label ?: stringResource(R.string.preview_sample_app),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                                Text(
                                    text = stringResource(R.string.notification_just_now),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                            }
                            Text(
                                text = stringResource(R.string.preview_sample_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.preview_sample_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    subtitleColor: Color = TextSecondary,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = TextMuted,
        )
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = IcePrimary,
                activeTrackColor = IcePrimary,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SurfaceToneRow(
    selected: SurfaceTone,
    onSelect: (SurfaceTone) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.label_surface_tone),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.24f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SurfaceTone.entries.forEach { tone ->
                val isSelected = tone == selected
                val labelRes = when (tone) {
                    SurfaceTone.CLEAR -> R.string.tone_clear
                    SurfaceTone.FROST -> R.string.tone_frost
                    SurfaceTone.SMOKE -> R.string.tone_smoke
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(if (isSelected) IcePrimary else Color.Transparent)
                        .clickable { onSelect(tone) }
                        .padding(vertical = 10.dp)
                        .testTag("tone_${tone.displayKey}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) OnLightButton else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = TextMuted,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp),
    )
}
