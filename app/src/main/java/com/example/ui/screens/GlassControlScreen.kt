package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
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
import kotlin.math.roundToInt

@Composable
fun GlassControlScreen(
    state: GlassUiState,
    onToggleOverlay: (Boolean) -> Unit,
    onBlurRadiusChange: (Int) -> Unit,
    onTintAlphaChange: (Float) -> Unit,
    onSurfaceToneChange: (SurfaceTone) -> Unit,
    onEdgeGlowToggle: (Boolean) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = stringResource(R.string.control_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                modifier = Modifier.padding(top = 18.dp, start = 4.dp),
            )

            LiveGlassPreviewCard(
                config = config,
                isRunning = state.isOverlayRunning,
                isHardwareBlur = state.isCrossWindowBlurActive,
            )

            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleOverlay(!state.isOverlayRunning) }
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .testTag("overlay_master_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = if (state.isOverlayRunning) StatusActive else IcePrimary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.overlay_toggle_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(
                                if (state.isOverlayRunning) R.string.overlay_toggle_active
                                else R.string.overlay_toggle_inactive
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.isOverlayRunning) StatusActive else TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.isOverlayRunning,
                        onCheckedChange = onToggleOverlay,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnLightButton,
                            checkedTrackColor = IcePrimary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                            uncheckedBorderColor = GlassStrokeTop,
                        ),
                        modifier = Modifier.testTag("overlay_master_switch"),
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

            SectionLabel(text = stringResource(R.string.section_system))

            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenOverlaySettings)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .testTag("system_overlay_settings_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = if (state.canDrawOverlays) StatusActive else StatusWarning,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.system_overlay_settings),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(
                                if (state.canDrawOverlays) R.string.system_overlay_settings_granted
                                else R.string.system_overlay_settings_missing
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.canDrawOverlays) TextSecondary else StatusWarning,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TextMuted,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        GlassFooter()
    }
}

@Composable
private fun LiveGlassPreviewCard(
    config: GlassConfig,
    isRunning: Boolean,
    isHardwareBlur: Boolean,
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

    val statusText = when {
        isRunning && isHardwareBlur -> stringResource(R.string.preview_badge_hardware_blur)
        isRunning -> stringResource(R.string.preview_badge_frosted_tint)
        else -> stringResource(R.string.preview_badge_standby)
    }

    val borderBrush = if (config.edgeGlowEnabled) {
        Brush.linearGradient(
            listOf(rimColor.copy(alpha = 0.65f), toneSecondary.copy(alpha = 0.25f), rimColor.copy(alpha = 0.45f))
        )
    } else {
        Brush.linearGradient(listOf(GlassStrokeTop, GlassStrokeBottom))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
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
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                toneBase.copy(alpha = config.tintAlpha),
                                toneSecondary.copy(alpha = config.tintAlpha * 0.72f),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BlurOn,
                        contentDescription = null,
                        tint = if (isRunning) StatusActive else IceAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.preview_sample_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.preview_sample_caption),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        }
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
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
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
